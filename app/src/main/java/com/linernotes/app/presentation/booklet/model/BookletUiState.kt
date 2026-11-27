package com.linernotes.app.presentation.booklet.model

import androidx.compose.ui.graphics.Color
import com.linernotes.app.core.bluetooth.CdConnectionState
import com.linernotes.app.core.i18n.AppLanguage
import com.linernotes.app.core.i18n.TranslationTargetLanguage
import com.linernotes.app.core.playback.MissingTranslationNotice
import com.linernotes.app.core.playback.PlaybackClockState
import com.linernotes.app.core.preference.AiPreferences
import com.linernotes.app.data.local.entity.LyricAnnotationEntity
import com.linernotes.app.data.local.entity.SongStoryEntity
import com.linernotes.app.data.local.relation.AlbumWithTracks
import com.linernotes.app.data.remote.DiscogsReleaseDetail
import com.linernotes.app.data.remote.DiscogsReleaseSummary
import com.linernotes.app.domain.model.BilingualLyricLine
import com.linernotes.app.domain.model.LyricCandidateItem
import com.linernotes.app.domain.model.LyricDisplayMode
import com.linernotes.app.presentation.common.FuriganaMode

enum class AnnotationLoadState {
    IDLE,
    LOADING,
    LOADED,
    EMPTY,
    FAILED
}

data class BookletUiState(
    val isLoading: Boolean = true,
    val isLoadingLyrics: Boolean = false,
    val trackEpoch: Long = 0L,
    val albumWithTracks: AlbumWithTracks? = null,
    val currentTrackIndex: Int = 0,
    val displayMode: LyricDisplayMode = LyricDisplayMode.BILINGUAL,
    val alignedLyrics: List<BilingualLyricLine> = emptyList(),
    val ambientCoverColor: Color = Color(0xFF1E1E24),
    val isEditingSheetOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isTranslating: Boolean = false,
    val isTranslateMenuOpen: Boolean = false,
    val userMessage: String? = null,
    val isCompanionPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val activeLineIndex: Int = -1,
    val trackDurationMs: Long = 0L,
    val playbackClockState: PlaybackClockState = PlaybackClockState(),
    val showCalibrationBar: Boolean = false,
    val showPlaybackControls: Boolean = true,
    // 日语假名注音模式
    val furiganaMode: FuriganaMode = FuriganaMode.OFF,
    // 歌词时间轴微调偏移 (songOffsetMs + globalOffsetMs；正数=歌词提前，负数=歌词延后)
    val songOffsetMs: Long = 0L,
    val globalOffsetMs: Long = 0L,
    val lyricOffsetMs: Long = 0L,
    // 视觉与偏好配置
    val isAmoledMode: Boolean = false,
    val themeMode: String = AiPreferences.ThemeMode.SYSTEM.code,
    val appLanguage: String = AppLanguage.SYSTEM.code,
    val targetLanguage: String = TranslationTargetLanguage.ZH_CN.code,
    val lyricsSource: String = AiPreferences.LyricsSourcePreference.AUTO_FIRST.code,
    val geniusToken: String = "",
    val discogsToken: String = "",
    val musixmatchToken: String = "",
    val lyricAlignment: Int = AiPreferences.LYRIC_ALIGN_LEFT,
    val lyricTextSize: Int = AiPreferences.LYRIC_TEXT_SIZE_STANDARD,
    val isDynamicAuroraEnabled: Boolean = true,
    val isWordByWordEnabled: Boolean = true,
    val isDeCensorEnabled: Boolean = true,
    // CD 光盘展示区域是否展开
    val isDiscViewExpanded: Boolean = false,
    // 实体 CD 蓝牙同步状态
    val cdConnectionState: CdConnectionState = CdConnectionState.DISCONNECTED,
    val cdDeviceName: String? = null,
    val cdTotalTracks: Int = 0,
    val cdCurrentTrackNumber: Int = 1,
    val isCdSheetOpen: Boolean = false,
    val isCdTracklistOpen: Boolean = false,
    val isCdMatchAlbumOpen: Boolean = false,
    val isBookletSheetOpen: Boolean = false,
    // Discogs 实体 CD 版本库状态
    val isDiscogsPickerOpen: Boolean = false,
    val isDiscogsLoading: Boolean = false,
    val discogsResults: List<DiscogsReleaseSummary> = emptyList(),
    val selectedDiscogsDetail: DiscogsReleaseDetail? = null,
    val isDiscogsDetailLoading: Boolean = false,
    // Genius 歌词典故与背景故事
    val lineAnnotations: Map<Int, LyricAnnotationEntity> = emptyMap(),
    val songStory: SongStoryEntity? = null,
    val selectedAnnotation: LyricAnnotationEntity? = null,
    val isAnnotationSheetOpen: Boolean = false,
    val isSongStorySheetOpen: Boolean = false,
    val isSongStoryExpanded: Boolean = false,
    val isLoadingAnnotations: Boolean = false,
    val isTranslatingAnnotation: Boolean = false,
    val isTranslatingSongStory: Boolean = false,
    val isTraditionalMode: Boolean = false,
    // 手动搜歌词与版本切换
    val isManualSearchSheetOpen: Boolean = false,
    val manualSearchQuery: String = "",
    val manualCandidates: List<LyricCandidateItem> = emptyList(),
    val isSearchingCandidates: Boolean = false,
    val isApplyingCandidate: Boolean = false,
    val hasManualBinding: Boolean = false,
    val candidateSearchError: String? = null,
    // 缺失翻译恢复提示
    val missingTranslationNotice: MissingTranslationNotice = MissingTranslationNotice.NONE,
    val isRetryingTranslation: Boolean = false,
    // 行内手风琴典故展开行索引与沉浸式阅读模式
    val expandedAnnotationLineIndex: Int? = null,
    val isImmersiveMode: Boolean = false,
    val annotationLoadState: AnnotationLoadState = AnnotationLoadState.IDLE,
    val isAlbumPrewarming: Boolean = false,
    val prewarmProgress: Pair<Int, Int>? = null
)
