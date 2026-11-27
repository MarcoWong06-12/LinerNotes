package com.linernotes.app.core.floating

import com.linernotes.app.core.playback.LyricsContentState
import com.linernotes.app.core.playback.MediaSourceApp
import com.linernotes.app.core.playback.MissingTranslationNotice
import com.linernotes.app.core.playback.PlaybackClockState
import com.linernotes.app.core.playback.TrackMetadataState
import com.linernotes.app.domain.model.BilingualLyricLine
import com.linernotes.app.presentation.booklet.LyricBookletViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CdFloatingBridgeTest {

    @Test
    fun bridge_updatesMetadataClockLyricsLineAndOffsetFlows() {
        val bridge = CdFloatingBridge()

        val metadata = TrackMetadataState(
            trackEpoch = 3L,
            title = "Track 01",
            artist = "Artist",
            album = "CD Album",
            durationMs = 240_000L,
            coverUrl = "https://example.com/cover.jpg",
            packageName = "com.linernotes.app",
            trackId = "101",
            sourceApp = MediaSourceApp.CD_PLAYER
        )
        val clock = PlaybackClockState(
            trackEpoch = 3L,
            currentPositionMs = 12_500L,
            isPlaying = true,
            playbackSpeed = 1.0f,
            lastUpdateTimeMs = 1_000L,
            durationMs = 240_000L
        )
        val lyrics = LyricsContentState(
            trackEpoch = 3L,
            lyrics = listOf(
                BilingualLyricLine(
                    lineNumber = 1,
                    original = "Hello world",
                    translation = "你好世界",
                    startTimeMs = 10_000L,
                    endTimeMs = 15_000L
                )
            ),
            isLoadingLyrics = false,
            missingTranslationNotice = MissingTranslationNotice.NONE
        )

        bridge.updateMetadata(metadata)
        bridge.updateClock(clock)
        bridge.updateLyrics(lyrics)
        bridge.updateActiveLineIndex(0)
        bridge.updateLyricOffsetMs(-250L)

        assertEquals(metadata, bridge.trackMetadataFlow.value)
        assertEquals(clock, bridge.playbackClockFlow.value)
        assertEquals(lyrics, bridge.lyricsContentFlow.value)
        assertEquals(0, bridge.currentLineIndexFlow.value)
        assertEquals(-250L, bridge.lyricOffsetMsFlow.value)
    }

    @Test
    fun bridge_transportCallbacksDispatchSafely() {
        val bridge = CdFloatingBridge()

        // Safe no-op before registration
        bridge.skipToPrevious()
        bridge.togglePlayPause()
        bridge.skipToNext()

        var prevCount = 0
        var playPauseCount = 0
        var nextCount = 0

        bridge.registerTransportCallbacks(
            onPrevious = { prevCount++ },
            onPlayPause = { playPauseCount++ },
            onNext = { nextCount++ }
        )

        bridge.skipToPrevious()
        bridge.togglePlayPause()
        bridge.togglePlayPause()
        bridge.skipToNext()

        assertEquals(1, prevCount)
        assertEquals(2, playPauseCount)
        assertEquals(1, nextCount)
    }

    @Test
    fun bridge_clearTransportCallbacks_releasesPreviousCallbacks() {
        val bridge = CdFloatingBridge()
        var invocations = 0

        bridge.registerTransportCallbacks(
            onPrevious = { invocations++ },
            onPlayPause = { invocations++ },
            onNext = { invocations++ }
        )
        assertTrue(bridge.hasTransportCallbacks())

        bridge.clearTransportCallbacks()
        assertFalse(bridge.hasTransportCallbacks())

        bridge.skipToPrevious()
        bridge.togglePlayPause()
        bridge.skipToNext()
        assertEquals(0, invocations)
    }

    @Test
    fun classifyMissingTranslationNotice_detectsMissingAndEnglishMismatch() {
        val englishLines = listOf(
            BilingualLyricLine(lineNumber = 1, original = "First verse line here", translation = ""),
            BilingualLyricLine(lineNumber = 2, original = "Second verse line here", translation = "")
        )
        assertEquals(
            MissingTranslationNotice.MISSING_TRANSLATION,
            LyricBookletViewModel.classifyMissingTranslationNotice(englishLines, isLoadingLyrics = false, targetLanguageCode = "zh-CN")
        )
        assertEquals(
            MissingTranslationNotice.TARGET_ENGLISH_ON_ENGLISH,
            LyricBookletViewModel.classifyMissingTranslationNotice(englishLines, isLoadingLyrics = false, targetLanguageCode = "en")
        )

        val chineseLines = listOf(
            BilingualLyricLine(lineNumber = 1, original = "故事的小黄花", translation = ""),
            BilingualLyricLine(lineNumber = 2, original = "从出生那年就飘着", translation = "")
        )
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(chineseLines, isLoadingLyrics = false, targetLanguageCode = "zh-CN")
        )

        val bilingualLines = listOf(
            BilingualLyricLine(lineNumber = 1, original = "First verse line here", translation = "第一句歌词"),
            BilingualLyricLine(lineNumber = 2, original = "Second verse line here", translation = "第二句歌词")
        )
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(bilingualLines, isLoadingLyrics = false, targetLanguageCode = "zh-CN")
        )
    }
}
