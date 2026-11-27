# LinerNotes Release R8 / ProGuard Rules

# Preserve line numbers and source filenames for readable crash stacktraces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Kotlin metadata & annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# Keep Manifest-declared Android components and Application class
-keep public class com.linernotes.app.LinerNotesApp
-keep public class com.linernotes.app.MainActivity
-keep public class com.linernotes.app.core.floating.FloatingLyricsService
-keep public class com.linernotes.app.core.floating.FloatingLyricsTileService
-keep public class com.linernotes.app.core.translation.BatchTranslationService
-keep public class com.linernotes.app.core.media.CompanionPlaybackService

# Keep Hilt EntryPoints and generated components
-keep @dagger.hilt.EntryPoint interface * { *; }
-keep @dagger.hilt.InstallIn interface * { *; }
-keep class com.linernotes.app.core.preference.AiPreferencesEntryPoint { *; }
-keep class com.linernotes.app.core.preference.FloatingLyricsPreferencesEntryPoint { *; }

# Keep Room Database, Entities, Relations, and DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.linernotes.app.data.local.entity.** { *; }
-keep class com.linernotes.app.data.local.relation.** { *; }

# Keep Domain Models, Playback State & Floating Bridge used across services/UI/persistence
-keep class com.linernotes.app.domain.model.** { *; }
-keep class com.linernotes.app.core.playback.TrackPlaybackState { *; }
-keep class com.linernotes.app.core.playback.PlaybackClockState { *; }
-keep class com.linernotes.app.core.playback.TrackMetadataState { *; }
-keep class com.linernotes.app.core.playback.LyricsContentState { *; }
-keep class com.linernotes.app.core.playback.MissingTranslationNotice { *; }
-keep class com.linernotes.app.core.playback.MediaSourceApp { *; }
-keep class com.linernotes.app.core.playback.QueueTrackItem { *; }
-keep class com.linernotes.app.core.floating.CdFloatingBridge { *; }

# Keep Kotlin Serialization DTOs, Companions, and generated serializers (CachedSongCodec)
-keep class com.linernotes.app.data.local.CachedSongPayload { *; }
-keep class com.linernotes.app.data.local.CachedSongCodec$* { *; }
-keep @kotlinx.serialization.Serializable class com.linernotes.app.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.* <fields>;
    @kotlinx.serialization.* <methods>;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp / Conscrypt / Coroutines optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn retrofit2.**

# Strip debug logs in Release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
