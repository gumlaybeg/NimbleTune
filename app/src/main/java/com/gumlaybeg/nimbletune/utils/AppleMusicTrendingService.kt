package com.gumlaybeg.nimbletune.utils

import com.music.innertube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class AppleTrendingSong(
    val rank: Int,
    val id: String,
    val title: String,
    val artistName: String,
    val artistId: String?,
    val artistUrl: String?,
    val artworkUrl: String,
    val genres: List<String>,
    val isExplicit: Boolean,
    val releaseDate: String?,
    val appleUrl: String?,
)

data class AppleTrendingArtist(
    val rank: Int,
    val id: String,
    val name: String,
    val artworkUrl: String,
    val topTitle: String,
    val chartCount: Int,
    val bestChartRank: Int,
    val genres: List<String>,
    val appleUrl: String?,
)

data class AppleTrendingData(
    val countryCode: String,
    val songs: List<AppleTrendingSong>,
    val artists: List<AppleTrendingArtist>,
    val updated: String?,
)

data class TrendingCountryOption(
    val code: String,
    val label: String,
)

object AppleMusicTrendingService {
    val supportedCountries = listOf(
        TrendingCountryOption("us", "United States"),
        TrendingCountryOption("gb", "United Kingdom"),
        TrendingCountryOption("jp", "Japan"),
        TrendingCountryOption("kr", "South Korea"),
        TrendingCountryOption("de", "Germany"),
        TrendingCountryOption("fr", "France"),
        TrendingCountryOption("ca", "Canada"),
        TrendingCountryOption("au", "Australia"),
        TrendingCountryOption("br", "Brazil"),
        TrendingCountryOption("mx", "Mexico"),
        TrendingCountryOption("es", "Spain"),
        TrendingCountryOption("it", "Italy"),
        TrendingCountryOption("in", "India"),
        TrendingCountryOption("id", "Indonesia"),
        TrendingCountryOption("tr", "Turkey"),
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxy(YouTube.proxy)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Serializable
    private data class AppleRssEnvelope(
        val feed: AppleRssFeed? = null,
    )

    @Serializable
    private data class AppleRssFeed(
        val title: String? = null,
        val country: String? = null,
        val updated: String? = null,
        val results: List<AppleRssItem> = emptyList(),
    )

    @Serializable
    private data class AppleRssItem(
        val id: String = "",
        val name: String = "",
        val artistName: String = "",
        val artistId: String? = null,
        val artistUrl: String? = null,
        val artworkUrl100: String? = null,
        val releaseDate: String? = null,
        val contentAdvisoryRating: String? = null,
        val url: String? = null,
        val genres: List<AppleRssGenre> = emptyList(),
    )

    @Serializable
    private data class AppleRssGenre(
        @SerialName("genreId") val genreId: String? = null,
        val name: String = "",
    )

    private fun resizeArtwork(url: String?, size: Int = 600): String {
        if (url.isNullOrBlank()) return ""
        return url
            .replace(Regex("""\d+x\d+bb\."""), "${size}x${size}bb.")
            .replace(Regex("""\d+x\d+\."""), "${size}x${size}.")
    }

    private fun fetchFeed(url: String): AppleRssFeed {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Android; Mobile) NimbleTune/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Apple Music charts HTTP ${response.code}")
            }
            val body = response.body?.string() ?: throw IllegalStateException("Empty Apple Music response")
            return json.decodeFromString<AppleRssEnvelope>(body).feed
                ?: throw IllegalStateException("Missing feed payload")
        }
    }

    suspend fun fetchTrending(countryCode: String): AppleTrendingData = withContext(Dispatchers.IO) {
        val normalizedCountry = countryCode.lowercase().ifBlank { "us" }
        val songsUrl = "https://rss.marketingtools.apple.com/api/v2/$normalizedCountry/music/most-played/50/songs.json"
        val albumsUrl = "https://rss.marketingtools.apple.com/api/v2/$normalizedCountry/music/most-played/25/albums.json"

        coroutineScope {
            val songsFeedDeferred = async { fetchFeed(songsUrl) }
            val albumsFeedDeferred = async { runCatching { fetchFeed(albumsUrl) }.getOrNull() }

            val songsFeed = songsFeedDeferred.await()
            val albumsFeed = albumsFeedDeferred.await()

            val songs = songsFeed.results.mapIndexed { index, item ->
                AppleTrendingSong(
                    rank = index + 1,
                    id = item.id.ifBlank { "${index}_${item.name}" },
                    title = item.name,
                    artistName = item.artistName,
                    artistId = item.artistId,
                    artistUrl = item.artistUrl,
                    artworkUrl = resizeArtwork(item.artworkUrl100, 600),
                    genres = item.genres.map { it.name }.filter { it.isNotBlank() && !it.equals("Music", ignoreCase = true) },
                    isExplicit = item.contentAdvisoryRating.equals("Explicit", ignoreCase = true),
                    releaseDate = item.releaseDate,
                    appleUrl = item.url,
                )
            }

            data class ArtistAccumulator(
                val id: String,
                val name: String,
                var artworkUrl: String,
                var topTitle: String,
                var bestRank: Int,
                var score: Double,
                var count: Int,
                val genres: LinkedHashSet<String>,
                var appleUrl: String?,
            )

            val artistMap = linkedMapOf<String, ArtistAccumulator>()

            fun accumulate(
                item: AppleRssItem,
                rank: Int,
                weight: Double,
            ) {
                val rawArtist = item.artistName.trim()
                if (rawArtist.isBlank() || rawArtist.equals("Various Artists", ignoreCase = true)) return
                val primaryArtist = rawArtist
                    .split(Regex("""\s*(?:,|&|feat\.|ft\.|with|x)\s*""", RegexOption.IGNORE_CASE))
                    .firstOrNull()
                    ?.trim()
                    ?.ifBlank { rawArtist }
                    ?: rawArtist
                val key = primaryArtist.lowercase()
                val art = resizeArtwork(item.artworkUrl100, 600)
                val itemGenres = item.genres.map { it.name }.filter { it.isNotBlank() && !it.equals("Music", ignoreCase = true) }
                val points = ((55 - rank).coerceAtLeast(1)) * weight

                val existing = artistMap[key]
                if (existing == null) {
                    artistMap[key] = ArtistAccumulator(
                        id = item.artistId ?: key,
                        name = primaryArtist,
                        artworkUrl = art,
                        topTitle = item.name,
                        bestRank = rank,
                        score = points,
                        count = 1,
                        genres = LinkedHashSet(itemGenres),
                        appleUrl = item.artistUrl ?: item.url,
                    )
                } else {
                    existing.score += points
                    existing.count += 1
                    if (rank < existing.bestRank) {
                        existing.bestRank = rank
                        existing.topTitle = item.name
                        if (art.isNotBlank()) existing.artworkUrl = art
                    }
                    if (existing.artworkUrl.isBlank() && art.isNotBlank()) {
                        existing.artworkUrl = art
                    }
                    existing.genres.addAll(itemGenres)
                }
            }

            songsFeed.results.forEachIndexed { idx, item ->
                accumulate(item, idx + 1, weight = 1.2)
            }
            albumsFeed?.results?.forEachIndexed { idx, item ->
                accumulate(item, idx + 1, weight = 0.85)
            }

            val artists = artistMap.values
                .sortedWith(compareByDescending<ArtistAccumulator> { it.score }.thenBy { it.bestRank })
                .mapIndexed { index, acc ->
                    AppleTrendingArtist(
                        rank = index + 1,
                        id = acc.id,
                        name = acc.name,
                        artworkUrl = acc.artworkUrl,
                        topTitle = acc.topTitle,
                        chartCount = acc.count,
                        bestChartRank = acc.bestRank,
                        genres = acc.genres.take(2),
                        appleUrl = acc.appleUrl,
                    )
                }

            AppleTrendingData(
                countryCode = normalizedCountry,
                songs = songs,
                artists = artists,
                updated = songsFeed.updated,
            )
        }
    }
}
