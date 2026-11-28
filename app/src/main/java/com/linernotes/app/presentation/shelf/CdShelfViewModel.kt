package com.linernotes.app.presentation.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linernotes.app.core.i18n.NowPlayingMessageKeys
import com.linernotes.app.core.i18n.TranslationTargetLanguage
import com.linernotes.app.core.lyric.AiAnnotationCurator
import com.linernotes.app.core.lyric.LyricAligner
import com.linernotes.app.core.lyric.LyricSanitizer
import com.linernotes.app.core.preference.AiPreferences
import com.linernotes.app.core.preference.FloatingLyricsPreferences
import com.linernotes.app.core.translation.BatchTranslationManager
import com.linernotes.app.core.util.ChineseConverter
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.data.local.relation.AlbumWithTracks
import com.linernotes.app.data.remote.TranslationService
import com.linernotes.app.data.remote.UnifiedLyricsService
import com.linernotes.app.data.repository.AnnotationRepository
import com.linernotes.app.domain.model.LyricCandidateItem
import com.linernotes.app.domain.repository.AlbumRepository
import com.linernotes.app.presentation.booklet.LyricBookletViewModel
import com.linernotes.app.presentation.shelf.model.ShelfUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CdShelfViewModel @Inject constructor(
    private val repository: AlbumRepository,
    val aiPreferences: AiPreferences,
    private val floatingPreferences: FloatingLyricsPreferences,
    private val annotationRepository: AnnotationRepository,
    private val batchTranslationManager: BatchTranslationManager,
    private val translationService: TranslationService
) : ViewModel() {

    private data class ShelfManagerState(
        val selectedAlbumForActions: AlbumEntity? = null,
        val lyricsManagerAlbum: AlbumWithTracks? = null,
        val editingAlbum: AlbumEntity? = null,
        val manualSearchTrack: TrackEntity? = null,
        val manualCandidates: List<LyricCandidateItem> = emptyList(),
        val isSearchingCandidates: Boolean = false,
        val isApplyingCandidate: Boolean = false,
        val candidateSearchError: String? = null,
        val isRefreshingAlbumLyrics: Boolean = false,
        val userMessage: String? = null
    )

    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _isAddSheetOpen = MutableStateFlow(false)
    private val _isSettingsOpen = MutableStateFlow(false)
    private val _managerState = MutableStateFlow(ShelfManagerState())

    private var lyricsManagerJob: Job? = null
    private var candidateSearchJob: Job? = null
    private var albumLyricsRefreshJob: Job? = null

    val globalOffsetMsFlow: StateFlow<Long> = floatingPreferences.globalOffsetMsFlow

    private val baseStateFlow = combine(
        _searchQuery.flatMapLatest { query ->
            if (query.isBlank()) repository.getCollectionStream()
            else repository.searchCollectionStream(query)
        },
        _searchQuery,
        _isSearchActive,
        _isAddSheetOpen,
        _isSettingsOpen
    ) { albums, query, isSearchActive, isAddSheetOpen, isSettingsOpen ->
        ShelfUiState(
            albums = albums,
            searchQuery = query,
            isSearchActive = isSearchActive,
            isAddSheetOpen = isAddSheetOpen,
            isSettingsOpen = isSettingsOpen,
            isLoading = false
        )
    }

    val uiState: StateFlow<ShelfUiState> = combine(
        baseStateFlow,
        _managerState
    ) { base, mgr ->
        base.copy(
            selectedAlbumForActions = mgr.selectedAlbumForActions,
            lyricsManagerAlbum = mgr.lyricsManagerAlbum,
            editingAlbum = mgr.editingAlbum,
            manualSearchTrack = mgr.manualSearchTrack,
            manualCandidates = mgr.manualCandidates,
            isSearchingCandidates = mgr.isSearchingCandidates,
            isApplyingCandidate = mgr.isApplyingCandidate,
            candidateSearchError = mgr.candidateSearchError,
            isRefreshingAlbumLyrics = mgr.isRefreshingAlbumLyrics,
            userMessage = mgr.userMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShelfUiState())

    init {
        viewModelScope.launch {
            batchTranslationManager.state.collect { bState ->
                if (!bState.isTranslating && !bState.userMessage.isNullOrBlank()) {
                    _managerState.update { it.copy(userMessage = bState.userMessage) }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun setAddSheetOpen(open: Boolean) {
        _isAddSheetOpen.value = open
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
    }

    fun setThemeMode(code: String) {
        aiPreferences.themeMode = code
    }

    fun setAmoledMode(enabled: Boolean) {
        aiPreferences.isAmoledMode = enabled
    }

    fun setAppLanguage(code: String) {
        aiPreferences.appLanguage = code
    }

    fun setTargetLanguage(code: String) {
        aiPreferences.targetLanguage = code
    }

    fun setLyricsSource(code: String) {
        aiPreferences.lyricsSource = code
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
    }

    fun toggleTraditionalChinese() {
        aiPreferences.isTraditionalChinese = !aiPreferences.isTraditionalChinese
    }

    fun adjustGlobalOffset(deltaMs: Long) {
        floatingPreferences.globalOffsetMs += deltaMs
    }

    fun resetGlobalOffset() {
        floatingPreferences.globalOffsetMs = 0L
    }

    fun saveNewAlbum(album: AlbumEntity, tracks: List<TrackEntity>) {
        viewModelScope.launch {
            val savedTracks = repository.saveAlbum(album, tracks)
            _isAddSheetOpen.value = false
            if (savedTracks.isNotEmpty()) {
                // 1. 常驻后台调度：全辑 Genius 歌词典故与背景故事极速预拉取（携带真实数据库 trackId）
                annotationRepository.enqueueAlbumPrefetch(album.id, album.artist, savedTracks)
                // 2. 常驻后台静默自动调度：补齐缺少翻译的单曲（保留已有优质翻译）
                batchTranslationManager.autoFillMissingTranslations(album.id, album.title, savedTracks)
            }
        }
    }

    fun removeAlbum(albumId: String) {
        viewModelScope.launch {
            if (_managerState.value.selectedAlbumForActions?.id == albumId) {
                _managerState.update { it.copy(selectedAlbumForActions = null) }
            }
            if (_managerState.value.lyricsManagerAlbum?.album?.id == albumId) {
                dismissLyricsManager()
            }
            if (_managerState.value.editingAlbum?.id == albumId) {
                dismissEditAlbum()
            }
            repository.removeAlbumFromShelf(albumId)
        }
    }

    fun openAlbumActions(album: AlbumEntity) {
        _managerState.update { it.copy(selectedAlbumForActions = album) }
    }

    fun dismissAlbumActions() {
        _managerState.update { it.copy(selectedAlbumForActions = null) }
    }

    fun openLyricsManager(albumId: String) {
        lyricsManagerJob?.cancel()
        _managerState.update { it.copy(selectedAlbumForActions = null) }
        lyricsManagerJob = viewModelScope.launch {
            repository.getAlbumBookletStream(albumId).collect { albumWithTracks ->
                val sorted = albumWithTracks?.copy(
                    tracks = albumWithTracks.tracks.sortedBy { it.trackNumber }
                )
                _managerState.update { it.copy(lyricsManagerAlbum = sorted) }
            }
        }
    }

    fun dismissLyricsManager() {
        lyricsManagerJob?.cancel()
        lyricsManagerJob = null
        _managerState.update { it.copy(lyricsManagerAlbum = null) }
    }

    fun openEditAlbum(album: AlbumEntity) {
        _managerState.update {
            it.copy(
                selectedAlbumForActions = null,
                editingAlbum = album
            )
        }
    }

    fun dismissEditAlbum() {
        _managerState.update { it.copy(editingAlbum = null) }
    }

    fun saveEditedAlbum(
        album: AlbumEntity,
        title: String,
        translatedTitle: String?,
        artist: String,
        releaseYear: Int?,
        mediaType: String,
        coverUrl: String?,
        barcode: String?,
        notes: String?
    ) {
        val updated = album.copy(
            title = title.trim().ifBlank { album.title },
            translatedTitle = translatedTitle?.trim()?.ifBlank { null },
            artist = artist.trim().ifBlank { album.artist },
            releaseYear = releaseYear?.toString().orEmpty(),
            mediaType = mediaType.trim().ifBlank { "CD" },
            coverUrl = coverUrl?.trim().orEmpty(),
            barcode = barcode?.trim()?.ifBlank { null },
            notes = notes?.trim()?.ifBlank { null }
        )
        viewModelScope.launch {
            repository.updateAlbum(updated)
            _managerState.update {
                it.copy(
                    editingAlbum = null,
                    selectedAlbumForActions = if (it.selectedAlbumForActions?.id == updated.id) updated else it.selectedAlbumForActions
                )
            }
        }
    }

    fun reFetchAlbumLyrics(albumId: String, sourcePref: String) {
        val normalizedPref = normalizeAlbumSourcePref(sourcePref)
        albumLyricsRefreshJob?.cancel()
        albumLyricsRefreshJob = viewModelScope.launch {
            _managerState.update {
                it.copy(
                    isRefreshingAlbumLyrics = true,
                    userMessage = NowPlayingMessageKeys.MSG_ALBUM_LYRICS_REFETCHING
                )
            }
            try {
                val albumWithTracks = repository.getAlbumBookletStream(albumId).first()
                    ?: return@launch
                val artist = albumWithTracks.album.artist
                val tracks = albumWithTracks.tracks.sortedBy { it.trackNumber }
                val semaphore = Semaphore(3)

                coroutineScope {
                    tracks.map { track ->
                        async {
                            semaphore.withPermit {
                                val result = UnifiedLyricsService.fetchLyrics(
                                    trackTitle = track.title,
                                    artistName = artist,
                                    sourcePref = normalizedPref,
                                    targetDurationMs = track.durationMs ?: 0L,
                                    enableDeCensor = aiPreferences.isDeCensorEnabled
                                )
                                if (result != null && result.originalLyrics.isNotBlank()) {
                                    persistFetchedLyricsForTrack(
                                        track = track,
                                        originalLyrics = result.originalLyrics,
                                        rawTranslatedLyrics = result.translatedLyrics,
                                        isBilingual = result.isBilingual
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
                _managerState.update {
                    it.copy(userMessage = NowPlayingMessageKeys.MSG_ALBUM_LYRICS_UPDATED)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _managerState.update {
                    it.copy(userMessage = e.message ?: NowPlayingMessageKeys.MSG_CANDIDATE_FAILED)
                }
            } finally {
                _managerState.update { it.copy(isRefreshingAlbumLyrics = false) }
            }
        }
    }

    fun retranslateAlbum(album: AlbumEntity) {
        _managerState.update { it.copy(selectedAlbumForActions = null) }
        batchTranslationManager.startBatchTranslation(album.id, album.title)
    }

    fun toggleAlbumTraditional(albumId: String, toTraditional: Boolean) {
        aiPreferences.isTraditionalChinese = toTraditional
        viewModelScope.launch {
            val albumWithTracks = repository.getAlbumBookletStream(albumId).first() ?: return@launch
            val album = albumWithTracks.album
            if (!album.translatedTitle.isNullOrBlank()) {
                val convertedAlbumTitle = if (toTraditional) {
                    ChineseConverter.toTraditional(album.translatedTitle)
                } else {
                    ChineseConverter.toSimplified(album.translatedTitle)
                }
                repository.updateAlbumTranslation(album.id, convertedAlbumTitle.ifBlank { null })
            }

            val tracks = albumWithTracks.tracks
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
                        translatedLyrics = newLyrics.ifBlank { null }
                    )
                }
            }

            annotationRepository.convertAllAnnotationsForTracks(tracks.map { it.id }, toTraditional)
            _managerState.update {
                it.copy(
                    userMessage = if (toTraditional) {
                        NowPlayingMessageKeys.MSG_ALBUM_CONVERTED_TRADITIONAL
                    } else {
                        NowPlayingMessageKeys.MSG_ALBUM_CONVERTED_SIMPLIFIED
                    }
                )
            }
        }
    }

    fun openManualLyricSearch(track: TrackEntity) {
        val artist = resolveArtistForTrack(track)
        val defaultQuery = "${track.title} $artist".trim()
        _managerState.update {
            it.copy(
                manualSearchTrack = track,
                manualCandidates = emptyList(),
                isSearchingCandidates = false,
                isApplyingCandidate = false,
                candidateSearchError = null
            )
        }
        if (defaultQuery.isNotBlank()) {
            searchManualLyricCandidates(defaultQuery, track.durationMs ?: 0L)
        }
    }

    fun dismissManualLyricSearch() {
        candidateSearchJob?.cancel()
        candidateSearchJob = null
        _managerState.update {
            it.copy(
                manualSearchTrack = null,
                manualCandidates = emptyList(),
                isSearchingCandidates = false,
                isApplyingCandidate = false,
                candidateSearchError = null
            )
        }
    }

    fun searchManualLyricCandidates(query: String, targetDurationMs: Long) {
        candidateSearchJob?.cancel()
        _managerState.update {
            it.copy(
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
                _managerState.update {
                    it.copy(
                        manualCandidates = results,
                        isSearchingCandidates = false,
                        candidateSearchError = if (results.isEmpty()) NowPlayingMessageKeys.CANDIDATE_NOT_FOUND else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _managerState.update {
                    it.copy(
                        isSearchingCandidates = false,
                        candidateSearchError = NowPlayingMessageKeys.CANDIDATE_SEARCH_FAILED
                    )
                }
            }
        }
    }

    fun applyManualLyricCandidate(candidate: LyricCandidateItem) {
        val track = _managerState.value.manualSearchTrack ?: return
        if (_managerState.value.isApplyingCandidate) return
        val artist = resolveArtistForTrack(track)

        _managerState.update { it.copy(isApplyingCandidate = true) }
        viewModelScope.launch {
            var success = false
            try {
                val result = UnifiedLyricsService.fetchLyricForCandidate(
                    candidate = candidate,
                    enableDeCensor = aiPreferences.isDeCensorEnabled
                )
                if (result != null && result.originalLyrics.isNotBlank()) {
                    aiPreferences.saveManualLyricBinding(
                        title = track.title,
                        artist = artist,
                        source = candidate.source.name,
                        sourceId = candidate.sourceId,
                        extraKey = candidate.extraKey
                    )
                    persistFetchedLyricsForTrack(
                        track = track,
                        originalLyrics = result.originalLyrics,
                        rawTranslatedLyrics = result.translatedLyrics,
                        isBilingual = result.isBilingual
                    )
                    success = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                success = false
            } finally {
                _managerState.update {
                    it.copy(
                        isApplyingCandidate = false,
                        manualSearchTrack = null,
                        manualCandidates = emptyList(),
                        candidateSearchError = null,
                        userMessage = if (success) {
                            NowPlayingMessageKeys.MSG_CANDIDATE_APPLIED
                        } else {
                            NowPlayingMessageKeys.MSG_CANDIDATE_FAILED
                        }
                    )
                }
            }
        }
    }

    fun resetTrackToAutoMatch(track: TrackEntity) {
        val artist = resolveArtistForTrack(track)
        aiPreferences.clearManualLyricBinding(track.title, artist)
        _managerState.update { it.copy(isApplyingCandidate = true) }
        viewModelScope.launch {
            try {
                val result = UnifiedLyricsService.fetchLyrics(
                    trackTitle = track.title,
                    artistName = artist,
                    sourcePref = aiPreferences.lyricsSource,
                    targetDurationMs = track.durationMs ?: 0L,
                    enableDeCensor = aiPreferences.isDeCensorEnabled
                )
                if (result != null && result.originalLyrics.isNotBlank()) {
                    persistFetchedLyricsForTrack(
                        track = track,
                        originalLyrics = result.originalLyrics,
                        rawTranslatedLyrics = result.translatedLyrics,
                        isBilingual = result.isBilingual
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                _managerState.update {
                    it.copy(
                        isApplyingCandidate = false,
                        manualSearchTrack = null,
                        manualCandidates = emptyList(),
                        candidateSearchError = null,
                        userMessage = NowPlayingMessageKeys.MSG_AUTO_MATCH_RESTORED
                    )
                }
            }
        }
    }

    fun clearUserMessage() {
        _managerState.update { it.copy(userMessage = null) }
    }

    private fun resolveArtistForTrack(track: TrackEntity): String {
        val managerAlbum = _managerState.value.lyricsManagerAlbum?.album
        if (managerAlbum != null && managerAlbum.id == track.albumId) {
            return managerAlbum.artist
        }
        return uiState.value.albums.firstOrNull { it.id == track.albumId }?.artist.orEmpty()
    }

    private fun normalizeAlbumSourcePref(sourcePref: String): String = when (sourcePref.trim().lowercase()) {
        "auto", "auto_first" -> AiPreferences.LyricsSourcePreference.AUTO_FIRST.code
        "lrclib", "lrclib_only" -> AiPreferences.LyricsSourcePreference.LRCLIB_ONLY.code
        "netease", "netease_only" -> AiPreferences.LyricsSourcePreference.NETEASE_ONLY.code
        "qq", "qq_only" -> AiPreferences.LyricsSourcePreference.QQ_ONLY.code
        "kugou", "kugou_only" -> AiPreferences.LyricsSourcePreference.KUGOU_ONLY.code
        "musixmatch", "musixmatch_only" -> AiPreferences.LyricsSourcePreference.MUSIXMATCH_ONLY.code
        else -> AiPreferences.LyricsSourcePreference.fromCode(sourcePref).code
    }

    private suspend fun persistFetchedLyricsForTrack(
        track: TrackEntity,
        originalLyrics: String,
        rawTranslatedLyrics: String?,
        isBilingual: Boolean
    ) {
        val alignedCheck = LyricAligner.align(originalLyrics, rawTranslatedLyrics)
        val needsTranslation = LyricBookletViewModel.classifyMissingTranslationNotice(
            lyrics = alignedCheck,
            isLoadingLyrics = false,
            targetLanguageCode = aiPreferences.targetLanguage
        ) == com.linernotes.app.core.playback.MissingTranslationNotice.MISSING_TRANSLATION

        var candidateTitle = track.translatedTitle
        var candidateLyrics = rawTranslatedLyrics

        if (needsTranslation && (!isBilingual || candidateLyrics.isNullOrBlank())) {
            val transResult = try {
                translationService.translateTrack(
                    trackTitle = track.title,
                    originalLyrics = originalLyrics,
                    targetLanguageCode = aiPreferences.targetLanguage,
                    highPriority = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (transResult != null && transResult.translatedLyrics.isNotBlank()) {
                candidateTitle = transResult.translatedTitle ?: candidateTitle
                candidateLyrics = transResult.translatedLyrics
            }
        }

        val targetCode = aiPreferences.targetLanguage
        val resolvedTarget = TranslationTargetLanguage.fromCode(targetCode)
        val isChineseTarget = resolvedTarget.fallbackIso.startsWith("zh", ignoreCase = true)
        val isTraditionalTarget = isChineseTarget && (
            targetCode.equals("zh-TW", ignoreCase = true) ||
                resolvedTarget == TranslationTargetLanguage.ZH_TW ||
                aiPreferences.isTraditionalChinese
            )
        val deCensorEnabled = aiPreferences.isDeCensorEnabled

        val rawLyrics = candidateLyrics?.trim().orEmpty()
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

        val validTitle = candidateTitle?.takeIf {
            it.isNotBlank() && !translationService.isInvalidTranslation(it)
        }
        val finalTitle = validTitle?.let { t ->
            val decensoredTitle = if (deCensorEnabled && LyricSanitizer.hasCensorship(t)) {
                LyricSanitizer.decensorTitle(t, track.title)
            } else {
                t
            }
            if (isTraditionalTarget) ChineseConverter.toTraditional(decensoredTitle) else decensoredTitle
        } ?: track.translatedTitle

        repository.updateTrackTranslation(
            trackId = track.id,
            translatedTitle = finalTitle,
            originalLyrics = originalLyrics,
            translatedLyrics = finalLyrics
        )
    }

    override fun onCleared() {
        super.onCleared()
        lyricsManagerJob?.cancel()
        candidateSearchJob?.cancel()
        albumLyricsRefreshJob?.cancel()
    }

    companion object {
        private val CJK_REGEX = Regex("""[\u4e00-\u9fff]""")
    }
}
