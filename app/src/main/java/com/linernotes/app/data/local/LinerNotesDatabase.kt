package com.linernotes.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.linernotes.app.data.local.dao.AlbumDao
import com.linernotes.app.data.local.dao.BookletDao
import com.linernotes.app.data.local.dao.CachedSongDao
import com.linernotes.app.data.local.dao.LyricAnnotationDao
import com.linernotes.app.data.local.dao.LyricOffsetDao
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.BookletPageEntity
import com.linernotes.app.data.local.entity.CachedSongEntity
import com.linernotes.app.data.local.entity.LyricAnnotationEntity
import com.linernotes.app.data.local.entity.LyricOffsetEntity
import com.linernotes.app.data.local.entity.SongStoryEntity
import com.linernotes.app.data.local.entity.TrackEntity

@Database(
    entities = [
        AlbumEntity::class,
        TrackEntity::class,
        BookletPageEntity::class,
        LyricOffsetEntity::class,
        LyricAnnotationEntity::class,
        SongStoryEntity::class,
        CachedSongEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class LinerNotesDatabase : RoomDatabase() {
    abstract fun albumDao(): AlbumDao
    abstract fun bookletDao(): BookletDao
    abstract fun lyricOffsetDao(): LyricOffsetDao
    abstract fun lyricAnnotationDao(): LyricAnnotationDao
    abstract fun cachedSongDao(): CachedSongDao

    companion object {
        internal const val CREATE_CACHED_SONGS_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS `cached_songs` (`cacheKey` TEXT NOT NULL, `lyricsJson` TEXT NOT NULL, `songStoryJson` TEXT, `annotationsJson` TEXT NOT NULL, `geniusNotice` TEXT, `hasAttemptedGenius` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))"

        /**
         * Preserves all existing v5 user CD shelves, tracks, booklets, offsets, and annotations
         * when upgrading to v6 by creating only the new `cached_songs` table.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_CACHED_SONGS_TABLE_SQL)
            }
        }
    }
}
