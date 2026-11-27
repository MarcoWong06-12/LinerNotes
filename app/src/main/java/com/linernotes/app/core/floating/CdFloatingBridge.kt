package com.linernotes.app.core.floating

import com.linernotes.app.core.playback.LyricsContentState
import com.linernotes.app.core.playback.PlaybackClockState
import com.linernotes.app.core.playback.TrackMetadataState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridge connecting LinerNotes's CD companion / Bluetooth playback state and booklet lyrics
 * to the WindowManager FloatingLyricsService overlay.
 */
@Singleton
class CdFloatingBridge @Inject constructor() {

    private val _trackMetadataFlow = MutableStateFlow(TrackMetadataState())
    val trackMetadataFlow: StateFlow<TrackMetadataState> = _trackMetadataFlow.asStateFlow()

    private val _playbackClockFlow = MutableStateFlow(PlaybackClockState())
    val playbackClockFlow: StateFlow<PlaybackClockState> = _playbackClockFlow.asStateFlow()

    private val _lyricsContentFlow = MutableStateFlow(LyricsContentState())
    val lyricsContentFlow: StateFlow<LyricsContentState> = _lyricsContentFlow.asStateFlow()

    private val _currentLineIndexFlow = MutableStateFlow(-1)
    val currentLineIndexFlow: StateFlow<Int> = _currentLineIndexFlow.asStateFlow()

    private val _lyricOffsetMsFlow = MutableStateFlow(0L)
    val lyricOffsetMsFlow: StateFlow<Long> = _lyricOffsetMsFlow.asStateFlow()

    @Volatile
    private var onPreviousAction: (() -> Unit)? = null

    @Volatile
    private var onPlayPauseAction: (() -> Unit)? = null

    @Volatile
    private var onNextAction: (() -> Unit)? = null

    fun updateMetadata(metadata: TrackMetadataState) {
        _trackMetadataFlow.value = metadata
    }

    fun updateClock(clock: PlaybackClockState) {
        _playbackClockFlow.value = clock
    }

    fun updateLyrics(content: LyricsContentState) {
        _lyricsContentFlow.value = content
    }

    fun updateActiveLineIndex(index: Int) {
        _currentLineIndexFlow.value = index
    }

    fun updateLyricOffsetMs(offsetMs: Long) {
        _lyricOffsetMsFlow.value = offsetMs
    }

    fun registerTransportCallbacks(
        onPrevious: () -> Unit,
        onPlayPause: () -> Unit,
        onNext: () -> Unit
    ) {
        onPreviousAction = onPrevious
        onPlayPauseAction = onPlayPause
        onNextAction = onNext
    }

    fun skipToPrevious() {
        onPreviousAction?.invoke()
    }

    fun togglePlayPause() {
        onPlayPauseAction?.invoke()
    }

    fun skipToNext() {
        onNextAction?.invoke()
    }
}
