package com.linernotes.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataServiceDedupTest {

    private fun album(
        id: Long,
        source: String,
        title: String,
        artist: String,
        year: String = "2020",
        cover: String = "https://example.com/cover.jpg",
        trackCount: Int = 12
    ) = OnlineAlbumInfo(
        collectionId = id,
        source = source,
        title = title,
        artist = artist,
        releaseYear = year,
        coverUrl = cover,
        trackCount = trackCount
    )

    @Test
    fun deduplicateAlbums_removesExactAndSameSourceDuplicates() {
        val list = listOf(
            album(1L, "iTunes", "1989", "Taylor Swift"),
            album(1L, "iTunes", "1989", "Taylor Swift"),
            album(2L, "NetEase", "1989", "Taylor Swift")
        )
        val deduped = MetadataService.deduplicateAlbums(list)
        assertEquals(1, deduped.size)
        assertEquals("1989", deduped[0].title)
    }

    @Test
    fun deduplicateAlbums_mergesCrossSourceAndPrefersRichestEntry() {
        val sparseNetEase = album(
            id = 100L,
            source = "NetEase",
            title = "After Hours",
            artist = "The Weeknd",
            year = "未知年份",
            cover = "",
            trackCount = 0
        )
        val richItunes = album(
            id = 200L,
            source = "iTunes",
            title = "After Hours (Deluxe)",
            artist = "the weeknd",
            year = "2020",
            cover = "https://is1-ssl.mzstatic.com/cover.jpg",
            trackCount = 17
        )

        val deduped = MetadataService.deduplicateAlbums(listOf(sparseNetEase, richItunes))
        assertEquals(1, deduped.size)
        assertEquals(200L, deduped[0].collectionId)
        assertEquals("iTunes", deduped[0].source)
        assertEquals("https://is1-ssl.mzstatic.com/cover.jpg", deduped[0].coverUrl)
        assertEquals("2020", deduped[0].releaseYear)
        assertEquals(17, deduped[0].trackCount)
    }

    @Test
    fun deduplicateAlbums_normalizesEditionSuffixesPunctuationAndTraditionalChinese() {
        val list = listOf(
            album(10L, "NetEase", "葉惠美", "周杰倫 (Jay Chou)", year = "2003", trackCount = 11),
            album(20L, "iTunes", "叶惠美 [Deluxe Edition]", "周杰伦", year = "2003", trackCount = 11),
            album(30L, "iTunes", "Abbey Road (2019 Remastered)", "The Beatles", year = "1969", trackCount = 17),
            album(40L, "NetEase", "Abbey Road - Remastered", "The Beatles", year = "1969", cover = "", trackCount = 17),
            album(50L, "iTunes", "DAMN. (Explicit)", "Kendrick Lamar", year = "2017", trackCount = 14),
            album(60L, "NetEase", "DAMN.", "Kendrick Lamar", year = "2017", trackCount = 14)
        )

        val deduped = MetadataService.deduplicateAlbums(list)
        assertEquals(3, deduped.size)
        assertTrue(deduped.any { it.collectionId == 10L || it.collectionId == 20L })
        assertTrue(deduped.any { it.collectionId == 30L })
        assertTrue(deduped.any { it.collectionId == 60L })
    }

    @Test
    fun deduplicateAlbums_preservesDistinctAlbumsAndDistinctArtists() {
        val list = listOf(
            album(1L, "iTunes", "1989", "Taylor Swift"),
            album(2L, "iTunes", "1989 (Taylor's Version)", "Taylor Swift"),
            album(3L, "iTunes", "Greatest Hits", "Queen"),
            album(4L, "iTunes", "Greatest Hits", "Guns N' Roses"),
            album(5L, "NetEase", "Folklore", "Taylor Swift")
        )

        val deduped = MetadataService.deduplicateAlbums(list)
        assertEquals(5, deduped.size)
    }
}
