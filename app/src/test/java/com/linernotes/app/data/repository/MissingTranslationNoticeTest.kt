package com.linernotes.app.data.repository

import com.linernotes.app.core.playback.MissingTranslationNotice
import com.linernotes.app.domain.model.BilingualLyricLine
import com.linernotes.app.presentation.booklet.LyricBookletViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class MissingTranslationNoticeTest {

    private fun line(idx: Int, orig: String, trans: String = "", startMs: Long? = idx * 3000L) =
        BilingualLyricLine(
            lineNumber = idx,
            original = orig,
            translation = trans,
            isStanzaBreak = orig.isBlank(),
            startTimeMs = startMs
        )

    @Test
    fun testInstrumentalAndLoadingReturnNone() {
        val instrumental = listOf(
            line(1, "纯音乐，请欣赏"),
            line(2, "Instrumental")
        )
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(instrumental, isLoadingLyrics = false, targetLanguageCode = "en")
        )
        val english = listOf(line(1, "First line here"), line(2, "Second line here"))
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(english, isLoadingLyrics = true, targetLanguageCode = "zh-CN")
        )
    }

    @Test
    fun testTargetLanguageMatchesSourceLanguageReturnsNoneOrSpecificNotice() {
        val chinese = listOf(
            line(1, "天青色等烟雨，而我在等你"),
            line(2, "炊烟袅袅升起，隔江千万里")
        )
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(chinese, isLoadingLyrics = false, targetLanguageCode = "zh-CN")
        )

        val japanese = listOf(
            line(1, "夢ならばどれほどよかったでしょう"),
            line(2, "未だにあなたのことを夢にみる")
        )
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(japanese, isLoadingLyrics = false, targetLanguageCode = "ja")
        )

        val korean = listOf(
            line(1, "오늘 밤도 너를 생각해"),
            line(2, "이 밤 그날의 반딧불을")
        )
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(korean, isLoadingLyrics = false, targetLanguageCode = "ko")
        )

        val english = listOf(
            line(1, "Say you'll remember me"),
            line(2, "Standing in a nice dress")
        )
        assertEquals(
            MissingTranslationNotice.TARGET_ENGLISH_ON_ENGLISH,
            LyricBookletViewModel.classifyMissingTranslationNotice(english, isLoadingLyrics = false, targetLanguageCode = "en")
        )
        assertEquals(
            MissingTranslationNotice.MISSING_TRANSLATION,
            LyricBookletViewModel.classifyMissingTranslationNotice(english, isLoadingLyrics = false, targetLanguageCode = "zh-CN")
        )
    }

    @Test
    fun testBilingualLyricsReturnNone() {
        val bilingual = listOf(
            line(1, "Say you'll remember me", "说你会记得我"),
            line(2, "Standing in a nice dress", "身着一袭华服")
        )
        assertEquals(
            MissingTranslationNotice.NONE,
            LyricBookletViewModel.classifyMissingTranslationNotice(bilingual, isLoadingLyrics = false, targetLanguageCode = "zh-CN")
        )
    }
}
