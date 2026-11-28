package com.linernotes.app.data.remote

import com.linernotes.app.core.lyric.LyricSearchCleaner
import com.linernotes.app.core.network.LinerNotesHttpClient
import com.linernotes.app.core.util.ChineseConverter
import com.linernotes.app.data.local.entity.TrackEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

data class OnlineAlbumInfo(
    val collectionId: Long,
    val source: String = "iTunes", // "iTunes" or "NetEase"
    val title: String,
    val artist: String,
    val releaseYear: String,
    val coverUrl: String,
    val trackCount: Int
)

object MetadataService {

    private val HEADERS = mapOf(
        "User-Agent" to "LinerNotes/1.0 (Android; https://github.com/MarcoWong06-12/LinerNotes)"
    )

    private val NETEASE_HEADERS = mapOf(
        "Referer" to "https://music.163.com/",
        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
    )

    /**
     * 并发从网易云音乐与 Apple Music / iTunes 检索专辑候选列表
     */
    suspend fun searchAlbums(query: String): List<OnlineAlbumInfo> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        val neteaseDeferred = async { searchNetEaseAlbums(trimmed) }
        val itunesDeferred = async { searchItunesAlbums(trimmed) }

        val neteaseList = try {
            neteaseDeferred.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        val itunesList = try {
            itunesDeferred.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }

        val combined = mutableListOf<OnlineAlbumInfo>()
        // 若查询包含日文假名或中文，优先展示网易云原生专辑名，两者皆收录
        combined.addAll(neteaseList)
        combined.addAll(itunesList)

        deduplicateAlbums(combined).take(15)
    }

