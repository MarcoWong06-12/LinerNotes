package com.linernotes.app.audit

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManifestAndProguardAuditTest {

    private fun resolveAppDir(): File {
        val candidates = listOf(
            File("."),
            File("app"),
            File("LinerNotes/app")
        )
        return candidates.firstOrNull { File(it, "src/main/AndroidManifest.xml").exists() }
            ?: error("Could not locate app/ directory from ${File(".").absolutePath}")
    }

    @Test
    fun manifestAndGradle_preserveCdCompanionIdentityAndAndroid14Services() {
        val appDir = resolveAppDir()
        val manifest = File(appDir, "src/main/AndroidManifest.xml").readText()
        val gradle = File(appDir, "build.gradle.kts").readText()

        assertTrue(gradle.contains("""namespace = "com.linernotes.app""""))
        assertTrue(gradle.contains("""applicationId = "com.linernotes.app""""))
        assertTrue(gradle.contains("isMinifyEnabled = true"))
        assertTrue(gradle.contains("isShrinkResources = true"))

        // Permissions & LaunchMode
        assertTrue(manifest.contains("android.permission.SYSTEM_ALERT_WINDOW"))
        assertTrue(manifest.contains("android.permission.POST_NOTIFICATIONS"))
        assertTrue(manifest.contains("android.permission.BLUETOOTH_CONNECT"))
        assertTrue(manifest.contains("android.permission.BLUETOOTH_SCAN"))
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_DATA_SYNC"))
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"))
        assertTrue(manifest.contains("""android:launchMode="singleTop""""))
        assertTrue(manifest.contains("""android:theme="@style/Theme.LinerNotes.Splash""""))

        // Services & absence of Spotify components
        assertTrue(manifest.contains("com.linernotes.app.core.translation.BatchTranslationService"))
        assertTrue(manifest.contains("com.linernotes.app.core.media.CompanionPlaybackService"))
        assertTrue(manifest.contains("com.linernotes.app.core.floating.FloatingLyricsService"))
        assertTrue(manifest.contains("com.linernotes.app.core.floating.FloatingLyricsTileService"))
        assertFalse(manifest.contains("MediaPlaybackSyncService"))
        assertFalse(manifest.contains("SpotifyBroadcastReceiver"))
        assertFalse(manifest.contains("com.spotify.music"))
    }

    @Test
    fun proguardRules_keepAllReflectionSerializationRoomAndServiceEntrypoints() {
        val appDir = resolveAppDir()
        val proguard = File(appDir, "proguard-rules.pro").readText()

        val requiredKeeps = listOf(
            "com.linernotes.app.LinerNotesApp",
            "com.linernotes.app.MainActivity",
            "com.linernotes.app.core.floating.FloatingLyricsService",
            "com.linernotes.app.core.floating.FloatingLyricsTileService",
            "com.linernotes.app.core.translation.BatchTranslationService",
            "com.linernotes.app.core.media.CompanionPlaybackService",
            "com.linernotes.app.core.preference.AiPreferencesEntryPoint",
            "com.linernotes.app.core.preference.FloatingLyricsPreferencesEntryPoint",
            "com.linernotes.app.data.local.relation.**",
            "com.linernotes.app.data.local.CachedSongCodec",
            "com.linernotes.app.core.floating.CdFloatingBridge",
            "com.linernotes.app.core.playback.LyricsContentState",
            "com.linernotes.app.core.playback.TrackPlaybackState",
            "com.linernotes.app.core.playback.PlaybackClockState",
            "com.linernotes.app.core.playback.TrackMetadataState"
        )
        for (rule in requiredKeeps) {
            assertTrue("Missing ProGuard keep rule for $rule", proguard.contains(rule))
        }
        assertFalse(proguard.contains("MediaPlaybackSyncService"))
        assertFalse(proguard.contains("SpotifyBroadcastReceiver"))
    }

    @Test
    fun stringResources_haveLinerNotesAppNameInAllLocales() {
        val appDir = resolveAppDir()
        val resourceDirs = listOf("values", "values-en", "values-ja", "values-zh-rCN", "values-zh-rTW")
        for (dir in resourceDirs) {
            val file = File(appDir, "src/main/res/$dir/strings.xml")
            assertTrue("Missing $dir/strings.xml", file.exists())
            val text = file.readText()
            assertTrue("app_name must be LinerNotes in $dir", text.contains("""<string name="app_name">LinerNotes</string>"""))
            assertFalse("Unexpected LyricNotes branding in $dir", text.contains("LyricNotes"))
            assertFalse("Unexpected Spotify branding in $dir", text.contains("Spotify"))
        }
    }
}
