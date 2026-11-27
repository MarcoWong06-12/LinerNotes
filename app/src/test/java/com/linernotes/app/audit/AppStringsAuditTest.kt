package com.linernotes.app.audit

import com.linernotes.app.core.i18n.AppLanguage
import com.linernotes.app.core.i18n.AppStrings
import com.linernotes.app.core.i18n.EnStrings
import com.linernotes.app.core.i18n.JaStrings
import com.linernotes.app.core.i18n.NowPlayingMessageKeys
import com.linernotes.app.core.i18n.ZhHansStrings
import com.linernotes.app.core.i18n.ZhHantStrings
import com.linernotes.app.core.i18n.resolveAppMessage
import com.linernotes.app.core.i18n.resolveAppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppStringsAuditTest {

    private val formatSpecRegex = Regex("""%[0-9$]*[dsf]""")

    private fun extractStringFields(instance: AppStrings): Map<String, String> {
        return AppStrings::class.java.declaredFields
            .filter { it.type == String::class.java }
            .associate { field ->
                field.isAccessible = true
                field.name to (field.get(instance) as String)
            }
    }

    @Test
    fun allLocales_haveNonBlankLinerNotesBrandedStringsAndMatchingFormatSpecifiers() {
        val baseFields = extractStringFields(ZhHansStrings)
        assertTrue("Expected at least 300 AppStrings fields", baseFields.size >= 300)

        val locales = mapOf(
            "ZhHansStrings" to ZhHansStrings,
            "ZhHantStrings" to ZhHantStrings,
            "EnStrings" to EnStrings,
            "JaStrings" to JaStrings
        )

        for ((localeName, strings) in locales) {
            assertEquals("appName mismatch in $localeName", "LinerNotes", strings.appName)
            assertTrue("shelfTitle missing LinerNotes in $localeName", strings.shelfTitle.contains("LinerNotes"))

            val fields = extractStringFields(strings)
            assertEquals("Field count mismatch in $localeName", baseFields.size, fields.size)

            for ((key, baseValue) in baseFields) {
                val value = fields[key] ?: ""
                assertTrue("Blank string $key in $localeName", value.isNotBlank())
                assertFalse(
                    "Found forbidden LyricNotes branding in $localeName.$key: $value",
                    value.contains("LyricNotes", ignoreCase = true)
                )
                assertFalse(
                    "Found forbidden Spotify branding in $localeName.$key: $value",
                    value.contains("Spotify", ignoreCase = true)
                )

                val baseFormat = formatSpecRegex.findAll(baseValue).map { it.value }.toList()
                val locFormat = formatSpecRegex.findAll(value).map { it.value }.toList()
                assertEquals("Format specifier mismatch for $localeName.$key", baseFormat, locFormat)
            }
        }
    }

    @Test
    fun resolveAppStrings_respectsExplicitAndScriptAwareSystemLocales() {
        assertSame(ZhHansStrings, resolveAppStrings(AppLanguage.ZH_CN.code, Locale.US))
        assertSame(ZhHantStrings, resolveAppStrings(AppLanguage.ZH_TW.code, Locale.CHINA))
        assertSame(EnStrings, resolveAppStrings(AppLanguage.EN.code, Locale.JAPAN))
        assertSame(JaStrings, resolveAppStrings(AppLanguage.JA.code, Locale.US))

        assertSame(ZhHansStrings, resolveAppStrings(AppLanguage.SYSTEM.code, Locale.SIMPLIFIED_CHINESE))
        assertSame(ZhHantStrings, resolveAppStrings(AppLanguage.SYSTEM.code, Locale.TRADITIONAL_CHINESE))
        assertSame(ZhHantStrings, resolveAppStrings(AppLanguage.SYSTEM.code, Locale.Builder().setLanguage("zh").setScript("Hant").setRegion("CN").build()))
        assertSame(ZhHansStrings, resolveAppStrings(AppLanguage.SYSTEM.code, Locale.Builder().setLanguage("zh").setScript("Hans").setRegion("TW").build()))
        assertSame(JaStrings, resolveAppStrings(AppLanguage.SYSTEM.code, Locale.JAPAN))
        assertSame(EnStrings, resolveAppStrings(AppLanguage.SYSTEM.code, Locale.US))
        assertSame(EnStrings, resolveAppStrings(AppLanguage.SYSTEM.code, Locale.FRANCE))
    }

    @Test
    fun resolveAppMessage_mapsAllKeysAcrossLocales() {
        val keys = listOf(
            NowPlayingMessageKeys.GENIUS_NETWORK_ERROR,
            NowPlayingMessageKeys.GENIUS_NOT_FOUND,
            NowPlayingMessageKeys.GENIUS_NO_ANNOTATIONS,
            NowPlayingMessageKeys.GENIUS_MISMATCH,
            NowPlayingMessageKeys.GENIUS_SEARCHING,
            NowPlayingMessageKeys.CANDIDATE_NOT_FOUND,
            NowPlayingMessageKeys.CANDIDATE_SEARCH_FAILED,
            NowPlayingMessageKeys.MSG_CANDIDATE_APPLIED,
            NowPlayingMessageKeys.MSG_CANDIDATE_FAILED,
            NowPlayingMessageKeys.MSG_AUTO_MATCH_RESTORED
        )
        for (strings in listOf(ZhHansStrings, ZhHantStrings, EnStrings, JaStrings)) {
            for (key in keys) {
                val resolved = resolveAppMessage(key, strings)
                assertTrue("Key $key resolved to blank", !resolved.isNullOrBlank())
                assertFalse("Key $key was not mapped", resolved == key)
            }
        }
        assertNull(resolveAppMessage(null, EnStrings))
        assertNull(resolveAppMessage("   ", EnStrings))
        assertEquals("Custom status", resolveAppMessage("Custom status", EnStrings))
    }
}
