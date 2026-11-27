package com.linernotes.app.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.linernotes.app.data.local.dao.AlbumDao
import com.linernotes.app.data.local.dao.BookletDao
import com.linernotes.app.data.local.dao.CachedSongDao
import com.linernotes.app.data.local.dao.LyricAnnotationDao
import com.linernotes.app.data.local.dao.LyricOffsetDao
import com.linernotes.app.data.local.entity.CachedSongEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy

class LinerNotesDatabaseMigrationTest {

    @Test
    fun database_exposesAllFiveDaosIncludingCachedSongDao() {
        val daoReturnTypes = LinerNotesDatabase::class.java.declaredMethods
            .filter { Modifier.isAbstract(it.modifiers) }
            .associate { it.name to it.returnType }

        assertEquals(AlbumDao::class.java, daoReturnTypes["albumDao"])
        assertEquals(BookletDao::class.java, daoReturnTypes["bookletDao"])
        assertEquals(LyricOffsetDao::class.java, daoReturnTypes["lyricOffsetDao"])
        assertEquals(LyricAnnotationDao::class.java, daoReturnTypes["lyricAnnotationDao"])
        assertEquals(CachedSongDao::class.java, daoReturnTypes["cachedSongDao"])
    }

    @Test
    fun migration5To6_executesExactCachedSongsTableSql() {
        val migration = LinerNotesDatabase.MIGRATION_5_6
        assertEquals(5, migration.startVersion)
        assertEquals(6, migration.endVersion)

        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0] as String)
            }
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase

        migration.migrate(dbProxy)

        assertEquals(listOf(LinerNotesDatabase.CREATE_CACHED_SONGS_TABLE_SQL), executedSql)
    }

    @Test
    fun migration5To6_sqlMatchesCachedSongEntityColumnsTypesAndNullability() {
        val sql = LinerNotesDatabase.CREATE_CACHED_SONGS_TABLE_SQL
        assertTrue(sql.startsWith("CREATE TABLE IF NOT EXISTS `cached_songs` ("))
        assertTrue(sql.endsWith("PRIMARY KEY(`cacheKey`))"))

        val expectedColumns = mapOf(
            "cacheKey" to Pair(String::class.java, "`cacheKey` TEXT NOT NULL"),
            "lyricsJson" to Pair(String::class.java, "`lyricsJson` TEXT NOT NULL"),
            "songStoryJson" to Pair(String::class.java, "`songStoryJson` TEXT"),
            "annotationsJson" to Pair(String::class.java, "`annotationsJson` TEXT NOT NULL"),
            "geniusNotice" to Pair(String::class.java, "`geniusNotice` TEXT"),
            "hasAttemptedGenius" to Pair(Boolean::class.javaPrimitiveType!!, "`hasAttemptedGenius` INTEGER NOT NULL"),
            "updatedAt" to Pair(Long::class.javaPrimitiveType!!, "`updatedAt` INTEGER NOT NULL")
        )

        val entityFields = CachedSongEntity::class.java.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) || it.isSynthetic }
        assertEquals(expectedColumns.size, entityFields.size)
        for (field in entityFields) {
            val expected = expectedColumns[field.name]
            requireNotNull(expected) { "Unexpected field on CachedSongEntity: ${field.name}" }
            assertEquals("Type mismatch for ${field.name}", expected.first, field.type)
            assertTrue("Missing or mismatched SQL column def for ${field.name}", sql.contains(expected.second))
        }

        // Nullable columns must NOT carry NOT NULL
        assertFalse(sql.contains("`songStoryJson` TEXT NOT NULL"))
        assertFalse(sql.contains("`geniusNotice` TEXT NOT NULL"))

        // Defaults match CachedSongEntity constructor contract
        val entity = CachedSongEntity(cacheKey = "k", lyricsJson = "[]")
        assertNull(entity.songStoryJson)
        assertEquals("[]", entity.annotationsJson)
        assertNull(entity.geniusNotice)
        assertFalse(entity.hasAttemptedGenius)
    }
}
