package com.linernotes.app.audit

import com.linernotes.app.core.i18n.AppLanguage
import com.linernotes.app.core.i18n.TranslationTargetLanguage
import com.linernotes.app.core.preference.AiPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesAndI18nAuditTest {

    @Test
    fun enumMappings_resolveKnownCodesAndFallbackSafely() {
        assertEquals(AiPreferences.ThemeMode.SYSTEM, AiPreferences.ThemeMode.fromCode("system"))
        assertEquals(AiPreferences.ThemeMode.DARK, AiPreferences.ThemeMode.fromCode("DARK"))
        assertEquals(AiPreferences.ThemeMode.LIGHT, AiPreferences.ThemeMode.fromCode("light"))
        assertEquals(AiPreferences.ThemeMode.SYSTEM, AiPreferences.ThemeMode.fromCode("unknown"))

        assertEquals(
            AiPreferences.LyricsSourcePreference.AUTO_FIRST,
            AiPreferences.LyricsSourcePreference.fromCode("auto_first")
        )
        assertEquals(
            AiPreferences.LyricsSourcePreference.MUSIXMATCH_ONLY,
            AiPreferences.LyricsSourcePreference.fromCode("musixmatch_only")
        )
        assertEquals(
            AiPreferences.LyricsSourcePreference.AUTO_FIRST,
            AiPreferences.LyricsSourcePreference.fromCode("invalid_source")
        )

        assertEquals(AppLanguage.ZH_TW, AppLanguage.fromCode("zh-tw"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("invalid"))

        assertEquals(TranslationTargetLanguage.ZH_TW, TranslationTargetLanguage.fromCode("zh-TW"))
        assertEquals(TranslationTargetLanguage.ZH_CN, TranslationTargetLanguage.fromCode("invalid"))
    }

    @Test
    fun alignmentAndTextSizeConstants_remainDistinct() {
        assertEquals(0, AiPreferences.LYRIC_ALIGN_LEFT)
        assertEquals(1, AiPreferences.LYRIC_ALIGN_CENTER)

        val sizes = setOf(
            AiPreferences.LYRIC_TEXT_SIZE_COMPACT,
            AiPreferences.LYRIC_TEXT_SIZE_STANDARD,
            AiPreferences.LYRIC_TEXT_SIZE_LARGE,
            AiPreferences.LYRIC_TEXT_SIZE_EXTRA_LARGE
        )
        assertEquals(4, sizes.size)
        assertTrue(sizes.containsAll(listOf(0, 1, 2, 3)))
    }
}
