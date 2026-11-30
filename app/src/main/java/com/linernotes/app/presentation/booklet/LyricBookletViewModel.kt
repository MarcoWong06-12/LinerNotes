package com.linernotes.app.presentation.booklet

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linernotes.app.core.bluetooth.CdConnectionState
import com.linernotes.app.core.bluetooth.ShanlingBluetoothManager
import com.linernotes.app.core.floating.CdFloatingBridge
import com.linernotes.app.core.i18n.NowPlayingMessageKeys
import com.linernotes.app.core.i18n.TranslationTargetLanguage
import com.linernotes.app.core.lyric.AiAnnotationCurator
import com.linernotes.app.core.lyric.LrcExporter
import com.linernotes.app.core.lyric.LyricAligner
import com.linernotes.app.core.lyric.LyricFragmentMatcher
import com.linernotes.app.core.lyric.LyricSanitizer
import com.linernotes.app.core.media.CompanionPlaybackService
import com.linernotes.app.core.media.MediaNotificationManager
import com.linernotes.app.core.media.MediaPlaybackNotificationData
import com.linernotes.app.core.media.PlaybackCommandHandler
import com.linernotes.app.core.playback.LyricsContentState
import com.linernotes.app.core.playback.MediaSourceApp
import com.linernotes.app.core.playback.MissingTranslationNotice
import com.linernotes.app.core.playback.PlaybackClockState
import com.linernotes.app.core.playback.TrackMetadataState
import com.linernotes.app.core.preference.AiPreferences
import com.linernotes.app.core.preference.FloatingLyricsPreferences
import com.linernotes.app.core.translation.BatchTranslationManager
import com.linernotes.app.core.translation.BatchTranslationState
import com.linernotes.app.core.util.ChineseConverter
import com.linernotes.app.data.local.dao.BookletDao
import com.linernotes.app.data.local.dao.LyricOffsetDao
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.BookletPageEntity
import com.linernotes.app.data.local.entity.LyricAnnotationEntity
import com.linernotes.app.data.local.entity.LyricOffsetEntity
import com.linernotes.app.data.local.entity.SongStoryEntity
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.data.remote.DiscogsService
import com.linernotes.app.data.remote.TranslationService
import com.linernotes.app.data.remote.UnifiedLyricsService
import com.linernotes.app.data.repository.AnnotationRepository
import com.linernotes.app.domain.model.BilingualLyricLine
import com.linernotes.app.domain.model.LyricCandidateItem
import com.linernotes.app.domain.model.LyricDisplayMode
import com.linernotes.app.domain.model.LyricSource
import com.linernotes.app.domain.repository.AlbumRepository
import com.linernotes.app.presentation.booklet.model.AnnotationLoadState
import com.linernotes.app.presentation.booklet.model.BookletUiState
import com.linernotes.app.presentation.common.FuriganaMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LyricBookletViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: AlbumRepository,
    val aiPreferences: AiPreferences,
    private val floatingPreferences: FloatingLyricsPreferences,
    private val translationService: TranslationService,
    private val batchTranslationManager: BatchTranslationManager,
    val shanlingBluetoothManager: ShanlingBluetoothManager,
    private val lyricOffsetDao: LyricOffsetDao,
    private val bookletDao: BookletDao,
    private val annotationRepository: AnnotationRepository,
    private val mediaNotificationManager: MediaNotificationManager,
    private val cdFloatingBridge: CdFloatingBridge
) : ViewModel() {

    private var currentAlbumId: String = ""
    private var isNotificationActive: Boolean = false
    private var userTrackSelectionTimestamp = 0L
    private var userTrackSelectionLockoutMs = 3500L
    private var userSelectedTrackIndex = -1
    private var userSeekTimestamp = 0L
    private var userWantsPlay = true
    private var epochCounter = 0L
    private var lastActiveTrackId: Long? = null
    private var lastAutoCheckedTrackId: Long? = null

    private val _uiState = MutableStateFlow(
        BookletUiState(
            isAmoledMode = aiPreferences.isAmoledMode,
            themeMode = aiPreferences.themeMode,
            appLanguage = aiPreferences.appLanguage,
            targetLanguage = aiPreferences.targetLanguage,
            lyricsSource = aiPreferences.lyricsSource,
            geniusToken = aiPreferences.geniusToken,
            discogsToken = aiPreferences.discogsToken,
            musixmatchToken = aiPreferences.musixmatchToken,
            lyricAlignment = aiPreferences.lyricAlignment,
            lyricTextSize = aiPreferences.lyricTextSize,
            isDynamicAuroraEnabled = aiPreferences.isDynamicAuroraEnabled,
            isWordByWordEnabled = aiPreferences.isWordByWordEnabled,
            isDeCensorEnabled = aiPreferences.isDeCensorEnabled,
            isTraditionalMode = aiPreferences.isTraditionalChinese,
            globalOffsetMs = floatingPreferences.globalOffsetMs,
            lyricOffsetMs = floatingPreferences.globalOffsetMs
        )
    )
    val uiState: StateFlow<BookletUiState> = _uiState.asStateFlow()

    private val _playbackClockFlow = MutableStateFlow(PlaybackClockState())
    val playbackClockFlow: StateFlow<PlaybackClockState> = _playbackClockFlow.asStateFlow()

    val batchTranslationState: StateFlow<BatchTranslationState> = batchTranslationManager.state

    val bookletPages: StateFlow<List<BookletPageEntity>> = _uiState
        .map { it.albumWithTracks?.album?.id }
        .distinctUntilChanged()
        .flatMapLatest { albumId ->
            if (albumId != null) bookletDao.getBookletPagesFlow(albumId)
            else kotlinx.coroutines.flow.flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun openBookletSheet(isOpen: Boolean) {
        _uiState.update { it.copy(isBookletSheetOpen = isOpen) }
    }

    fun addBookletPages(uris: List<android.net.Uri>) {
        val albumId = currentAlbumId.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            val currentCount = bookletDao.getPageCount(albumId)
            val newEntities = uris.mapIndexed { index, uri ->
                BookletPageEntity(
                    albumId = albumId,
                    pageNumber = currentCount + index + 1,
                    imagePath = uri.toString(),
                    pageType = "CONTENT"
                )
            }
            bookletDao.insertPages(newEntities)
            _uiState.update {
                it.copy(userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_BOOKLET_PAGES_ADDED, uris.size))
            }
        }
    }

    fun deleteBookletPage(pageId: Long) {
        viewModelScope.launch {
            bookletDao.deletePage(pageId)
            _uiState.update { it.copy(userMessage = NowPlayingMessageKeys.MSG_BOOKLET_PAGE_REMOVED) }
        }
    }

    init {
        cdFloatingBridge.registerTransportCallbacks(
            onPrevious = { previousTrack() },
            onPlayPause = { toggleCompanionPlay() },
            onNext = { nextTrack() }
        )

        observePreferences()

        viewModelScope.launch {
            batchTranslationManager.state.collect { bState ->
                if (!bState.userMessage.isNullOrBlank() && bState.albumId == currentAlbumId) {
                    _uiState.update { it.copy(userMessage = bState.userMessage) }
                }
            }
        }
        viewModelScope.launch {
            shanlingBluetoothManager.cdState.collect { cdState ->
                _uiState.update {
                    it.copy(
                        cdConnectionState = cdState.connectionState,
                        cdDeviceName = cdState.deviceName,
                        cdTotalTracks = cdState.totalTracks,
                        cdCurrentTrackNumber = cdState.currentTrackNumber,
                        userMessage = cdState.errorMessage ?: it.userMessage
                    )
                }
                if (cdState.connectionState == CdConnectionState.CONNECTED && cdState.currentQueueIndex >= 0) {
                    onExternalCdStateReceived(
                        queueIndex = cdState.currentQueueIndex,
                        posMs = cdState.currentPositionMs,
                        isPlaying = cdState.isPlaying
                    )
                }
            }
        }
        viewModelScope.launch {
            annotationRepository.prewarmProgressFlow.collect { progress ->
                if (progress != null && progress.albumId == currentAlbumId) {
                    _uiState.update {
                        it.copy(
                            isAlbumPrewarming = !progress.isFinished,
                            prewarmProgress = if (progress.isFinished) null else Pair(progress.readyCount, progress.totalCount)
                        )
                    }
                } else if (progress == null) {
                    _uiState.update {
                        it.copy(isAlbumPrewarming = false, prewarmProgress = null)
                    }
                }
            }
        }
        mediaNotificationManager.commandHandler = object : PlaybackCommandHandler {
            override fun onPlay() {
                startCompanion()
            }
            override fun onPause() {
                pauseCompanion()
            }
            override fun onTogglePlay() {
                toggleCompanionPlay()
            }
            override fun onNext() {
                nextTrack()
            }
            override fun onPrevious() {
                previousTrack()
            }
            override fun onSeekTo(posMs: Long) {
                seekCompanion(posMs, notifyCdPlayer = true)
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            aiPreferences.isAmoledModeFlow.collect { v ->
                _uiState.update { it.copy(isAmoledMode = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.themeModeFlow.collect { v ->
                _uiState.update { it.copy(themeMode = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.appLanguageFlow.collect { v ->
                _uiState.update { it.copy(appLanguage = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.targetLanguageFlow.collect { v ->
                _uiState.update { state ->
                    val notice = classifyMissingTranslationNotice(state.alignedLyrics, state.isLoadingLyrics, v)
                    state.copy(targetLanguage = v, missingTranslationNotice = notice)
                }
                syncFloatingLyricsToBridge()
            }
        }
        viewModelScope.launch {
            aiPreferences.lyricsSourceFlow.collect { v ->
                _uiState.update { it.copy(lyricsSource = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.geniusTokenFlow.collect { v ->
                _uiState.update { it.copy(geniusToken = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.discogsTokenFlow.collect { v ->
                _uiState.update { it.copy(discogsToken = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.musixmatchTokenFlow.collect { v ->
                _uiState.update { it.copy(musixmatchToken = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.lyricAlignmentFlow.collect { v ->
                _uiState.update { it.copy(lyricAlignment = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.lyricTextSizeFlow.collect { v ->
                _uiState.update { it.copy(lyricTextSize = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.isDynamicAuroraEnabledFlow.collect { v ->
                _uiState.update { it.copy(isDynamicAuroraEnabled = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.isWordByWordEnabledFlow.collect { v ->
                _uiState.update { it.copy(isWordByWordEnabled = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.isDeCensorEnabledFlow.collect { v ->
                _uiState.update { it.copy(isDeCensorEnabled = v) }
            }
        }
        viewModelScope.launch {
            aiPreferences.isTraditionalChineseFlow.collect { isTrad ->
                _uiState.update { it.copy(isTraditionalMode = isTrad) }
            }
        }
        viewModelScope.launch {
            floatingPreferences.globalOffsetMsFlow.collect { gOffset ->
                val livePos = _playbackClockFlow.value.getEstimatedPositionMs()
                _uiState.update { state ->
                    val effectiveOffset = state.songOffsetMs + gOffset
                    val activeIdx = findActiveLineIndex(state.alignedLyrics, livePos + effectiveOffset)
                    state.copy(
                        globalOffsetMs = gOffset,
                        lyricOffsetMs = effectiveOffset,
                        activeLineIndex = activeIdx
                    )
                }
                val latest = _uiState.value
                cdFloatingBridge.updateLyricOffsetMs(latest.lyricOffsetMs)
                cdFloatingBridge.updateActiveLineIndex(latest.activeLineIndex)
            }
        }
    }

    val allShelfAlbums: StateFlow<List<AlbumEntity>> = repository.getCollectionStream()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private var loadBookletJob: Job? = null
    private var prefetchedAlbumId: String? = null
    private var loadAnnotationsJob: Job? = null
    private var annotationObserverJob: Job? = null
    private var trackSelectionJob: Job? = null
    private var lyricFetchJob: Job? = null
    private var candidateSearchJob: Job? = null
    private var lastLoadedAnnotationTrackId: Long? = null
    @Volatile
    private var currentTrackRawAnnotations: List<LyricAnnotationEntity> = emptyList()
    private var companionAnchorTime = 0L
    private var companionAnchorPositionMs = 0L

    private fun updatePlaybackClock(positionMs: Long, isPlaying: Boolean, durationMs: Long, trackEpoch: Long) {
        val anchorNow = SystemClock.elapsedRealtime()
        val clock = PlaybackClockState(
            trackEpoch = trackEpoch,
            currentPositionMs = positionMs,
            isPlaying = isPlaying,
            playbackSpeed = 1.0f,
            lastUpdateTimeMs = if (isPlaying) anchorNow else 0L,
            durationMs = durationMs
        )
        _playbackClockFlow.value = clock
        _uiState.update { it.copy(playbackClockState = clock) }
        cdFloatingBridge.updateClock(clock)
    }

    private fun syncMetadataToBridge() {
        val state = _uiState.value
        val album = state.albumWithTracks?.album
        val track = getCurrentTrack()
        val metadata = TrackMetadataState(
            trackEpoch = state.trackEpoch,
            title = track?.title ?: album?.title.orEmpty(),
            artist = album?.artist.orEmpty(),
            album = album?.title.orEmpty(),
            durationMs = state.trackDurationMs,
            coverUrl = album?.coverUrl,
            packageName = "com.linernotes.app",
            trackId = track?.id?.toString(),
            sourceApp = MediaSourceApp.CD_PLAYER
        )
        cdFloatingBridge.updateMetadata(metadata)
    }

    private fun syncFloatingLyricsToBridge() {
        val state = _uiState.value
        cdFloatingBridge.updateLyrics(
            LyricsContentState(
                trackEpoch = state.trackEpoch,
                lyrics = state.alignedLyrics,
                annotatedLines = state.lineAnnotations,
                songStory = state.songStory,
                isLoadingLyrics = state.isLoadingLyrics,
                isLoadingGenius = state.isLoadingAnnotations,
                missingTranslationNotice = state.missingTranslationNotice,
                isRetryingTranslation = state.isRetryingTranslation
            )
        )
        cdFloatingBridge.updateActiveLineIndex(state.activeLineIndex)
        cdFloatingBridge.updateLyricOffsetMs(state.lyricOffsetMs)
    }

    private fun rematchAnnotations(aligned: List<BilingualLyricLine>): Map<Int, LyricAnnotationEntity> {
        if (aligned.isEmpty() || currentTrackRawAnnotations.isEmpty()) return emptyMap()
        return LyricFragmentMatcher.matchAnnotationsToLines(aligned, currentTrackRawAnnotations)
    }

    private fun startObservingTrackAnnotations(trackId: Long, trackIndex: Int) {
        annotationObserverJob?.cancel()
        annotationObserverJob = viewModelScope.launch {
            combine(
                annotationRepository.getSongStoryFlow(trackId),
                annotationRepository.getAnnotationsFlow(trackId)
            ) { story, annots ->
                Pair(story, annots)
            }.collect { (story, annots) ->
                if (_uiState.value.currentTrackIndex != trackIndex) return@collect
                if (story != null || annots.isNotEmpty()) {
                    currentTrackRawAnnotations = annots
                    _uiState.update { state ->
                        val lineMap = if (annots.isNotEmpty()) {
                            LyricFragmentMatcher.matchAnnotationsToLines(state.alignedLyrics, annots)
                        } else state.lineAnnotations

                        val updatedSelected = state.selectedAnnotation?.let { sel ->
                            annots.find { it.id == sel.id } ?: sel
                        }

                        val hasContent = (story != null || lineMap.isNotEmpty() || annots.isNotEmpty())
                        state.copy(
                            songStory = story ?: state.songStory,
                            lineAnnotations = if (lineMap.isNotEmpty()) lineMap else state.lineAnnotations,
                            selectedAnnotation = updatedSelected,
                            annotationLoadState = if (hasContent) {
                                AnnotationLoadState.LOADED
                            } else state.annotationLoadState
                        )
                    }
                    syncFloatingLyricsToBridge()
                    if (isNotificationActive) {
                        updateMediaNotification()
                    }
                }
            }
        }
    }

    fun setAlbumId(id: String) {
        if (currentAlbumId != id) {
            currentAlbumId = id
            lastActiveTrackId = null
            lastAutoCheckedTrackId = null
            lyricFetchJob?.cancel()
            loadBooklet(id)
        }
    }

    private fun sanitizeTrackForDisplay(track: TrackEntity): TrackEntity {
        if (!aiPreferences.isDeCensorEnabled) return track
        val hasOrigCensor = LyricSanitizer.hasCensorship(track.originalLyrics)
        val hasTransCensor = LyricSanitizer.hasCensorship(track.translatedLyrics)
        val hasTitleCensor = LyricSanitizer.hasCensorship(track.title)

        if (hasOrigCensor || hasTransCensor || hasTitleCensor) {
            val cleanLyrics = if (hasOrigCensor) LyricSanitizer.decensorLyrics(track.originalLyrics ?: "") else (track.originalLyrics ?: "")
            val cleanChinese = if (hasTransCensor) LyricSanitizer.decensorChineseLyrics(track.translatedLyrics, cleanLyrics) else track.translatedLyrics
            val cleanTitle = if (hasTitleCensor) LyricSanitizer.decensorTitle(track.title) else track.title

            if (cleanTitle != track.title || cleanLyrics != track.originalLyrics || cleanChinese != track.translatedLyrics) {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.updateTrackTranslation(track.id, track.translatedTitle, cleanLyrics, cleanChinese)
                }
                return track.copy(title = cleanTitle, originalLyrics = cleanLyrics, translatedLyrics = cleanChinese)
            }
        }
        return track
    }

    private fun loadBooklet(id: String) {
        loadBookletJob?.cancel()
        loadBookletJob = viewModelScope.launch {
            repository.getAlbumBookletStream(id).collect { albumWithTracks ->
                if (id != currentAlbumId) return@collect
                if (albumWithTracks != null) {
                    val rawTracks = albumWithTracks.tracks.sortedBy { it.trackNumber }
                    val tracks = rawTracks.map { sanitizeTrackForDisplay(it) }
                    val safeIndex = _uiState.value.currentTrackIndex.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))
                    val currentTrack = tracks.getOrNull(safeIndex)
                    val isTrackChanged = currentTrack?.id != lastActiveTrackId
                    if (isTrackChanged) {
                        lastActiveTrackId = currentTrack?.id
                        epochCounter++
                    }

                    val aligned = LyricAligner.align(
                        currentTrack?.originalLyrics,
                        currentTrack?.translatedLyrics
                    )
                    val savedOffset = currentTrack?.let { lyricOffsetDao.getOffset(it.id)?.offsetMs } ?: 0L
                    if (id != currentAlbumId || _uiState.value.currentTrackIndex != safeIndex) return@collect
                    val gOffset = floatingPreferences.globalOffsetMs
                    val effectiveOffset = savedOffset + gOffset
                    val duration = computeTrackDuration(currentTrack, aligned)
                    val livePos = _playbackClockFlow.value.getEstimatedPositionMs()
                    val activeIdx = findActiveLineIndex(aligned, livePos + effectiveOffset)
                    val artist = albumWithTracks.album.artist
                    val manualBinding = currentTrack?.let { aiPreferences.hasManualLyricBinding(it.title, artist) } ?: false
                    val notice = classifyMissingTranslationNotice(
                        lyrics = aligned,
                        isLoadingLyrics = _uiState.value.isLoadingLyrics,
                        targetLanguageCode = aiPreferences.targetLanguage
                    )

                    _uiState.update { state ->
                        val rematched = if (isTrackChanged) emptyMap() else rematchAnnotations(aligned)
                        state.copy(
                            isLoading = false,
                            trackEpoch = epochCounter,
                            albumWithTracks = albumWithTracks.copy(tracks = tracks),
                            currentTrackIndex = safeIndex,
                            alignedLyrics = aligned,
                            songOffsetMs = savedOffset,
                            globalOffsetMs = gOffset,
                            lyricOffsetMs = effectiveOffset,
                            trackDurationMs = duration,
                            activeLineIndex = activeIdx,
                            hasManualBinding = manualBinding,
                            missingTranslationNotice = notice,
                            lineAnnotations = if (isTrackChanged) emptyMap() else if (rematched.isNotEmpty()) rematched else state.lineAnnotations,
                            songStory = if (isTrackChanged) null else state.songStory
                        )
                    }

                    if (isTrackChanged) {
                        updatePlaybackClock(
                            positionMs = livePos,
                            isPlaying = _uiState.value.isCompanionPlaying,
                            durationMs = duration,
                            trackEpoch = epochCounter
                        )
                    }
                    syncMetadataToBridge()
                    syncFloatingLyricsToBridge()

                    val trackId = currentTrack?.id
                    if (trackId != null) {
                        if (_uiState.value.lineAnnotations.isEmpty() && _uiState.value.songStory == null) {
                            val initialStory = annotationRepository.getSongStory(trackId)
                            val initialAnnots = annotationRepository.getAnnotations(trackId)
                            if (initialStory != null || initialAnnots.isNotEmpty()) {
                                currentTrackRawAnnotations = initialAnnots
                                val lineMap = LyricFragmentMatcher.matchAnnotationsToLines(aligned, initialAnnots)
                                _uiState.update {
                                    it.copy(
                                        songStory = initialStory,
                                        lineAnnotations = lineMap,
                                        annotationLoadState = AnnotationLoadState.LOADED
                                    )
                                }
                                syncFloatingLyricsToBridge()
                            }
                        }
                        if (trackId != lastLoadedAnnotationTrackId) {
                            loadAnnotationsForCurrentTrack()
                        }
                        // Cold-start / Track 0 reliable auto-fetch without racing against selectTrack(0)
                        if (lastAutoCheckedTrackId != trackId) {
                            lastAutoCheckedTrackId = trackId
                            scheduleAutoLyricsIfNeeded(currentTrack, artist, aligned)
                        }
                    }

                    val otherTracks = albumWithTracks.tracks.filter { it.id != currentTrack?.id }
                    if (prefetchedAlbumId != id && otherTracks.isNotEmpty()) {
                        prefetchedAlbumId = id
                        annotationRepository.enqueueAlbumPrefetch(
                            albumId = id,
                            artist = albumWithTracks.album.artist,
                            tracks = albumWithTracks.tracks,
                            currentTrackIndex = _uiState.value.currentTrackIndex
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private fun scheduleAutoLyricsIfNeeded(
        track: TrackEntity,
        artist: String,
        aligned: List<BilingualLyricLine>
    ) {
        val hasLyrics = !track.originalLyrics.isNullOrBlank()
        val hasSynced = aligned.any { it.startTimeMs != null }
        val notice = classifyMissingTranslationNotice(
            lyrics = aligned,
            isLoadingLyrics = false,
            targetLanguageCode = aiPreferences.targetLanguage
        )

        if (!hasLyrics || (!hasSynced && track.translatedLyrics.isNullOrBlank())) {
            lyricFetchJob?.cancel()
            lyricFetchJob = viewModelScope.launch {
                fetchAndPersistLyricsForTrack(
                    track = track,
                    artist = artist,
                    silentIfFailed = hasLyrics
                )
            }
        } else if (notice == MissingTranslationNotice.MISSING_TRANSLATION) {
            lyricFetchJob?.cancel()
            lyricFetchJob = viewModelScope.launch {
                autoTranslateExistingTrack(track)
            }
        }
    }

    private fun finalizeTrackTranslation(
        trackTitle: String,
        originalLyrics: String,
        rawTranslatedTitle: String?,
        rawTranslatedLyrics: String?,
        fallbackTitle: String?
    ): Pair<String?, String?> {
        val targetCode = aiPreferences.targetLanguage
        val resolvedTarget = TranslationTargetLanguage.fromCode(targetCode)
        val isChineseTarget = resolvedTarget.fallbackIso.startsWith("zh", ignoreCase = true)
        val isTraditionalTarget = isChineseTarget && (
            targetCode.equals("zh-TW", ignoreCase = true) ||
                resolvedTarget == TranslationTargetLanguage.ZH_TW ||
                aiPreferences.isTraditionalChinese
            )
        val deCensorEnabled = aiPreferences.isDeCensorEnabled

        val rawLyrics = rawTranslatedLyrics?.trim().orEmpty()
        val finalLyrics = if (rawLyrics.isNotBlank() &&
            !translationService.isInvalidTranslation(rawLyrics) &&
            (!isChineseTarget || CJK_REGEX.containsMatchIn(rawLyrics) || AiAnnotationCurator.isAlreadyChinese(originalLyrics))
        ) {
            val decensored = if (deCensorEnabled && isChineseTarget && LyricSanitizer.hasCensorship(rawLyrics)) {
                LyricSanitizer.decensorChineseLyrics(rawLyrics, originalLyrics) ?: rawLyrics
            } else {
                rawLyrics
            }
            if (isTraditionalTarget) ChineseConverter.toTraditional(decensored) else decensored
        } else {
            null
        }

        val validTitle = rawTranslatedTitle?.takeIf {
            it.isNotBlank() && !translationService.isInvalidTranslation(it)
        }
        val finalTitle = validTitle?.let { title ->
            val decensoredTitle = if (deCensorEnabled && LyricSanitizer.hasCensorship(title)) {
                LyricSanitizer.decensorTitle(title, trackTitle)
            } else {
                title
            }
            if (isTraditionalTarget) ChineseConverter.toTraditional(decensoredTitle) else decensoredTitle
        } ?: fallbackTitle

        return finalTitle to finalLyrics
    }

    private fun shouldTranslateTrack(originalLyrics: String, translatedLyrics: String?): Boolean {
        val aligned = LyricAligner.align(originalLyrics, translatedLyrics)
        return classifyMissingTranslationNotice(
            lyrics = aligned,
            isLoadingLyrics = false,
            targetLanguageCode = aiPreferences.targetLanguage
        ) == MissingTranslationNotice.MISSING_TRANSLATION
    }

    private suspend fun fetchAndPersistLyricsForTrack(
        track: TrackEntity,
        artist: String,
        silentIfFailed: Boolean = false
    ) {
        val isCurrent = { getCurrentTrack()?.id == track.id }
        if (isCurrent()) {
            _uiState.update { it.copy(isLoadingLyrics = true, missingTranslationNotice = MissingTranslationNotice.NONE) }
            syncFloatingLyricsToBridge()
        }
        try {
            val binding = aiPreferences.getManualLyricBinding(track.title, artist)
            val result = if (binding != null) {
                val source = runCatching { LyricSource.valueOf(binding.source) }.getOrNull()
                if (source != null) {
                    UnifiedLyricsService.fetchLyricForCandidate(
                        candidate = LyricCandidateItem(
                            source = source,
                            sourceId = binding.sourceId,
                            extraKey = binding.extraKey,
                            title = track.title,
                            artist = artist
                        ),
                        enableDeCensor = aiPreferences.isDeCensorEnabled
                    )
                } else null
            } else {
                UnifiedLyricsService.fetchLyrics(
                    trackTitle = track.title,
                    artistName = artist,
                    sourcePref = aiPreferences.lyricsSource,
                    targetDurationMs = track.durationMs ?: 0L,
                    enableDeCensor = aiPreferences.isDeCensorEnabled
                )
            }

            if (result != null && result.originalLyrics.isNotBlank()) {
                val needsTranslation = shouldTranslateTrack(result.originalLyrics, result.translatedLyrics)

                var candidateTranslatedTitle = track.translatedTitle
                var candidateTranslatedLyrics = result.translatedLyrics

                if (needsTranslation && (!result.isBilingual || candidateTranslatedLyrics.isNullOrBlank())) {
                    val transResult = try {
                        translationService.translateTrack(
                            trackTitle = track.title,
                            originalLyrics = result.originalLyrics,
                            targetLanguageCode = aiPreferences.targetLanguage,
                            highPriority = true
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    if (transResult != null && transResult.translatedLyrics.isNotBlank()) {
                        candidateTranslatedTitle = transResult.translatedTitle ?: candidateTranslatedTitle
                        candidateTranslatedLyrics = transResult.translatedLyrics
                    }
                }

                val (finalTitle, finalLyrics) = finalizeTrackTranslation(
                    trackTitle = track.title,
                    originalLyrics = result.originalLyrics,
                    rawTranslatedTitle = candidateTranslatedTitle,
                    rawTranslatedLyrics = candidateTranslatedLyrics,
                    fallbackTitle = track.translatedTitle
                )

                repository.updateTrackTranslation(
                    trackId = track.id,
                    translatedTitle = finalTitle,
                    originalLyrics = result.originalLyrics,
                    translatedLyrics = finalLyrics
                )
            } else if (!track.originalLyrics.isNullOrBlank()) {
                autoTranslateExistingTrack(track)
            } else if (!silentIfFailed && isCurrent()) {
                _uiState.update { it.copy(userMessage = NowPlayingMessageKeys.MSG_LYRICS_NOT_FOUND_TRY_MANUAL) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!silentIfFailed && isCurrent()) {
                _uiState.update {
                    it.copy(userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_LYRICS_MATCH_ERROR, e.message.orEmpty()))
                }
            }
        } finally {
            if (isCurrent()) {
                _uiState.update { state ->
                    state.copy(
                        isLoadingLyrics = false,
                        missingTranslationNotice = classifyMissingTranslationNotice(
                            lyrics = state.alignedLyrics,
                            isLoadingLyrics = false,
                            targetLanguageCode = aiPreferences.targetLanguage
                        )
                    )
                }
                syncFloatingLyricsToBridge()
            }
        }
    }

    private suspend fun autoTranslateExistingTrack(track: TrackEntity) {
        val orig = track.originalLyrics ?: return
        if (orig.isBlank()) return
        val isCurrent = { getCurrentTrack()?.id == track.id }
        if (isCurrent()) {
            _uiState.update { it.copy(isRetryingTranslation = true) }
            syncFloatingLyricsToBridge()
        }
        try {
            val transResult = translationService.translateTrack(
                trackTitle = track.title,
                originalLyrics = orig,
                targetLanguageCode = aiPreferences.targetLanguage,
                highPriority = true
            )
            val (finalTitle, finalLyrics) = finalizeTrackTranslation(
                trackTitle = track.title,
                originalLyrics = orig,
                rawTranslatedTitle = transResult.translatedTitle,
                rawTranslatedLyrics = transResult.translatedLyrics,
                fallbackTitle = track.translatedTitle
            )
            if (!finalLyrics.isNullOrBlank()) {
                repository.updateTrackTranslation(
                    trackId = track.id,
                    translatedTitle = finalTitle,
                    originalLyrics = orig,
                    translatedLyrics = finalLyrics
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Keep existing state gracefully; missingTranslationNotice remains visible for manual retry
        } finally {
            if (isCurrent()) {
                _uiState.update { state ->
                    state.copy(
                        isRetryingTranslation = false,
                        missingTranslationNotice = classifyMissingTranslationNotice(
                            lyrics = state.alignedLyrics,
                            isLoadingLyrics = state.isLoadingLyrics,
                            targetLanguageCode = aiPreferences.targetLanguage
                        )
                    )
                }
                syncFloatingLyricsToBridge()
            }
        }
    }

    fun setDisplayMode(mode: LyricDisplayMode) {
        _uiState.update { it.copy(displayMode = mode) }
    }

    fun cycleDisplayMode() {
        val nextMode = when (_uiState.value.displayMode) {
            LyricDisplayMode.BILINGUAL -> LyricDisplayMode.ORIGINAL_ONLY
            LyricDisplayMode.ORIGINAL_ONLY -> LyricDisplayMode.TRANSLATED_ONLY
            LyricDisplayMode.TRANSLATED_ONLY -> LyricDisplayMode.BILINGUAL
        }
        _uiState.update { it.copy(displayMode = nextMode) }
    }

    fun toggleTraditionalMode() {
        val target = !_uiState.value.isTraditionalMode
        aiPreferences.isTraditionalChinese = target
        convertCurrentTrackTranslation(toTraditional = target)
    }

    private fun computeTrackDuration(track: TrackEntity?, aligned: List<BilingualLyricLine>): Long {
        val dbDuration = track?.durationMs ?: 0L
        if (dbDuration > 0L) return dbDuration
        val lastTimed = aligned.lastOrNull { it.startTimeMs != null }?.startTimeMs ?: 0L
        return if (lastTimed > 0L) lastTimed + 8000L else 180_000L
    }

    private fun findActiveLineIndex(lyrics: List<BilingualLyricLine>, posMs: Long): Int {
        if (lyrics.isEmpty()) return -1
        var lastIdx = -1
        for (i in lyrics.indices) {
            val t = lyrics[i].startTimeMs
            if (t != null && t <= posMs) {
                lastIdx = i
            }
        }
        return lastIdx
    }

    fun selectTrack(index: Int, notifyCdPlayer: Boolean = true) {
        val tracks = _uiState.value.albumWithTracks?.tracks ?: return
        if (index in tracks.indices) {
            val previousTrackIndex = _uiState.value.currentTrackIndex
            val delta = kotlin.math.abs(index - previousTrackIndex)
            if (notifyCdPlayer) {
                userWantsPlay = true
                userTrackSelectionLockoutMs = (3500L + delta * 600L).coerceAtMost(10000L)
                userTrackSelectionTimestamp = System.currentTimeMillis()
                userSelectedTrackIndex = index
            }
            val track = tracks[index]
            val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""
            companionAnchorTime = SystemClock.elapsedRealtime()
            companionAnchorPositionMs = 0L

            val cleanTrack = sanitizeTrackForDisplay(track)
            val aligned = LyricAligner.align(cleanTrack.originalLyrics, cleanTrack.translatedLyrics)
            val duration = computeTrackDuration(cleanTrack, aligned)
            currentTrackRawAnnotations = emptyList()
            lastLoadedAnnotationTrackId = null
            lastActiveTrackId = cleanTrack.id
            lastAutoCheckedTrackId = cleanTrack.id
            lyricFetchJob?.cancel()
            epochCounter++

            val gOffset = floatingPreferences.globalOffsetMs
            val manualBinding = aiPreferences.hasManualLyricBinding(cleanTrack.title, artist)
            val notice = classifyMissingTranslationNotice(
                lyrics = aligned,
                isLoadingLyrics = false,
                targetLanguageCode = aiPreferences.targetLanguage
            )

            _uiState.update {
                it.copy(
                    trackEpoch = epochCounter,
                    currentTrackIndex = index,
                    isLoadingLyrics = false,
                    isRetryingTranslation = false,
                    alignedLyrics = aligned,
                    songOffsetMs = 0L,
                    globalOffsetMs = gOffset,
                    lyricOffsetMs = gOffset,
                    currentPositionMs = 0L,
                    trackDurationMs = duration,
                    activeLineIndex = -1,
                    songStory = null,
                    lineAnnotations = emptyMap(),
                    isCdTracklistOpen = false,
                    expandedAnnotationLineIndex = null,
                    hasManualBinding = manualBinding,
                    missingTranslationNotice = notice,
                    annotationLoadState = AnnotationLoadState.LOADING
                )
            }
            updatePlaybackClock(
                positionMs = 0L,
                isPlaying = _uiState.value.isCompanionPlaying,
                durationMs = duration,
                trackEpoch = epochCounter
            )
            syncMetadataToBridge()
            syncFloatingLyricsToBridge()

            if (isNotificationActive) {
                updateMediaNotification()
            }

            trackSelectionJob?.cancel()
            startObservingTrackAnnotations(cleanTrack.id, index)
            trackSelectionJob = viewModelScope.launch {
                val cachedStory = annotationRepository.getSongStory(cleanTrack.id)
                val cachedAnnotations = annotationRepository.getAnnotations(cleanTrack.id)
                if ((cachedStory != null || cachedAnnotations.isNotEmpty()) && _uiState.value.currentTrackIndex == index) {
                    currentTrackRawAnnotations = cachedAnnotations
                    val refLines = cachedAnnotations.map { it.lyricFragment }
                    val currentAligned = _uiState.value.alignedLyrics
                    val hasAsterisks = aiPreferences.isDeCensorEnabled &&
                        currentAligned.any { it.original.contains('*') || it.translation.contains('*') }
                    val finalAligned = if (hasAsterisks && refLines.isNotEmpty()) {
                        val reOriginal = LyricSanitizer.decensorLyrics(cleanTrack.originalLyrics ?: "", refLines)
                        val reZh = LyricSanitizer.decensorChineseLyrics(cleanTrack.translatedLyrics, reOriginal)
                        repository.updateTrackTranslation(cleanTrack.id, cleanTrack.translatedTitle, reOriginal, reZh)
                        LyricAligner.align(reOriginal, reZh)
                    } else currentAligned

                    val lineMap = LyricFragmentMatcher.matchAnnotationsToLines(finalAligned, cachedAnnotations)
                    _uiState.update {
                        it.copy(
                            alignedLyrics = finalAligned,
                            songStory = cachedStory,
                            lineAnnotations = lineMap,
                            annotationLoadState = AnnotationLoadState.LOADED
                        )
                    }
                    syncFloatingLyricsToBridge()
                    if (isNotificationActive) {
                        updateMediaNotification()
                    }
                }

                val savedOffset = lyricOffsetDao.getOffset(cleanTrack.id)?.offsetMs ?: 0L
                if (savedOffset != 0L && _uiState.value.currentTrackIndex == index) {
                    val effectiveOffset = savedOffset + floatingPreferences.globalOffsetMs
                    val livePos = _playbackClockFlow.value.getEstimatedPositionMs()
                    val activeIdx = findActiveLineIndex(_uiState.value.alignedLyrics, livePos + effectiveOffset)
                    _uiState.update {
                        it.copy(
                            songOffsetMs = savedOffset,
                            lyricOffsetMs = effectiveOffset,
                            activeLineIndex = activeIdx
                        )
                    }
                    cdFloatingBridge.updateLyricOffsetMs(effectiveOffset)
                    cdFloatingBridge.updateActiveLineIndex(activeIdx)
                    if (isNotificationActive) {
                        updateMediaNotification()
                    }
                }
            }
            loadAnnotationsForCurrentTrack()
            scheduleAutoLyricsIfNeeded(cleanTrack, artist, aligned)

            // 动态切歌时按近邻优先级静默预热后续曲目的典故与翻译
            val album = _uiState.value.albumWithTracks?.album
            if (album != null && tracks.size > 1) {
                annotationRepository.enqueueAlbumPrefetch(
                    albumId = album.id,
                    artist = album.artist,
                    tracks = tracks,
                    currentTrackIndex = index
                )
            }
            if (notifyCdPlayer && _uiState.value.cdConnectionState == CdConnectionState.CONNECTED) {
                // CdPlayQueueReq.index is 0-based (0 for 1st song, 1 for 2nd song...)
                val cdQueueIndex = if (track.trackNumber > 0) track.trackNumber - 1 else index
                val prevCdQueueIndex = if (previousTrackIndex in tracks.indices) {
                    val prevTrack = tracks[previousTrackIndex]
                    if (prevTrack.trackNumber > 0) prevTrack.trackNumber - 1 else previousTrackIndex
                } else {
                    previousTrackIndex
                }
                shanlingBluetoothManager.playTrack(cdQueueIndex, prevCdQueueIndex)
            }
        }
    }

    private var companionJob: Job? = null

    fun toggleCompanionPlay() {
        val willPlay = !_uiState.value.isCompanionPlaying
        userWantsPlay = willPlay
        if (willPlay) {
            startCompanionInternal()
            if (_uiState.value.cdConnectionState == CdConnectionState.CONNECTED) {
                shanlingBluetoothManager.play()
            }
        } else {
            pauseCompanionInternal()
            if (_uiState.value.cdConnectionState == CdConnectionState.CONNECTED) {
                shanlingBluetoothManager.pause()
            }
        }
    }

    fun startCompanion() {
        userWantsPlay = true
        startCompanionInternal()
        if (_uiState.value.cdConnectionState == CdConnectionState.CONNECTED) {
            shanlingBluetoothManager.play()
        }
    }

    private fun updateMediaNotification(forcePlayingState: Boolean? = null) {
        if (!isNotificationActive && forcePlayingState != true) return
        val state = _uiState.value
        val tracks = state.albumWithTracks?.tracks ?: emptyList()
        val track = tracks.getOrNull(state.currentTrackIndex)
        val album = state.albumWithTracks?.album
        val isPlaying = forcePlayingState ?: state.isCompanionPlaying

        val activeLine = state.alignedLyrics.getOrNull(state.activeLineIndex)
        val activeAnnot = state.lineAnnotations[state.activeLineIndex]

        val lyricSnippet = activeLine?.let {
            if (it.translation.isNotBlank()) "${it.original} • ${it.translation}" else it.original
        }
        val annotSnippet = activeAnnot?.let {
            (it.explanationTranslation ?: it.explanationText).replace("\n", " ").trim().take(60)
        }

        val trackTitle = track?.title ?: if (state.cdCurrentTrackNumber > 0) "Track ${state.cdCurrentTrackNumber}" else "Track ${state.currentTrackIndex + 1}"
        val artist = album?.artist ?: state.cdDeviceName ?: "LinerNotes"
        val albumTitle = album?.title ?: if (state.cdDeviceName != null) "CD 播放中" else ""

        val data = MediaPlaybackNotificationData(
            albumId = album?.id ?: "",
            trackTitle = trackTitle,
            artist = artist,
            albumTitle = albumTitle,
            coverUrl = album?.coverUrl,
            isPlaying = isPlaying,
            positionMs = _playbackClockFlow.value.getEstimatedPositionMs(),
            durationMs = state.trackDurationMs,
            activeLyricSnippet = lyricSnippet,
            activeAnnotationSnippet = annotSnippet,
            hasPrevious = state.currentTrackIndex > 0,
            hasNext = state.currentTrackIndex < (tracks.size - 1).coerceAtLeast(0)
        )
        CompanionPlaybackService.update(context, data)
    }

    private fun startCompanionInternal() {
        companionJob?.cancel()
        isNotificationActive = true
        val startPos = _playbackClockFlow.value.getEstimatedPositionMs()
        companionAnchorTime = SystemClock.elapsedRealtime()
        companionAnchorPositionMs = startPos
        _uiState.update { it.copy(isCompanionPlaying = true, currentPositionMs = startPos) }
        updatePlaybackClock(
            positionMs = startPos,
            isPlaying = true,
            durationMs = _uiState.value.trackDurationMs,
            trackEpoch = _uiState.value.trackEpoch
        )
        updateMediaNotification(forcePlayingState = true)
        companionJob = viewModelScope.launch {
            while (true) {
                delay(100L)
                val currentState = _uiState.value
                if (!currentState.isCompanionPlaying) break

                val elapsed = SystemClock.elapsedRealtime() - companionAnchorTime
                val currentPos = companionAnchorPositionMs + elapsed
                val duration = currentState.trackDurationMs.coerceAtLeast(10_000L)

                if (currentPos >= duration) {
                    val tracks = currentState.albumWithTracks?.tracks ?: emptyList()
                    val nextIndex = currentState.currentTrackIndex + 1
                    if (nextIndex in tracks.indices) {
                        selectTrack(nextIndex, notifyCdPlayer = false)
                        continue
                    } else {
                        _uiState.update {
                            it.copy(
                                isCompanionPlaying = false,
                                currentPositionMs = 0L,
                                activeLineIndex = -1
                            )
                        }
                        updatePlaybackClock(
                            positionMs = 0L,
                            isPlaying = false,
                            durationMs = currentState.trackDurationMs,
                            trackEpoch = currentState.trackEpoch
                        )
                        cdFloatingBridge.updateActiveLineIndex(-1)
                        if (isNotificationActive) {
                            updateMediaNotification(forcePlayingState = false)
                        }
                        break
                    }
                } else {
                    val activeIdx = findActiveLineIndex(
                        currentState.alignedLyrics,
                        currentPos + currentState.lyricOffsetMs
                    )
                    if (activeIdx != currentState.activeLineIndex) {
                        _uiState.update { it.copy(activeLineIndex = activeIdx) }
                        cdFloatingBridge.updateActiveLineIndex(activeIdx)
                        if (isNotificationActive) {
                            updateMediaNotification()
                        }
                    }
                }
            }
        }
    }

    fun pauseCompanion() {
        userWantsPlay = false
        pauseCompanionInternal()
        if (_uiState.value.cdConnectionState == CdConnectionState.CONNECTED) {
            shanlingBluetoothManager.pause()
        }
    }

    private fun pauseCompanionInternal() {
        companionJob?.cancel()
        companionJob = null
        val curPos = _playbackClockFlow.value.getEstimatedPositionMs()
        _uiState.update { it.copy(isCompanionPlaying = false, currentPositionMs = curPos) }
        updatePlaybackClock(
            positionMs = curPos,
            isPlaying = false,
            durationMs = _uiState.value.trackDurationMs,
            trackEpoch = _uiState.value.trackEpoch
        )
        if (isNotificationActive) {
            updateMediaNotification(forcePlayingState = false)
        }
    }

    fun seekCompanion(targetMs: Long, notifyCdPlayer: Boolean = true) {
        if (notifyCdPlayer) {
            userSeekTimestamp = System.currentTimeMillis()
        }
        val state = _uiState.value
        val duration = state.trackDurationMs.coerceAtLeast(1000L)
        val clamped = targetMs.coerceIn(0L, duration)
        companionAnchorTime = SystemClock.elapsedRealtime()
        companionAnchorPositionMs = clamped
        val activeIdx = findActiveLineIndex(state.alignedLyrics, clamped + state.lyricOffsetMs)
        _uiState.update {
            it.copy(
                currentPositionMs = clamped,
                activeLineIndex = activeIdx
            )
        }
        updatePlaybackClock(
            positionMs = clamped,
            isPlaying = state.isCompanionPlaying,
            durationMs = state.trackDurationMs,
            trackEpoch = state.trackEpoch
        )
        cdFloatingBridge.updateActiveLineIndex(activeIdx)
        if (isNotificationActive) {
            updateMediaNotification()
        }
        if (notifyCdPlayer && state.cdConnectionState == CdConnectionState.CONNECTED) {
            shanlingBluetoothManager.seekTo((clamped / 1000).toInt())
        }
    }

    fun adjustSongOffset(deltaMs: Long) {
        val currentTrack = getCurrentTrack()
        val state = _uiState.value
        val newSongOffset = state.songOffsetMs + deltaMs
        val effectiveOffset = newSongOffset + state.globalOffsetMs
        val livePos = _playbackClockFlow.value.getEstimatedPositionMs()
        val activeIdx = findActiveLineIndex(state.alignedLyrics, livePos + effectiveOffset)
        _uiState.update {
            it.copy(
                songOffsetMs = newSongOffset,
                lyricOffsetMs = effectiveOffset,
                activeLineIndex = activeIdx,
                userMessage = NowPlayingMessageKeys.format(
                    NowPlayingMessageKeys.MSG_OFFSET_CALIBRATED,
                    if (newSongOffset >= 0) "+$newSongOffset" else "$newSongOffset"
                )
            )
        }
        cdFloatingBridge.updateLyricOffsetMs(effectiveOffset)
        cdFloatingBridge.updateActiveLineIndex(activeIdx)
        if (currentTrack != null) {
            viewModelScope.launch {
                lyricOffsetDao.saveOffset(LyricOffsetEntity(trackId = currentTrack.id, offsetMs = newSongOffset))
            }
        }
    }

    fun resetSongOffset() {
        val currentTrack = getCurrentTrack()
        val state = _uiState.value
        if (state.songOffsetMs == 0L) return
        val effectiveOffset = state.globalOffsetMs
        val livePos = _playbackClockFlow.value.getEstimatedPositionMs()
        val activeIdx = findActiveLineIndex(state.alignedLyrics, livePos + effectiveOffset)
        _uiState.update {
            it.copy(
                songOffsetMs = 0L,
                lyricOffsetMs = effectiveOffset,
                activeLineIndex = activeIdx,
                userMessage = NowPlayingMessageKeys.MSG_OFFSET_RESET
            )
        }
        cdFloatingBridge.updateLyricOffsetMs(effectiveOffset)
        cdFloatingBridge.updateActiveLineIndex(activeIdx)
        if (currentTrack != null) {
            viewModelScope.launch {
                lyricOffsetDao.deleteOffset(currentTrack.id)
            }
        }
    }

    fun adjustCompanionOffset(deltaMs: Long) {
        adjustSongOffset(deltaMs)
    }

    fun resetCompanionOffset() {
        resetSongOffset()
    }

    fun adjustGlobalOffset(deltaMs: Long) {
        floatingPreferences.globalOffsetMs += deltaMs
    }

    fun resetGlobalOffset() {
        floatingPreferences.globalOffsetMs = 0L
    }

    fun setThemeMode(themeCode: String) {
        aiPreferences.themeMode = themeCode
    }

    fun setAmoledMode(enabled: Boolean) {
        aiPreferences.isAmoledMode = enabled
    }

    fun setAppLanguage(langCode: String) {
        aiPreferences.appLanguage = langCode
    }

    fun setTargetLanguage(langCode: String) {
        aiPreferences.targetLanguage = langCode
    }

    fun setLyricsSource(sourceCode: String) {
        aiPreferences.lyricsSource = sourceCode
    }

    fun setGeniusToken(token: String) {
        aiPreferences.geniusToken = token.trim()
    }

    fun setDiscogsToken(token: String) {
        aiPreferences.discogsToken = token.trim()
    }

    fun setMusixmatchToken(token: String) {
        aiPreferences.musixmatchToken = token.trim()
    }

    fun setLyricAlignment(alignment: Int) {
        aiPreferences.lyricAlignment = alignment
    }

    fun setLyricTextSize(size: Int) {
        aiPreferences.lyricTextSize = size
    }

    fun setDynamicAuroraEnabled(enabled: Boolean) {
        aiPreferences.isDynamicAuroraEnabled = enabled
    }

    fun setWordByWordEnabled(enabled: Boolean) {
        aiPreferences.isWordByWordEnabled = enabled
    }

    fun toggleDeCensor() {
        aiPreferences.isDeCensorEnabled = !aiPreferences.isDeCensorEnabled
        reloadLyrics()
    }

    fun togglePlaybackControls() {
        _uiState.update { it.copy(showPlaybackControls = !it.showPlaybackControls) }
    }

    fun setFuriganaMode(mode: FuriganaMode) {
        _uiState.update { it.copy(furiganaMode = mode) }
    }

    fun cycleFuriganaMode() {
        val nextMode = when (_uiState.value.furiganaMode) {
            FuriganaMode.OFF -> FuriganaMode.HIRAGANA
            FuriganaMode.HIRAGANA -> FuriganaMode.ROMAJI
            FuriganaMode.ROMAJI -> FuriganaMode.OFF
        }
        _uiState.update {
            it.copy(
                furiganaMode = nextMode,
                userMessage = when (nextMode) {
                    FuriganaMode.OFF -> NowPlayingMessageKeys.MSG_FURIGANA_OFF
                    FuriganaMode.HIRAGANA -> NowPlayingMessageKeys.MSG_FURIGANA_HIRAGANA
                    FuriganaMode.ROMAJI -> NowPlayingMessageKeys.MSG_FURIGANA_ROMAJI
                }
            )
        }
    }

    fun toggleDiscViewExpanded() {
        _uiState.update { it.copy(isDiscViewExpanded = !it.isDiscViewExpanded) }
    }

    fun getExportableLrc(): String {
        val state = _uiState.value
        val track = getCurrentTrack()
        val album = state.albumWithTracks?.album
        return LrcExporter.generateLrc(
            lines = state.alignedLyrics,
            offsetMs = state.lyricOffsetMs,
            title = track?.title,
            artist = album?.artist,
            album = album?.title
        )
    }

    fun forcePrewarmAlbum() {
        val album = _uiState.value.albumWithTracks?.album ?: return
        val tracks = _uiState.value.albumWithTracks?.tracks ?: return
        annotationRepository.enqueueAlbumPrefetch(
            albumId = album.id,
            artist = album.artist,
            tracks = tracks,
            currentTrackIndex = _uiState.value.currentTrackIndex,
            forceRefresh = true
        )
        _uiState.update { it.copy(userMessage = NowPlayingMessageKeys.MSG_ALBUM_PREWARM_STARTED) }
    }

    fun loadAnnotationsForCurrentTrack(forceRefresh: Boolean = false) {
        val tracks = _uiState.value.albumWithTracks?.tracks ?: return
        val index = _uiState.value.currentTrackIndex
        val track = tracks.getOrNull(index) ?: return
        val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""

        if (!forceRefresh && track.id == lastLoadedAnnotationTrackId && _uiState.value.lineAnnotations.isNotEmpty()) {
            return
        }

        val lyricTexts = _uiState.value.alignedLyrics.map { it.original }.ifEmpty {
            track.originalLyrics?.lines()
                ?.map { it.replace(Regex("""^\[\d+:\d+(?:\.\d+)?\]"""), "").trim() }
                ?.filter { it.isNotBlank() && !it.startsWith("[") } ?: emptyList()
        }

        val isTrad = _uiState.value.isTraditionalMode ||
            aiPreferences.isTraditionalChinese ||
            aiPreferences.targetLanguage == "zh-TW" ||
            TranslationTargetLanguage.fromCode(aiPreferences.targetLanguage) == TranslationTargetLanguage.ZH_TW ||
            ChineseConverter.isTraditional(track.translatedLyrics) ||
            ChineseConverter.isTraditional(track.translatedTitle)

        loadAnnotationsJob?.cancel()
        startObservingTrackAnnotations(track.id, index)
        loadAnnotationsJob = viewModelScope.launch {
            val hasExisting = _uiState.value.songStory != null || _uiState.value.lineAnnotations.isNotEmpty()
            _uiState.update {
                it.copy(
                    isLoadingAnnotations = true,
                    isTraditionalMode = isTrad,
                    annotationLoadState = if (hasExisting) AnnotationLoadState.LOADED else AnnotationLoadState.LOADING
                )
            }
            syncFloatingLyricsToBridge()
            val result = annotationRepository.fetchAndCacheAnnotations(track, artist, lyricTexts, forceRefresh)
            if (_uiState.value.currentTrackIndex != index) return@launch
            result.onSuccess { (story, annotations) ->
                lastLoadedAnnotationTrackId = track.id
                currentTrackRawAnnotations = annotations
                val currentAligned = _uiState.value.alignedLyrics
                val refFragments = annotations.map { it.lyricFragment }
                val curTrack = getCurrentTrack()
                val hasAsterisks = aiPreferences.isDeCensorEnabled &&
                    currentAligned.any { it.original.contains('*') || it.translation.contains('*') }

                val finalAligned = if (hasAsterisks && curTrack != null && refFragments.isNotEmpty()) {
                    val decensoredOrig = LyricSanitizer.decensorLyrics(curTrack.originalLyrics ?: "", refFragments)
                    val decensoredZh = LyricSanitizer.decensorChineseLyrics(curTrack.translatedLyrics, decensoredOrig)
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.updateTrackTranslation(curTrack.id, curTrack.translatedTitle, decensoredOrig, decensoredZh)
                    }
                    LyricAligner.align(decensoredOrig, decensoredZh)
                } else currentAligned

                val lineMap = LyricFragmentMatcher.matchAnnotationsToLines(
                    finalAligned,
                    annotations
                )
                val hasContent = (story != null || lineMap.isNotEmpty())
                _uiState.update {
                    it.copy(
                        alignedLyrics = finalAligned,
                        songStory = story ?: it.songStory,
                        lineAnnotations = lineMap,
                        isLoadingAnnotations = false,
                        isTraditionalMode = isTrad,
                        annotationLoadState = if (hasContent || lineMap.isNotEmpty()) {
                            AnnotationLoadState.LOADED
                        } else {
                            AnnotationLoadState.EMPTY
                        }
                    )
                }
                syncFloatingLyricsToBridge()
                if (isNotificationActive) {
                    updateMediaNotification()
                }
            }.onFailure {
                lastLoadedAnnotationTrackId = null
                val hasContent = (_uiState.value.songStory != null || _uiState.value.lineAnnotations.isNotEmpty())
                _uiState.update {
                    it.copy(
                        isLoadingAnnotations = false,
                        annotationLoadState = if (hasContent) AnnotationLoadState.LOADED else AnnotationLoadState.FAILED
                    )
                }
                syncFloatingLyricsToBridge()
            }
        }
    }

    fun openAnnotation(annotation: LyricAnnotationEntity) {
        _uiState.update {
            it.copy(
                selectedAnnotation = annotation,
                isAnnotationSheetOpen = true
            )
        }
        if (annotation.explanationTranslation.isNullOrBlank() &&
            !AiAnnotationCurator.isAlreadyChinese(annotation.explanationText) &&
            !_uiState.value.isTranslatingAnnotation
        ) {
            translateAnnotation(annotation)
        }
    }

    fun retryAnnotationTranslation() {
        val selected = _uiState.value.selectedAnnotation ?: return
        translateAnnotation(selected)
    }

    fun dismissAnnotationSheet() {
        _uiState.update {
            it.copy(
                isAnnotationSheetOpen = false,
                selectedAnnotation = null
            )
        }
    }

    fun openSongStorySheet(isOpen: Boolean) {
        _uiState.update { it.copy(isSongStorySheetOpen = isOpen) }
        if (isOpen) {
            val story = _uiState.value.songStory
            if (story != null &&
                story.descriptionTranslation.isNullOrBlank() &&
                !AiAnnotationCurator.isAlreadyChinese(story.descriptionPlain) &&
                !_uiState.value.isTranslatingSongStory
            ) {
                translateSongStory(story)
            }
        }
    }

    fun retrySongStoryTranslation() {
        val story = _uiState.value.songStory ?: return
        translateSongStory(story)
    }

    fun toggleSongStoryExpanded() {
        val willExpand = !_uiState.value.isSongStoryExpanded
        _uiState.update { it.copy(isSongStoryExpanded = willExpand) }
        if (willExpand) {
            val story = _uiState.value.songStory
            if (story != null &&
                story.descriptionTranslation.isNullOrBlank() &&
                !AiAnnotationCurator.isAlreadyChinese(story.descriptionPlain) &&
                !_uiState.value.isTranslatingSongStory
            ) {
                translateSongStory(story)
            }
        }
    }

    fun translateAnnotation(annotation: LyricAnnotationEntity, lineIndex: Int? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTranslatingAnnotation = true) }
            try {
                val updated = annotationRepository.translateAnnotation(annotation)
                _uiState.update { state ->
                    val updatedMap = state.lineAnnotations.mapValues { (idx, v) ->
                        val matches = if (lineIndex != null && idx == lineIndex) {
                            true
                        } else if (updated.id > 0L && v.id > 0L) {
                            v.id == updated.id
                        } else {
                            v.lyricFragment == updated.lyricFragment && v.explanationText == updated.explanationText
                        }
                        if (matches) updated else v
                    }
                    val isSelectedMatch = state.selectedAnnotation?.let { sel ->
                        (updated.id > 0L && sel.id > 0L && sel.id == updated.id) ||
                            (sel.lyricFragment == updated.lyricFragment && sel.explanationText == updated.explanationText)
                    } ?: false
                    state.copy(
                        isTranslatingAnnotation = false,
                        selectedAnnotation = if (isSelectedMatch) updated else state.selectedAnnotation,
                        lineAnnotations = updatedMap
                    )
                }
                syncFloatingLyricsToBridge()
                if (isNotificationActive) {
                    updateMediaNotification()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isTranslatingAnnotation = false) }
            }
        }
    }

    fun translateSongStory(story: SongStoryEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTranslatingSongStory = true) }
            try {
                val updated = annotationRepository.translateSongStory(story)
                _uiState.update {
                    it.copy(
                        isTranslatingSongStory = false,
                        songStory = updated
                    )
                }
                syncFloatingLyricsToBridge()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isTranslatingSongStory = false) }
            }
        }
    }

    fun onLyricLineClicked(lineIndex: Int, line: BilingualLyricLine) {
        if (line.startTimeMs != null) {
            val targetPos = (line.startTimeMs - _uiState.value.lyricOffsetMs).coerceAtLeast(0L)
            seekCompanion(targetPos)
        }
    }

    fun onLyricLineClicked(line: BilingualLyricLine) {
        val lineIndex = _uiState.value.alignedLyrics.indexOfFirst { it.lineNumber == line.lineNumber }
        onLyricLineClicked(if (lineIndex >= 0) lineIndex else 0, line)
    }

    fun toggleInlineAnnotation(lineIndex: Int) {
        val willExpand = _uiState.value.expandedAnnotationLineIndex != lineIndex
        _uiState.update { current ->
            val newIndex = if (current.expandedAnnotationLineIndex == lineIndex) null else lineIndex
            current.copy(expandedAnnotationLineIndex = newIndex)
        }
        if (willExpand) {
            val annot = _uiState.value.lineAnnotations[lineIndex]
            if (annot != null && annot.explanationTranslation.isNullOrBlank() && !AiAnnotationCurator.isAlreadyChinese(annot.explanationText) && !_uiState.value.isTranslatingAnnotation) {
                translateAnnotation(annot, lineIndex)
            }
        }
    }

    fun collapseInlineAnnotation() {
        _uiState.update { it.copy(expandedAnnotationLineIndex = null) }
    }

    fun toggleImmersiveMode() {
        _uiState.update { it.copy(isImmersiveMode = !it.isImmersiveMode) }
    }

    fun setImmersiveMode(enabled: Boolean) {
        _uiState.update { it.copy(isImmersiveMode = enabled) }
    }

    fun toggleCalibrationBar() {
        _uiState.update { it.copy(showCalibrationBar = !it.showCalibrationBar) }
    }

    fun onExternalCdStateReceived(queueIndex: Int, posMs: Long, isPlaying: Boolean) {
        if (queueIndex < 0) return
        val tracks = _uiState.value.albumWithTracks?.tracks
        val targetIndex = if (tracks.isNullOrEmpty()) {
            queueIndex
        } else {
            resolveTrackIndex(tracks, queueIndex)
        }

        val now = System.currentTimeMillis()
        val isWithinLockout = (now - userTrackSelectionTimestamp) < userTrackSelectionLockoutMs

        if (isWithinLockout) {
            if (targetIndex != userSelectedTrackIndex) {
                return
            }
            if (!isPlaying && userWantsPlay) {
                shanlingBluetoothManager.play()
            }
            if (now - userTrackSelectionTimestamp > 1500L) {
                userTrackSelectionTimestamp = 0L
            }
        }

        if (targetIndex != -1 && targetIndex != _uiState.value.currentTrackIndex) {
            if (!tracks.isNullOrEmpty() && targetIndex in tracks.indices) {
                selectTrack(targetIndex, notifyCdPlayer = false)
            } else {
                _uiState.update { it.copy(currentTrackIndex = targetIndex) }
                if (isNotificationActive) {
                    updateMediaNotification()
                }
            }
        }
        if (now - userSeekTimestamp >= 1500L && posMs > 0L) {
            seekCompanion(posMs, notifyCdPlayer = false)
        }
        if (isPlaying && !_uiState.value.isCompanionPlaying) {
            startCompanionInternal()
        } else if (!isPlaying && _uiState.value.isCompanionPlaying) {
            if (userWantsPlay) {
                shanlingBluetoothManager.play()
            } else {
                pauseCompanionInternal()
            }
        }
    }

    private fun resolveTrackIndex(tracks: List<TrackEntity>, cdQueueIndex: Int): Int {
        if (tracks.isEmpty()) return -1
        val physicalCdTrackNo = cdQueueIndex + 1

        if (cdQueueIndex in tracks.indices && tracks[cdQueueIndex].trackNumber == physicalCdTrackNo) {
            return cdQueueIndex
        }

        val exactTrackNumberMatch = tracks.indexOfFirst { it.trackNumber == physicalCdTrackNo }
        if (exactTrackNumberMatch != -1) return exactTrackNumberMatch

        if (cdQueueIndex in tracks.indices) return cdQueueIndex

        return 0
    }

    fun openCdTracklist(isOpen: Boolean) {
        _uiState.update { it.copy(isCdTracklistOpen = isOpen) }
    }

    fun openCdMatchAlbum(isOpen: Boolean) {
        _uiState.update { it.copy(isCdMatchAlbumOpen = isOpen) }
    }

    fun playCdTrack(trackIndex: Int) {
        userWantsPlay = true
        val tracks = _uiState.value.albumWithTracks?.tracks ?: emptyList()
        if (trackIndex in tracks.indices) {
            selectTrack(trackIndex, notifyCdPlayer = true)
        } else {
            val previousTrackIndex = _uiState.value.currentTrackIndex
            val delta = kotlin.math.abs(trackIndex - previousTrackIndex)
            userTrackSelectionLockoutMs = (3500L + delta * 600L).coerceAtMost(10000L)
            userTrackSelectionTimestamp = System.currentTimeMillis()
            userSelectedTrackIndex = trackIndex
            _uiState.update { it.copy(currentTrackIndex = trackIndex, isCdTracklistOpen = false) }
            shanlingBluetoothManager.playTrack(trackIndex, previousTrackIndex)
        }
        _uiState.update { it.copy(isCdTracklistOpen = false) }
        startCompanionInternal()
    }

    fun switchAlbum(albumId: String) {
        if (currentAlbumId != albumId) {
            currentAlbumId = albumId
            lastActiveTrackId = null
            lastAutoCheckedTrackId = null
            lyricFetchJob?.cancel()
            loadBooklet(albumId)
            _uiState.update { it.copy(isCdTracklistOpen = false, isCdMatchAlbumOpen = false) }
        }
    }

    fun saveAndBindMatchedAlbum(album: AlbumEntity, tracks: List<TrackEntity>) {
        viewModelScope.launch {
            val savedTracks = repository.saveAlbum(album, tracks)
            switchAlbum(album.id)
            _uiState.update {
                it.copy(
                    isCdMatchAlbumOpen = false,
                    isCdTracklistOpen = false,
                    userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_CD_ALBUM_MATCHED, album.title)
                )
            }
            batchFetchOfficialLyricsAlbum()
            annotationRepository.enqueueAlbumPrefetch(album.id, album.artist, savedTracks)
            batchTranslationManager.autoFillMissingTranslations(album.id, album.title, savedTracks)
        }
    }

    fun openCdSheet(isOpen: Boolean) {
        _uiState.update { it.copy(isCdSheetOpen = isOpen) }
    }

    fun getPairedBluetoothDevices(): List<BluetoothDevice> {
        return shanlingBluetoothManager.getAllPairedDevices()
    }

    fun connectCdPlayer(device: BluetoothDevice? = null) {
        shanlingBluetoothManager.connectToDevice(device)
    }

    fun disconnectCdPlayer() {
        shanlingBluetoothManager.disconnect()
    }

    override fun onCleared() {
        super.onCleared()
        isNotificationActive = false
        mediaNotificationManager.commandHandler = null
        mediaNotificationManager.clear()
        CompanionPlaybackService.stop(context)
        cdFloatingBridge.clearTransportCallbacks()
        cdFloatingBridge.updateClock(PlaybackClockState())
        loadBookletJob?.cancel()
        loadAnnotationsJob?.cancel()
        annotationObserverJob?.cancel()
        trackSelectionJob?.cancel()
        companionJob?.cancel()
        lyricFetchJob?.cancel()
        candidateSearchJob?.cancel()
        shanlingBluetoothManager.disconnect()
    }

    fun previousTrack() {
        val target = _uiState.value.currentTrackIndex - 1
        if (target >= 0) {
            playCdTrack(target)
        } else {
            seekCompanion(0L)
        }
    }

    fun nextTrack() {
        val tracks = _uiState.value.albumWithTracks?.tracks
        val totalCount = if (!tracks.isNullOrEmpty()) tracks.size else _uiState.value.cdTotalTracks
        val target = _uiState.value.currentTrackIndex + 1
        if (totalCount > 0 && target < totalCount) {
            playCdTrack(target)
        }
    }

    fun updateAmbientColor(color: Color) {
        _uiState.update { it.copy(ambientCoverColor = color) }
    }

    fun openEditSheet(isOpen: Boolean) {
        _uiState.update { it.copy(isEditingSheetOpen = isOpen) }
    }

    fun openSettings(isOpen: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = isOpen) }
    }

    fun saveManualEdits(trackId: Long, newTitleZh: String?, newOriginal: String?, newTranslated: String?) {
        viewModelScope.launch {
            repository.updateTrackTranslation(
                trackId = trackId,
                translatedTitle = newTitleZh,
                originalLyrics = newOriginal,
                translatedLyrics = newTranslated
            )
            _uiState.update { it.copy(isEditingSheetOpen = false, userMessage = NowPlayingMessageKeys.MSG_MANUAL_EDITS_SAVED) }
        }
    }

    fun setTranslateMenuOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isTranslateMenuOpen = isOpen) }
    }

    fun onAiTranslateClicked() {
        _uiState.update { it.copy(isTranslateMenuOpen = true) }
    }

    fun reloadLyrics() {
        val currentTrack = getCurrentTrack() ?: return
        val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""
        lyricFetchJob?.cancel()
        lyricFetchJob = viewModelScope.launch {
            fetchAndPersistLyricsForTrack(currentTrack, artist, silentIfFailed = false)
        }
    }

    fun retryMissingTranslation() {
        val currentTrack = getCurrentTrack() ?: return
        if (currentTrack.originalLyrics.isNullOrBlank()) {
            reloadLyrics()
            return
        }
        lyricFetchJob?.cancel()
        lyricFetchJob = viewModelScope.launch {
            autoTranslateExistingTrack(currentTrack)
        }
    }

    fun switchToChineseTarget() {
        aiPreferences.targetLanguage = if (_uiState.value.isTraditionalMode) {
            TranslationTargetLanguage.ZH_TW.code
        } else {
            TranslationTargetLanguage.ZH_CN.code
        }
        retryMissingTranslation()
    }

    fun openManualSearchSheet() {
        val currentTrack = getCurrentTrack()
        val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""
        val defaultQuery = "${currentTrack?.title.orEmpty()} $artist".trim()
        val hasBinding = currentTrack != null && aiPreferences.hasManualLyricBinding(currentTrack.title, artist)
        _uiState.update {
            it.copy(
                isManualSearchSheetOpen = true,
                isSettingsOpen = false,
                isTranslateMenuOpen = false,
                manualSearchQuery = defaultQuery,
                manualCandidates = emptyList(),
                isSearchingCandidates = false,
                candidateSearchError = null,
                hasManualBinding = hasBinding
            )
        }
        if (defaultQuery.isNotBlank()) {
            searchManualCandidates(defaultQuery)
        }
    }

    fun closeManualSearchSheet() {
        candidateSearchJob?.cancel()
        _uiState.update { it.copy(isManualSearchSheetOpen = false) }
    }

    fun searchManualCandidates(query: String) {
        candidateSearchJob?.cancel()
        val targetDurationMs = getCurrentTrack()?.durationMs ?: _uiState.value.trackDurationMs
        _uiState.update {
            it.copy(
                manualSearchQuery = query,
                isSearchingCandidates = true,
                candidateSearchError = null
            )
        }
        candidateSearchJob = viewModelScope.launch {
            try {
                val results = UnifiedLyricsService.searchLyricCandidates(
                    query = query,
                    targetDurationMs = targetDurationMs
                )
                _uiState.update {
                    it.copy(
                        manualCandidates = results,
                        isSearchingCandidates = false,
                        candidateSearchError = if (results.isEmpty()) NowPlayingMessageKeys.CANDIDATE_NOT_FOUND else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearchingCandidates = false,
                        candidateSearchError = NowPlayingMessageKeys.CANDIDATE_SEARCH_FAILED
                    )
                }
            }
        }
    }

    fun applyManualLyricCandidate(candidate: LyricCandidateItem) {
        if (_uiState.value.isApplyingCandidate) return
        val currentTrack = getCurrentTrack() ?: return
        val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""
        _uiState.update { it.copy(isApplyingCandidate = true) }
        viewModelScope.launch {
            var success = false
            try {
                val result = UnifiedLyricsService.fetchLyricForCandidate(
                    candidate = candidate,
                    enableDeCensor = aiPreferences.isDeCensorEnabled
                )
                if (result != null && result.originalLyrics.isNotBlank()) {
                    aiPreferences.saveManualLyricBinding(
                        title = currentTrack.title,
                        artist = artist,
                        source = candidate.source.name,
                        sourceId = candidate.sourceId,
                        extraKey = candidate.extraKey
                    )
                    var candidateTranslatedLyrics = result.translatedLyrics
                    var candidateTranslatedTitle = currentTrack.translatedTitle
                    val needsTranslation = shouldTranslateTrack(result.originalLyrics, result.translatedLyrics)

                    if (needsTranslation && (!result.isBilingual || candidateTranslatedLyrics.isNullOrBlank())) {
                        val transResult = try {
                            translationService.translateTrack(
                                trackTitle = currentTrack.title,
                                originalLyrics = result.originalLyrics,
                                targetLanguageCode = aiPreferences.targetLanguage,
                                highPriority = true
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                        if (transResult != null && transResult.translatedLyrics.isNotBlank()) {
                            candidateTranslatedTitle = transResult.translatedTitle ?: candidateTranslatedTitle
                            candidateTranslatedLyrics = transResult.translatedLyrics
                        }
                    }

                    val (finalTitle, finalLyrics) = finalizeTrackTranslation(
                        trackTitle = currentTrack.title,
                        originalLyrics = result.originalLyrics,
                        rawTranslatedTitle = candidateTranslatedTitle,
                        rawTranslatedLyrics = candidateTranslatedLyrics,
                        fallbackTitle = currentTrack.translatedTitle
                    )

                    repository.updateTrackTranslation(
                        trackId = currentTrack.id,
                        translatedTitle = finalTitle,
                        originalLyrics = result.originalLyrics,
                        translatedLyrics = finalLyrics
                    )
                    success = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                success = false
            } finally {
                _uiState.update { state ->
                    state.copy(
                        isApplyingCandidate = false,
                        isManualSearchSheetOpen = false,
                        hasManualBinding = success || state.hasManualBinding,
                        missingTranslationNotice = classifyMissingTranslationNotice(
                            lyrics = state.alignedLyrics,
                            isLoadingLyrics = state.isLoadingLyrics,
                            targetLanguageCode = aiPreferences.targetLanguage
                        ),
                        userMessage = if (success) NowPlayingMessageKeys.MSG_CANDIDATE_APPLIED else NowPlayingMessageKeys.MSG_CANDIDATE_FAILED
                    )
                }
            }
        }
    }

    fun resetManualLyricToAuto() {
        val currentTrack = getCurrentTrack() ?: return
        val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""
        aiPreferences.clearManualLyricBinding(currentTrack.title, artist)
        _uiState.update {
            it.copy(
                isManualSearchSheetOpen = false,
                hasManualBinding = false,
                userMessage = NowPlayingMessageKeys.MSG_AUTO_MATCH_RESTORED
            )
        }
        reloadLyrics()
    }

    fun fetchOfficialLyricsCurrentTrack() {
        _uiState.update { it.copy(isTranslateMenuOpen = false) }
        val currentTrack = getCurrentTrack() ?: return
        val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true, isLoadingLyrics = true, userMessage = NowPlayingMessageKeys.MSG_FETCHING_OFFICIAL_LYRICS) }
            try {
                val result = UnifiedLyricsService.fetchLyrics(
                    trackTitle = currentTrack.title,
                    artistName = artist,
                    sourcePref = aiPreferences.lyricsSource,
                    targetDurationMs = currentTrack.durationMs ?: 0L,
                    enableDeCensor = aiPreferences.isDeCensorEnabled
                )
                if (result != null && result.originalLyrics.isNotBlank()) {
                    val (officialTitle, officialLyrics) = finalizeTrackTranslation(
                        trackTitle = currentTrack.title,
                        originalLyrics = result.originalLyrics,
                        rawTranslatedTitle = currentTrack.translatedTitle,
                        rawTranslatedLyrics = result.translatedLyrics,
                        fallbackTitle = currentTrack.translatedTitle
                    )
                    repository.updateTrackTranslation(
                        trackId = currentTrack.id,
                        translatedTitle = officialTitle,
                        originalLyrics = result.originalLyrics,
                        translatedLyrics = officialLyrics
                    )

                    val needsTranslation = shouldTranslateTrack(result.originalLyrics, officialLyrics)
                    if (needsTranslation && !result.isBilingual && aiPreferences.lyricsSource == AiPreferences.LyricsSourcePreference.AUTO_FIRST.code) {
                        _uiState.update { it.copy(userMessage = NowPlayingMessageKeys.MSG_OFFICIAL_MATCHED_TRANSLATING) }
                        val transResult = translationService.translateTrack(
                            trackTitle = currentTrack.title,
                            originalLyrics = result.originalLyrics,
                            targetLanguageCode = aiPreferences.targetLanguage,
                            highPriority = true
                        )
                        val (finalTitle, finalLyrics) = finalizeTrackTranslation(
                            trackTitle = currentTrack.title,
                            originalLyrics = result.originalLyrics,
                            rawTranslatedTitle = transResult.translatedTitle,
                            rawTranslatedLyrics = transResult.translatedLyrics,
                            fallbackTitle = officialTitle
                        )
                        if (!finalLyrics.isNullOrBlank()) {
                            repository.updateTrackTranslation(
                                trackId = currentTrack.id,
                                translatedTitle = finalTitle,
                                originalLyrics = result.originalLyrics,
                                translatedLyrics = finalLyrics
                            )
                            _uiState.update { it.copy(isTranslating = false, isLoadingLyrics = false, userMessage = NowPlayingMessageKeys.MSG_OFFICIAL_AND_TRANSLATION_SAVED) }
                        } else {
                            _uiState.update { it.copy(isTranslating = false, isLoadingLyrics = false, userMessage = NowPlayingMessageKeys.MSG_OFFICIAL_SAVED_TRANSLATION_FAILED) }
                        }
                    } else {
                        val msg = if (result.isBilingual && !officialLyrics.isNullOrBlank()) {
                            NowPlayingMessageKeys.MSG_OFFICIAL_BILINGUAL_SAVED
                        } else {
                            NowPlayingMessageKeys.MSG_OFFICIAL_ORIGINAL_SAVED
                        }
                        _uiState.update { it.copy(isTranslating = false, isLoadingLyrics = false, userMessage = msg) }
                    }
                } else {
                    if (aiPreferences.lyricsSource == AiPreferences.LyricsSourcePreference.AUTO_FIRST.code && !currentTrack.originalLyrics.isNullOrBlank()) {
                        if (shouldTranslateTrack(currentTrack.originalLyrics, currentTrack.translatedLyrics)) {
                            _uiState.update { it.copy(userMessage = NowPlayingMessageKeys.MSG_FALLBACK_MACHINE_TRANSLATING) }
                            val transResult = translationService.translateTrack(
                                trackTitle = currentTrack.title,
                                originalLyrics = currentTrack.originalLyrics,
                                targetLanguageCode = aiPreferences.targetLanguage,
                                highPriority = true
                            )
                            val (finalTitle, finalLyrics) = finalizeTrackTranslation(
                                trackTitle = currentTrack.title,
                                originalLyrics = currentTrack.originalLyrics,
                                rawTranslatedTitle = transResult.translatedTitle,
                                rawTranslatedLyrics = transResult.translatedLyrics,
                                fallbackTitle = currentTrack.translatedTitle
                            )
                            if (!finalLyrics.isNullOrBlank()) {
                                repository.updateTrackTranslation(
                                    trackId = currentTrack.id,
                                    translatedTitle = finalTitle,
                                    originalLyrics = currentTrack.originalLyrics,
                                    translatedLyrics = finalLyrics
                                )
                                _uiState.update { it.copy(isTranslating = false, isLoadingLyrics = false, userMessage = NowPlayingMessageKeys.MSG_TRANSLATION_SAVED) }
                            } else {
                                _uiState.update { it.copy(isTranslating = false, isLoadingLyrics = false, userMessage = NowPlayingMessageKeys.MSG_MACHINE_TRANSLATION_FAILED) }
                            }
                        } else {
                            _uiState.update { it.copy(isTranslating = false, isLoadingLyrics = false, userMessage = NowPlayingMessageKeys.MSG_TRACK_NO_TRANSLATION_NEEDED) }
                        }
                    } else {
                        _uiState.update { it.copy(isTranslating = false, isLoadingLyrics = false, userMessage = NowPlayingMessageKeys.MSG_LYRICS_NOT_FOUND_TRY_SOURCE) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        isLoadingLyrics = false,
                        userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_LYRICS_MATCH_ERROR, e.message.orEmpty())
                    )
                }
            } finally {
                _uiState.update { state ->
                    state.copy(
                        isTranslating = false,
                        isLoadingLyrics = false,
                        missingTranslationNotice = classifyMissingTranslationNotice(
                            lyrics = state.alignedLyrics,
                            isLoadingLyrics = false,
                            targetLanguageCode = aiPreferences.targetLanguage
                        )
                    )
                }
                syncFloatingLyricsToBridge()
            }
        }
    }

    fun batchFetchOfficialLyricsAlbum() {
        _uiState.update { it.copy(isTranslateMenuOpen = false) }
        val tracks = _uiState.value.albumWithTracks?.tracks ?: return
        val artist = _uiState.value.albumWithTracks?.album?.artist ?: ""
        if (tracks.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTranslating = true,
                    userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_BATCH_FETCHING_START, tracks.size)
                )
            }
            var matchedCount = 0
            try {
                for ((index, track) in tracks.withIndex()) {
                    _uiState.update {
                        it.copy(
                            userMessage = NowPlayingMessageKeys.format(
                                NowPlayingMessageKeys.MSG_BATCH_FETCHING_PROGRESS,
                                index + 1,
                                tracks.size,
                                track.title
                            )
                        )
                    }
                    val result = UnifiedLyricsService.fetchLyrics(
                        trackTitle = track.title,
                        artistName = artist,
                        sourcePref = aiPreferences.lyricsSource,
                        targetDurationMs = track.durationMs ?: 0L,
                        enableDeCensor = aiPreferences.isDeCensorEnabled
                    )
                    if (result != null && result.originalLyrics.isNotBlank()) {
                        val (finalTitle, finalLyrics) = finalizeTrackTranslation(
                            trackTitle = track.title,
                            originalLyrics = result.originalLyrics,
                            rawTranslatedTitle = track.translatedTitle,
                            rawTranslatedLyrics = result.translatedLyrics,
                            fallbackTitle = track.translatedTitle
                        )
                        repository.updateTrackTranslation(
                            trackId = track.id,
                            translatedTitle = finalTitle,
                            originalLyrics = result.originalLyrics,
                            translatedLyrics = finalLyrics
                        )
                        matchedCount++
                    }
                }
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        userMessage = NowPlayingMessageKeys.format(
                            NowPlayingMessageKeys.MSG_BATCH_FETCHING_DONE,
                            matchedCount,
                            tracks.size
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_BATCH_FETCHING_ERROR, e.message.orEmpty())
                    )
                }
            }
        }
    }

    fun startBatchAlbumTranslation() {
        _uiState.update { it.copy(isTranslateMenuOpen = false) }
        val album = _uiState.value.albumWithTracks?.album ?: return
        batchTranslationManager.startBatchTranslation(album.id, album.title)
    }

    fun cancelBatchAlbumTranslation() {
        batchTranslationManager.cancelBatchTranslation()
    }

    fun retranslateCurrentTrack() {
        _uiState.update { it.copy(isTranslateMenuOpen = false) }
        val currentTrack = getCurrentTrack() ?: return
        if (currentTrack.originalLyrics.isNullOrBlank()) {
            _uiState.update { it.copy(userMessage = NowPlayingMessageKeys.MSG_NO_LYRICS_TO_TRANSLATE) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true, userMessage = NowPlayingMessageKeys.MSG_TRANSLATING_LINE_BY_LINE) }
            try {
                val result = translationService.translateTrack(
                    trackTitle = currentTrack.title,
                    originalLyrics = currentTrack.originalLyrics,
                    targetLanguageCode = aiPreferences.targetLanguage,
                    highPriority = true
                )
                val (finalTitle, finalLyrics) = finalizeTrackTranslation(
                    trackTitle = currentTrack.title,
                    originalLyrics = currentTrack.originalLyrics,
                    rawTranslatedTitle = result.translatedTitle,
                    rawTranslatedLyrics = result.translatedLyrics,
                    fallbackTitle = currentTrack.translatedTitle
                )
                if (!finalLyrics.isNullOrBlank()) {
                    repository.updateTrackTranslation(
                        trackId = currentTrack.id,
                        translatedTitle = finalTitle,
                        originalLyrics = currentTrack.originalLyrics,
                        translatedLyrics = finalLyrics
                    )
                    _uiState.update { it.copy(isTranslating = false, userMessage = NowPlayingMessageKeys.MSG_TRANSLATION_ALIGNED_SAVED) }
                } else {
                    _uiState.update { it.copy(isTranslating = false, userMessage = NowPlayingMessageKeys.MSG_TRANSLATION_EMPTY_KEPT) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_TRANSLATION_ERROR, e.message.orEmpty())
                    )
                }
            }
        }
    }

    fun convertCurrentTrackTranslation(toTraditional: Boolean) {
        _uiState.update { it.copy(isTranslateMenuOpen = false) }
        aiPreferences.isTraditionalChinese = toTraditional
        val currentTrack = getCurrentTrack() ?: return
        val hasTrackTrans = !currentTrack.translatedLyrics.isNullOrBlank() || !currentTrack.translatedTitle.isNullOrBlank()
        val hasEditorialTrans = _uiState.value.songStory != null || _uiState.value.lineAnnotations.isNotEmpty()
        if (!hasTrackTrans && !hasEditorialTrans) {
            _uiState.update { it.copy(isTraditionalMode = toTraditional, userMessage = NowPlayingMessageKeys.MSG_NO_TRANSLATION_TO_CONVERT) }
            return
        }

        viewModelScope.launch {
            val newTitle = if (toTraditional) {
                ChineseConverter.toTraditional(currentTrack.translatedTitle)
            } else {
                ChineseConverter.toSimplified(currentTrack.translatedTitle)
            }
            val newLyrics = if (toTraditional) {
                ChineseConverter.toTraditional(currentTrack.translatedLyrics)
            } else {
                ChineseConverter.toSimplified(currentTrack.translatedLyrics)
            }

            if (hasTrackTrans) {
                repository.updateTrackTranslation(
                    trackId = currentTrack.id,
                    translatedTitle = newTitle.ifBlank { null },
                    originalLyrics = currentTrack.originalLyrics,
                    translatedLyrics = newLyrics.ifBlank { null }
                )
            }

            val currentStory = _uiState.value.songStory
            val newStory = currentStory?.let { s ->
                val updatedStory = s.copy(
                    descriptionTranslation = if (toTraditional) ChineseConverter.toTraditional(s.descriptionTranslation) else ChineseConverter.toSimplified(s.descriptionTranslation),
                    descriptionPlain = if (AiAnnotationCurator.isAlreadyChinese(s.descriptionPlain)) {
                        if (toTraditional) ChineseConverter.toTraditional(s.descriptionPlain) else ChineseConverter.toSimplified(s.descriptionPlain)
                    } else s.descriptionPlain
                )
                annotationRepository.updateSongStory(updatedStory)
                updatedStory
            }

            val newAnnotations = _uiState.value.lineAnnotations.mapValues { (_, annot) ->
                val newExplTrans = if (toTraditional) ChineseConverter.toTraditional(annot.explanationTranslation) else ChineseConverter.toSimplified(annot.explanationTranslation)
                val newLyricTrans = if (toTraditional) ChineseConverter.toTraditional(annot.lyricTranslation) else ChineseConverter.toSimplified(annot.lyricTranslation)
                val newExplText = if (AiAnnotationCurator.isAlreadyChinese(annot.explanationText)) {
                    if (toTraditional) ChineseConverter.toTraditional(annot.explanationText) else ChineseConverter.toSimplified(annot.explanationText)
                } else annot.explanationText
                val updatedAnnot = annot.copy(
                    explanationTranslation = newExplTrans,
                    lyricTranslation = newLyricTrans,
                    explanationText = newExplText
                )
                if (updatedAnnot.id > 0L) {
                    annotationRepository.updateAnnotation(updatedAnnot)
                }
                updatedAnnot
            }

            val currentSelected = _uiState.value.selectedAnnotation
            val newSelected = currentSelected?.let { annot ->
                newAnnotations.values.find {
                    (annot.id > 0L && it.id == annot.id) ||
                        (it.lyricFragment == annot.lyricFragment && it.explanationText == annot.explanationText)
                } ?: annot.copy(
                    explanationTranslation = if (toTraditional) ChineseConverter.toTraditional(annot.explanationTranslation) else ChineseConverter.toSimplified(annot.explanationTranslation),
                    lyricTranslation = if (toTraditional) ChineseConverter.toTraditional(annot.lyricTranslation) else ChineseConverter.toSimplified(annot.lyricTranslation)
                )
            }

            val aligned = LyricAligner.align(currentTrack.originalLyrics, newLyrics)
            currentTrackRawAnnotations = newAnnotations.values.toList()
            _uiState.update { state ->
                state.copy(
                    alignedLyrics = aligned,
                    songStory = newStory,
                    lineAnnotations = newAnnotations,
                    selectedAnnotation = newSelected,
                    isTraditionalMode = toTraditional,
                    userMessage = if (toTraditional) {
                        NowPlayingMessageKeys.MSG_TRACK_CONVERTED_TRADITIONAL
                    } else {
                        NowPlayingMessageKeys.MSG_TRACK_CONVERTED_SIMPLIFIED
                    }
                )
            }
            syncFloatingLyricsToBridge()
        }
    }

    fun convertAlbumTranslation(toTraditional: Boolean) {
        _uiState.update { it.copy(isTranslateMenuOpen = false) }
        val albumWithTracks = _uiState.value.albumWithTracks ?: return
        val tracks = albumWithTracks.tracks
        if (tracks.isEmpty()) return

        viewModelScope.launch {
            var convertedCount = 0
            val album = albumWithTracks.album
            if (!album.translatedTitle.isNullOrBlank()) {
                val newAlbumTitle = if (toTraditional) {
                    ChineseConverter.toTraditional(album.translatedTitle)
                } else {
                    ChineseConverter.toSimplified(album.translatedTitle)
                }
                repository.updateAlbumTranslation(album.id, newAlbumTitle.ifBlank { null })
            }

            for (track in tracks) {
                if (!track.translatedLyrics.isNullOrBlank() || !track.translatedTitle.isNullOrBlank()) {
                    val newTitle = if (toTraditional) {
                        ChineseConverter.toTraditional(track.translatedTitle)
                    } else {
                        ChineseConverter.toSimplified(track.translatedTitle)
                    }
                    val newLyrics = if (toTraditional) {
                        ChineseConverter.toTraditional(track.translatedLyrics)
                    } else {
                        ChineseConverter.toSimplified(track.translatedLyrics)
                    }

                    repository.updateTrackTranslation(
                        trackId = track.id,
                        translatedTitle = newTitle.ifBlank { null },
                        originalLyrics = track.originalLyrics,
                        translatedLyrics = newLyrics
                    )
                    convertedCount++
                }
            }

            val trackIds = tracks.map { it.id }
            annotationRepository.convertAllAnnotationsForTracks(trackIds, toTraditional)

            val currentTrack = getCurrentTrack()
            val newAligned = if (currentTrack != null) {
                val newLyrics = if (toTraditional) {
                    ChineseConverter.toTraditional(currentTrack.translatedLyrics)
                } else {
                    ChineseConverter.toSimplified(currentTrack.translatedLyrics)
                }
                LyricAligner.align(currentTrack.originalLyrics, newLyrics)
            } else {
                _uiState.value.alignedLyrics
            }

            val updatedStory = annotationRepository.getSongStory(currentTrack?.id ?: 0L)
            val updatedAnnots = annotationRepository.getAnnotations(currentTrack?.id ?: 0L)
            currentTrackRawAnnotations = updatedAnnots
            val lineMap = LyricFragmentMatcher.matchAnnotationsToLines(newAligned, updatedAnnots)

            val msgKey = if (toTraditional) {
                NowPlayingMessageKeys.MSG_ALBUM_CONVERTED_TRADITIONAL_COUNT
            } else {
                NowPlayingMessageKeys.MSG_ALBUM_CONVERTED_SIMPLIFIED_COUNT
            }
            _uiState.update {
                it.copy(
                    alignedLyrics = newAligned,
                    songStory = updatedStory,
                    lineAnnotations = lineMap,
                    isTraditionalMode = toTraditional,
                    userMessage = NowPlayingMessageKeys.format(msgKey, convertedCount)
                )
            }
            syncFloatingLyricsToBridge()
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun getCurrentTrack(): TrackEntity? {
        val state = _uiState.value
        return state.albumWithTracks?.tracks?.getOrNull(state.currentTrackIndex)
    }

    // ==========================================
    // 实体 CD 版本库 (Discogs) 交互逻辑
    // ==========================================

    fun openDiscogsPicker(isOpen: Boolean) {
        _uiState.update { it.copy(isDiscogsPickerOpen = isOpen) }
        if (isOpen && _uiState.value.discogsResults.isEmpty()) {
            searchDiscogs()
        }
    }

    fun searchDiscogs(query: String? = null) {
        val album = _uiState.value.albumWithTracks?.album
        val rawQuery = query?.trim()
        val token = aiPreferences.discogsToken.takeIf { it.isNotBlank() }

        viewModelScope.launch {
            _uiState.update { it.copy(isDiscogsLoading = true) }
            try {
                val results = if (!rawQuery.isNullOrBlank()) {
                    val cleanBarcode = rawQuery.replace("[^0-9]".toRegex(), "")
                    if (cleanBarcode.length in 8..14 && rawQuery.matches(Regex("^[0-9\\-\\s]+$"))) {
                        val barcodeRes = DiscogsService.searchByBarcode(cleanBarcode, token)
                        if (barcodeRes.isNotEmpty()) barcodeRes
                        else DiscogsService.searchReleases(rawQuery, token)
                    } else {
                        DiscogsService.searchReleases(rawQuery, token)
                    }
                } else if (album != null) {
                    if (!album.barcode.isNullOrBlank()) {
                        val barcodeRes = DiscogsService.searchByBarcode(album.barcode, token)
                        if (barcodeRes.isNotEmpty()) barcodeRes
                        else DiscogsService.searchReleasesByAlbumAndArtist(album.title, album.artist, token)
                    } else {
                        DiscogsService.searchReleasesByAlbumAndArtist(album.title, album.artist, token)
                    }
                } else {
                    emptyList()
                }

                _uiState.update {
                    it.copy(
                        isDiscogsLoading = false,
                        discogsResults = results,
                        userMessage = if (results.isEmpty() && !rawQuery.isNullOrBlank()) NowPlayingMessageKeys.MSG_DISCOGS_NO_RESULTS else it.userMessage
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDiscogsLoading = false,
                        userMessage = NowPlayingMessageKeys.format(NowPlayingMessageKeys.MSG_DISCOGS_SEARCH_ERROR, e.message.orEmpty())
                    )
                }
            }
        }
    }

    fun applyDiscogsRelease(releaseId: Long) {
        val albumWithTracks = _uiState.value.albumWithTracks ?: return
        val album = albumWithTracks.album
        val existingTracks = albumWithTracks.tracks
        val token = aiPreferences.discogsToken.takeIf { it.isNotBlank() }

        viewModelScope.launch {
            _uiState.update { it.copy(isDiscogsLoading = true) }
            val detail = try {
                DiscogsService.fetchReleaseDetail(releaseId, token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }

            if (detail == null) {
                _uiState.update {
                    it.copy(
                        isDiscogsLoading = false,
                        userMessage = NowPlayingMessageKeys.MSG_DISCOGS_DETAIL_FAILED
                    )
                }
                return@launch
            }

            val updatedQuality = when {
                detail.mediaType.contains("SACD", ignoreCase = true) -> "SACD"
                detail.mediaType.contains("XRCD", ignoreCase = true) -> "XRCD"
                detail.mediaType.contains("SHM", ignoreCase = true) -> "SHM-CD"
                detail.mediaType.contains("BSCD", ignoreCase = true) -> "BSCD2"
                detail.mediaType.contains("HDCD", ignoreCase = true) -> "HDCD"
                else -> album.audioQuality ?: "STANDARD"
            }

            val newNotes = buildString {
                val existing = album.notes?.trim()
                if (!existing.isNullOrBlank()) {
                    append(existing)
                    append("\n\n")
                }
                append("【实体 CD 压盘版本】\n")
                append("• 介质规格: ${detail.mediaType}\n")
                if (!detail.country.isNullOrBlank()) append("• 发行国家/地区: ${detail.country}\n")
                if (!detail.year.isNullOrBlank()) append("• 发行年份: ${detail.year}\n")
                if (!detail.label.isNullOrBlank()) append("• 唱片厂牌/编号: ${detail.label}\n")
                if (!detail.barcode.isNullOrBlank()) append("• 条形码: ${detail.barcode}\n")
                if (detail.credits.isNotEmpty()) {
                    append("\n【演职制作名单】\n")
                    detail.credits.take(20).forEach { c ->
                        append("• ${c.role}: ${c.name}\n")
                    }
                }
                if (!detail.notes.isNullOrBlank()) {
                    append("\n【版本档案备注】\n")
                    append(detail.notes)
                }
            }.trim()

            val updatedAlbum = album.copy(
                mediaType = detail.mediaType,
                label = detail.label ?: album.label,
                barcode = detail.barcode ?: album.barcode,
                releaseYear = detail.year ?: album.releaseYear,
                coverUrl = detail.coverUrl ?: album.coverUrl,
                audioQuality = updatedQuality,
                notes = newNotes
            )

            val updatedTracks = if (detail.tracklist.isNotEmpty()) {
                detail.tracklist.mapIndexed { idx, dTrack ->
                    val match = existingTracks.find { it.trackNumber == dTrack.trackNumber }
                        ?: existingTracks.find { it.title.equals(dTrack.title, ignoreCase = true) }
                        ?: existingTracks.getOrNull(idx)

                    TrackEntity(
                        id = match?.id ?: 0L,
                        albumId = album.id,
                        trackNumber = dTrack.trackNumber,
                        title = if (match != null && match.title.isNotBlank()) match.title else dTrack.title,
                        translatedTitle = match?.translatedTitle,
                        originalLyrics = match?.originalLyrics,
                        translatedLyrics = match?.translatedLyrics,
                        durationMs = dTrack.durationMs ?: match?.durationMs
                    )
                }
            } else {
                existingTracks
            }

            repository.saveAlbum(updatedAlbum, updatedTracks)

            if (detail.bookletImageUrls.isNotEmpty()) {
                val existingPageCount = bookletDao.getPageCount(album.id)
                if (existingPageCount == 0) {
                    val bookletEntities = detail.bookletImageUrls.take(12).mapIndexed { pIdx, imgUrl ->
                        BookletPageEntity(
                            albumId = album.id,
                            pageNumber = pIdx + 1,
                            imagePath = imgUrl,
                            pageType = if (pIdx == 0) "COVER_FRONT" else "CONTENT"
                        )
                    }
                    bookletDao.insertPages(bookletEntities)
                }
            }

            _uiState.update {
                it.copy(
                    isDiscogsLoading = false,
                    isDiscogsPickerOpen = false,
                    selectedDiscogsDetail = null,
                    isDiscogsDetailLoading = false,
                    userMessage = NowPlayingMessageKeys.format(
                        NowPlayingMessageKeys.MSG_DISCOGS_RELEASE_APPLIED,
                        detail.mediaType,
                        detail.country.orEmpty()
                    )
                )
            }
        }
    }

    fun viewDiscogsReleaseDetail(releaseId: Long) {
        val token = aiPreferences.discogsToken.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _uiState.update { it.copy(isDiscogsDetailLoading = true) }
            val detail = try {
                DiscogsService.fetchReleaseDetail(releaseId, token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _uiState.update {
                it.copy(
                    isDiscogsDetailLoading = false,
                    selectedDiscogsDetail = detail,
                    userMessage = if (detail == null) NowPlayingMessageKeys.MSG_DISCOGS_DETAIL_FAILED else it.userMessage
                )
            }
        }
    }

    fun closeDiscogsReleaseDetail() {
        _uiState.update { it.copy(selectedDiscogsDetail = null, isDiscogsDetailLoading = false) }
    }

    companion object {
        private val CJK_REGEX = Regex("""[\u4e00-\u9fff]""")
        private val KANA_LETTER_REGEX = Regex("""[\u3041-\u3096\u30a1-\u30fa]""")
        private val HANGUL_REGEX = Regex("""[\uac00-\ud7af]""")
        private val INSTRUMENTAL_MARKER_REGEX = Regex(
            """^\s*(?:纯音乐|純音樂|instrumental|no\s+lyrics|此歌曲为没有填词的纯音乐|此歌曲為沒有填詞的純音樂)(?:[，,。.!！\s].*)?$""",
            RegexOption.IGNORE_CASE
        )

        fun classifyMissingTranslationNotice(
            lyrics: List<BilingualLyricLine>,
            isLoadingLyrics: Boolean,
            targetLanguageCode: String
        ): MissingTranslationNotice {
            if (isLoadingLyrics || lyrics.isEmpty()) return MissingTranslationNotice.NONE
            val singLines = lyrics.filter {
                !it.isStanzaBreak &&
                    it.original.isNotBlank() &&
                    it.original.any { ch -> ch.isLetter() } &&
                    !INSTRUMENTAL_MARKER_REGEX.matches(it.original.trim()) &&
                    !AiAnnotationCurator.isProductionCreditLine(it.original) &&
                    !TranslationService.isPureVocalizationLine(it.original)
            }
            if (singLines.size < 2) return MissingTranslationNotice.NONE
            if (singLines.any { it.translation.isNotBlank() && !LyricAligner.isInvalidTranslationLine(it.translation) }) {
                return MissingTranslationNotice.NONE
            }

            val targetIso = TranslationTargetLanguage.fromCode(targetLanguageCode).fallbackIso
            val combined = singLines.joinToString("\n") { it.original }
            if (targetIso.startsWith("zh", ignoreCase = true)) {
                if (AiAnnotationCurator.isAlreadyChinese(combined)) {
                    return MissingTranslationNotice.NONE
                }
                return MissingTranslationNotice.MISSING_TRANSLATION
            }

            if (targetIso.equals("ja", ignoreCase = true) &&
                KANA_LETTER_REGEX.containsMatchIn(combined) &&
                !HANGUL_REGEX.containsMatchIn(combined)
            ) {
                return MissingTranslationNotice.NONE
            }

            if (targetIso.equals("ko", ignoreCase = true) && HANGUL_REGEX.containsMatchIn(combined)) {
                return MissingTranslationNotice.NONE
            }

            if (targetIso.startsWith("en", ignoreCase = true)) {
                val hasNonAsciiLetters = singLines.any { line ->
                    line.original.any { ch -> ch.code > 0x7F && ch.isLetter() }
                }
                if (!hasNonAsciiLetters) {
                    return MissingTranslationNotice.TARGET_ENGLISH_ON_ENGLISH
                }
            }
            return MissingTranslationNotice.MISSING_TRANSLATION
        }
    }
}