    private val EDITION_BRACKET_REGEX = Regex(
        """[\(\[\{（【［]\s*(?:super\s+deluxe|deluxe(?:\s+(?:edition|version))?|expanded(?:\s+(?:edition|version))?|standard(?:\s+(?:edition|version))?|special(?:\s+(?:edition|version))?|explicit|clean|(?:\d{4}\s+)?remaster(?:ed)?(?:\s*\d{4})?|bonus\s+track(?:\s+version)?|anniversary(?:\s+edition)?|collector'?s?\s+edition|complete\s+edition|platinum\s+edition)\s*[\)\]\}）】］]""",
        RegexOption.IGNORE_CASE
    )
    private val EDITION_HYPHEN_REGEX = Regex(
        """\s*[-–—]\s*(?:super\s+deluxe|deluxe(?:\s+(?:edition|version))?|expanded(?:\s+(?:edition|version))?|standard(?:\s+(?:edition|version))?|special(?:\s+(?:edition|version))?|explicit|(?:\d{4}\s+)?remaster(?:ed)?(?:\s*\d{4})?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val PAREN_ALIAS_REGEX = Regex("""[\(\[\{（【［].*?[\)\]\}）】］]""")
    private val MULTI_ARTIST_SPLIT_REGEX = Regex(
        """\s*[/,&×、]\s*|\s+(?:feat\.|featuring|ft\.|with)\s+""",
        RegexOption.IGNORE_CASE
    )
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val YEAR_4_DIGITS_REGEX = Regex("""\b\d{4}\b""")

    internal fun normalizeAlbumTitleForDedup(title: String): String {
        val simplified = ChineseConverter.toSimplified(title.trim())
        var stripped = simplified
        repeat(3) {
            val next = stripped
                .replace(EDITION_BRACKET_REGEX, " ")
                .replace(EDITION_HYPHEN_REGEX, "")
                .trim()
            if (next == stripped) return@repeat
            stripped = next
        }
        val normalizedStripped = stripped
            .lowercase()
            .replace(NON_ALNUM_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        if (normalizedStripped.isNotEmpty()) return normalizedStripped
        return simplified
            .lowercase()
            .replace(NON_ALNUM_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    internal fun normalizeArtistForDedup(artist: String): String {
        val simplified = ChineseConverter.toSimplified(artist.trim())
        val withoutParens = simplified.replace(PAREN_ALIAS_REGEX, " ").trim()
        val primary = withoutParens.split(MULTI_ARTIST_SPLIT_REGEX).firstOrNull()?.trim().orEmpty()
        val candidate = primary.ifBlank { simplified }
        return candidate
            .lowercase()
            .replace(NON_ALNUM_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun hasValidYear(year: String): Boolean = YEAR_4_DIGITS_REGEX.containsMatchIn(year)

    private fun scoreAlbumRichness(album: OnlineAlbumInfo): Int {
        var score = 0
        if (album.coverUrl.isNotBlank()) score += 100
        if (hasValidYear(album.releaseYear)) score += 40
        if (album.trackCount > 0) score += 20 + album.trackCount.coerceAtMost(30)
        if (!EDITION_BRACKET_REGEX.containsMatchIn(album.title)) score += 5
        return score
    }

    private fun mergeDuplicateAlbums(first: OnlineAlbumInfo, second: OnlineAlbumInfo): OnlineAlbumInfo {
        val (winner, other) = if (scoreAlbumRichness(second) > scoreAlbumRichness(first)) {
            second to first
        } else {
            first to second
        }
        return winner.copy(
            coverUrl = winner.coverUrl.ifBlank { other.coverUrl },
            releaseYear = if (hasValidYear(winner.releaseYear)) winner.releaseYear else other.releaseYear,
            trackCount = if (winner.trackCount > 0) winner.trackCount else other.trackCount
        )
    }

    /**
     * 跨源（网易云 / iTunes）智能专辑去重：
     * 按规范化专辑名 + 主艺术家合并重复条目，优先保留封面、年份与曲目数最完整的版本。
     */
    internal fun deduplicateAlbums(results: List<OnlineAlbumInfo>): List<OnlineAlbumInfo> {
        if (results.size <= 1) return results

        val seenSourceIds = mutableSetOf<String>()
        val deduped = mutableListOf<OnlineAlbumInfo>()
        val keyToIndex = mutableMapOf<Pair<String, String>, Int>()

        for (album in results) {
            val sourceKey = "${album.source}:${album.collectionId}"
            if (!seenSourceIds.add(sourceKey)) continue

            val normTitle = normalizeAlbumTitleForDedup(album.title)
            val normArtist = normalizeArtistForDedup(album.artist)
            if (normTitle.isBlank()) {
                deduped.add(album)
                continue
            }

            val dedupKey = normTitle to normArtist
            val existingIdx = keyToIndex[dedupKey]
            if (existingIdx == null) {
                keyToIndex[dedupKey] = deduped.size
                deduped.add(album)
            } else {
                deduped[existingIdx] = mergeDuplicateAlbums(deduped[existingIdx], album)
            }
        }
        return deduped
    }

    suspend fun searchAlbum(query: String): OnlineAlbumInfo? {
        return searchAlbums(query).firstOrNull()
    }

    private const val MIN_COVER_MATCH_SCORE = 50

    internal data class ItunesTrackCandidate(
        val trackName: String,
        val artistName: String,
        val artworkUrl100: String
    )

    internal fun selectBestItunesCover(
        candidates: List<ItunesTrackCandidate>,
        targetTitle: String,
        targetArtist: String,
        minScore: Int = MIN_COVER_MATCH_SCORE
    ): String? {
        if (candidates.isEmpty() || targetTitle.isBlank()) return null
        val cleanTitle = LyricSearchCleaner.cleanTrackTitle(targetTitle).ifBlank { targetTitle }
        val artistTargets = GeniusService.extractArtistCandidates(targetArtist)
            .ifEmpty { listOf(LyricSearchCleaner.cleanArtist(targetArtist)).filter { it.isNotBlank() } }
            .ifEmpty { listOf("") }

        var bestCover: String? = null
        var bestScore = Int.MIN_VALUE

        for (cand in candidates) {
            if (cand.artworkUrl100.isBlank()) continue
            var candBest = Int.MIN_VALUE
            for (tArtist in artistTargets) {
                val s = LyricSearchCleaner.scoreCandidateMatch(
                    candidateTitle = cand.trackName,
                    candidateArtist = cand.artistName,
                    targetTitle = cleanTitle,
                    targetArtist = tArtist
                )
                if (s > candBest) candBest = s
            }
            if (candBest >= minScore && candBest > bestScore) {
                bestScore = candBest
                bestCover = cand.artworkUrl100
                    .replace("100x100bb.jpg", "600x600bb.jpg")
                    .replace("100x100", "600x600")
            }
        }
        return bestCover
    }

    /**
     * 针对正在播放的单曲检索官方原版超高清专辑封面（优先 iTunes / Apple Music 1000x1000/600x600 原图，兜底网易云音乐）
     */
    suspend fun fetchTrackCover(title: String, artist: String): String? = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext null
        val queries = LyricSearchCleaner.buildSearchQueries(title, artist)

        for (q in queries) {
            try {
                val encoded = URLEncoder.encode(q, "UTF-8")
                val itunesUrl = "https://itunes.apple.com/search?term=$encoded&entity=song&limit=5"
                val jsonStr = LinerNotesHttpClient.get(itunesUrl, HEADERS)
                if (!jsonStr.isNullOrBlank()) {
                    val root = JSONObject(jsonStr)
                    val results = root.optJSONArray("results")
                    if (results != null && results.length() > 0) {
                        val candidates = mutableListOf<ItunesTrackCandidate>()
                        for (i in 0 until results.length()) {
                            val item = results.optJSONObject(i) ?: continue
                            candidates.add(
                                ItunesTrackCandidate(
                                    trackName = item.optString("trackName", ""),
                                    artistName = item.optString("artistName", ""),
                                    artworkUrl100 = item.optString("artworkUrl100", "")
                                )
                            )
                        }
                        val matchedCover = selectBestItunesCover(candidates, title, artist)
                        if (!matchedCover.isNullOrBlank()) {
                            return@withContext matchedCover
                        }
                    }
                }
            } catch (e: Exception) {
                // 继续尝试下一个候选词
            }
        }

        // 兜底：网易云专辑检索（当指定了目标歌手时校验歌手相似度，避免纯歌名搜到同名异主专辑）
        val targetArtists = GeniusService.extractArtistCandidates(artist)
            .ifEmpty { listOf(LyricSearchCleaner.cleanArtist(artist)).filter { it.isNotBlank() } }
            .map { LyricSearchCleaner.normalizeForMatching(it) }
            .filter { it.isNotBlank() }
        for (q in queries) {
            try {
                val albums = searchAlbums(q)
                val matchedAlbum = albums.firstOrNull { album ->
                    if (album.coverUrl.isBlank()) return@firstOrNull false
                    if (targetArtists.isEmpty()) return@firstOrNull true
                    val normAlbumArtist = LyricSearchCleaner.normalizeForMatching(album.artist)
                    normAlbumArtist.isNotBlank() && targetArtists.any { t ->
                        normAlbumArtist == t || normAlbumArtist.contains(t) || t.contains(normAlbumArtist)
                    }
                }
                if (matchedAlbum != null) {
                    return@withContext matchedAlbum.coverUrl
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // ignore
            }
        }

        null
    }

    private fun searchNetEaseAlbums(query: String): List<OnlineAlbumInfo> {
        return try {
            val postParams = mapOf(
                "s" to query,
                "type" to "10",
                "offset" to "0",
                "limit" to "10"
            )
            val jsonStr = LinerNotesHttpClient.postForm(
                "https://music.163.com/api/cloudsearch/pc",
                postParams,
                NETEASE_HEADERS
            ) ?: return emptyList()

            val root = JSONObject(jsonStr)
            val result = root.optJSONObject("result") ?: return emptyList()
            val albums = result.optJSONArray("albums") ?: return emptyList()

            val list = mutableListOf<OnlineAlbumInfo>()
            for (i in 0 until albums.length()) {
                val item = albums.optJSONObject(i) ?: continue
                val id = item.optLong("id", 0L)
                if (id <= 0L) continue

                val title = item.optString("name", "").trim()
                if (title.isBlank()) continue

                val artistObj = item.optJSONObject("artist")
                val artistName = artistObj?.optString("name", "")?.trim()
                    ?: item.optJSONArray("artists")?.optJSONObject(0)?.optString("name", "")?.trim()
                    ?: "未知艺术家"

                val publishTime = item.optLong("publishTime", 0L)
                val year = if (publishTime > 0L) {
                    val cal = java.util.Calendar.getInstance()
                    cal.timeInMillis = publishTime
                    cal.get(java.util.Calendar.YEAR).toString()
                } else "未知年份"

                var rawCover = item.optString("picUrl", "")
                if (rawCover.startsWith("http://")) {
                    rawCover = rawCover.replaceFirst("http://", "https://")
                }
                val coverUrl = if (rawCover.isNotBlank() && !rawCover.contains("?param=")) {
                    "$rawCover?param=600y600"
                } else rawCover

                val trackCount = item.optInt("size", 0)

                list.add(
                    OnlineAlbumInfo(
                        collectionId = id,
                        source = "NetEase",
                        title = title,
                        artist = artistName,
                        releaseYear = year,
                        coverUrl = coverUrl,
                        trackCount = trackCount
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun searchItunesAlbums(query: String): List<OnlineAlbumInfo> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val urlsToTry = mutableListOf<String>()

            val hasJapanese = query.any { it in '\u3040'..'\u30ff' }
            val hasCjk = query.any { it in '\u4e00'..'\u9fff' }

            if (hasJapanese) {
                urlsToTry.add("https://itunes.apple.com/search?term=$encoded&entity=album&limit=8&country=JP")
            } else if (hasCjk) {
                urlsToTry.add("https://itunes.apple.com/search?term=$encoded&entity=album&limit=8&country=HK")
            }
            urlsToTry.add("https://itunes.apple.com/search?term=$encoded&entity=album&limit=8")

            val list = mutableListOf<OnlineAlbumInfo>()
            val seenIds = mutableSetOf<Long>()

            for (url in urlsToTry) {
                val jsonStr = LinerNotesHttpClient.get(url, HEADERS) ?: continue
                val root = JSONObject(jsonStr)
                val results = root.optJSONArray("results") ?: continue

                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val collectionId = item.optLong("collectionId", 0L)
                    if (collectionId <= 0L || !seenIds.add(collectionId)) continue

                    val title = item.optString("collectionName", query)
                    val artist = item.optString("artistName", "Unknown Artist")
                    val releaseDate = item.optString("releaseDate", "")
                    val year = if (releaseDate.length >= 4) releaseDate.substring(0, 4) else "未知年份"
                    val rawCover = item.optString("artworkUrl100", "")
                    val coverUrl = rawCover.replace("100x100bb.jpg", "600x600bb.jpg")
                        .replace("100x100", "600x600")
                    val trackCount = item.optInt("trackCount", 0)

                    list.add(
                        OnlineAlbumInfo(
                            collectionId = collectionId,
                            source = "iTunes",
                            title = title,
                            artist = artist,
                            releaseYear = year,
                            coverUrl = coverUrl,
                            trackCount = trackCount
                        )
                    )
                }
                if (list.size >= 8) break
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun fetchTracksWithLyrics(
        collectionId: Long,
        source: String = "iTunes",
        albumId: String,
        artistName: String,
        albumTitle: String
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        if (source == "NetEase") {
            fetchNetEaseTracksWithLyrics(collectionId, albumId, artistName, albumTitle)
        } else {
            fetchItunesTracksWithLyrics(collectionId, albumId, artistName, albumTitle)
        }
    }

    private suspend fun fetchNetEaseTracksWithLyrics(
        albumIdNum: Long,
        localAlbumId: String,
        artistName: String,
        albumTitle: String
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        try {
            val url = "https://music.163.com/api/v1/album/$albumIdNum"
            val jsonStr = LinerNotesHttpClient.get(url, NETEASE_HEADERS) ?: return@withContext emptyList()
            val root = JSONObject(jsonStr)
            val songs = root.optJSONArray("songs") ?: return@withContext emptyList()

            val songList = mutableListOf<JSONObject>()
            for (i in 0 until songs.length()) {
                val song = songs.optJSONObject(i) ?: continue
                songList.add(song)
            }

            songList.sortBy { it.optInt("no", 1) }

            val deferredList = songList.mapIndexed { index, song ->
                async {
                    val songId = song.optLong("id", 0L)
                    val trackNum = song.optInt("no", index + 1)
                    val rawTrackName = song.optString("name", "Track $trackNum")
                    val cleanTrackName = LyricSearchCleaner.cleanTrackTitle(rawTrackName)
                    val duration = song.optLong("dt", 0L)

                    // 优先通过精准 NetEase songId 获取歌词与翻译，若无则回退多源 UnifiedLyricsService
                    val lyricResult = (if (songId > 0L) {
                        NetEaseLyricsService.fetchLyricById(songId, cleanTrackName, artistName)
                    } else null) ?: UnifiedLyricsService.fetchLyrics(cleanTrackName, artistName)

                    TrackEntity(
                        albumId = localAlbumId,
                        trackNumber = trackNum,
                        title = cleanTrackName,
                        translatedTitle = null,
                        originalLyrics = lyricResult?.originalLyrics,
                        translatedLyrics = lyricResult?.translatedLyrics,
                        durationMs = if (duration > 0) duration else null
                    )
                }
            }
            deferredList.awaitAll()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchItunesTracksWithLyrics(
        collectionId: Long,
        localAlbumId: String,
        artistName: String,
        albumTitle: String
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        try {
            val lookupUrl = "https://itunes.apple.com/lookup?id=$collectionId&entity=song"
            val jsonStr = LinerNotesHttpClient.get(lookupUrl, HEADERS) ?: return@withContext emptyList()
            val root = JSONObject(jsonStr)
            val results = root.optJSONArray("results") ?: return@withContext emptyList()

            val songs = mutableListOf<JSONObject>()
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                if (item.optString("wrapperType") == "track") {
                    songs.add(item)
                }
            }

            songs.sortBy { it.optInt("trackNumber", 1) }

            // 并发加速检索全辑各曲目歌词
            val deferredList = songs.mapIndexed { index, song ->
                async {
                    val trackNum = song.optInt("trackNumber", index + 1)
                    val rawTrackName = song.optString("trackName", "Track $trackNum")
                    val cleanTrackName = LyricSearchCleaner.cleanTrackTitle(rawTrackName)
                    val duration = song.optLong("trackTimeMillis", 0L)

                    val lyricResult = UnifiedLyricsService.fetchLyrics(cleanTrackName, artistName)

                    TrackEntity(
                        albumId = localAlbumId,
                        trackNumber = trackNum,
                        title = cleanTrackName,
                        translatedTitle = null,
                        originalLyrics = lyricResult?.originalLyrics,
                        translatedLyrics = lyricResult?.translatedLyrics,
                        durationMs = if (duration > 0) duration else null
                    )
                }
            }

            deferredList.awaitAll()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
