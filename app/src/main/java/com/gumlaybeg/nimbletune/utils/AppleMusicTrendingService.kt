package com.gumlaybeg.nimbletune.utils

import com.music.innertube.YouTube
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.InetAddress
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

data class AppleNewReleaseItem(
    val id: String,
    val title: String,
    val artistName: String,
    val eyebrow: String,
    val blurb: String,
    val artworkUrl: String,
    val releaseDate: String?,
    val genre: String?,
    val isExplicit: Boolean,
    val appleUrl: String?,
    val coverArtworkUrl: String? = artworkUrl,
    val kind: String = "album",
    val isEditorial: Boolean = false,
)

enum class TrendingDataSource {
    APPLE_MUSIC,
    ITUNES,
}

data class AppleTrendingData(
    val countryCode: String,
    val songs: List<AppleTrendingSong>,
    val artists: List<AppleTrendingArtist>,
    val updated: String?,
    val source: TrendingDataSource = TrendingDataSource.APPLE_MUSIC,
    val limit: Int = 50,
)

data class TrendingCountryOption(
    val code: String,
    val label: String,
)

object AppleMusicTrendingService {
    val supportedCountries = listOf(
        TrendingCountryOption("ar", "Argentina"),
        TrendingCountryOption("au", "Australia"),
        TrendingCountryOption("at", "Austria"),
        TrendingCountryOption("be", "Belgium"),
        TrendingCountryOption("br", "Brazil"),
        TrendingCountryOption("bg", "Bulgaria"),
        TrendingCountryOption("ca", "Canada"),
        TrendingCountryOption("cl", "Chile"),
        TrendingCountryOption("co", "Colombia"),
        TrendingCountryOption("cr", "Costa Rica"),
        TrendingCountryOption("hr", "Croatia"),
        TrendingCountryOption("cz", "Czech Republic"),
        TrendingCountryOption("dk", "Denmark"),
        TrendingCountryOption("ec", "Ecuador"),
        TrendingCountryOption("eg", "Egypt"),
        TrendingCountryOption("fi", "Finland"),
        TrendingCountryOption("fr", "France"),
        TrendingCountryOption("de", "Germany"),
        TrendingCountryOption("gr", "Greece"),
        TrendingCountryOption("hk", "Hong Kong"),
        TrendingCountryOption("hu", "Hungary"),
        TrendingCountryOption("in", "India"),
        TrendingCountryOption("id", "Indonesia"),
        TrendingCountryOption("ie", "Ireland"),
        TrendingCountryOption("il", "Israel"),
        TrendingCountryOption("it", "Italy"),
        TrendingCountryOption("jp", "Japan"),
        TrendingCountryOption("ke", "Kenya"),
        TrendingCountryOption("my", "Malaysia"),
        TrendingCountryOption("mx", "Mexico"),
        TrendingCountryOption("nl", "Netherlands"),
        TrendingCountryOption("nz", "New Zealand"),
        TrendingCountryOption("ng", "Nigeria"),
        TrendingCountryOption("no", "Norway"),
        TrendingCountryOption("pe", "Peru"),
        TrendingCountryOption("ph", "Philippines"),
        TrendingCountryOption("pl", "Poland"),
        TrendingCountryOption("pt", "Portugal"),
        TrendingCountryOption("ro", "Romania"),
        TrendingCountryOption("sa", "Saudi Arabia"),
        TrendingCountryOption("sg", "Singapore"),
        TrendingCountryOption("za", "South Africa"),
        TrendingCountryOption("kr", "South Korea"),
        TrendingCountryOption("es", "Spain"),
        TrendingCountryOption("se", "Sweden"),
        TrendingCountryOption("ch", "Switzerland"),
        TrendingCountryOption("tw", "Taiwan"),
        TrendingCountryOption("th", "Thailand"),
        TrendingCountryOption("tr", "Turkey"),
        TrendingCountryOption("ua", "Ukraine"),
        TrendingCountryOption("ae", "United Arab Emirates"),
        TrendingCountryOption("gb", "United Kingdom"),
        TrendingCountryOption("us", "United States"),
        TrendingCountryOption("vn", "Vietnam"),
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val ipv4FirstDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val addresses = Dns.SYSTEM.lookup(hostname)
            val ipv4 = addresses.filterIsInstance<Inet4Address>()
            val others = addresses.filterNot { it is Inet4Address }
            return (ipv4 + others).ifEmpty { addresses }
        }
    }

    private val baseClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .retryOnConnectionFailure(true)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun currentClient(): OkHttpClient {
        val currentProxy = YouTube.proxy
        return if (currentProxy == null) {
            baseClient
        } else {
            baseClient.newBuilder().proxy(currentProxy).build()
        }
    }

    @Serializable
    private data class AppleRssEnvelope(
        val feed: AppleRssFeed? = null,
    )

    @Serializable
    internal data class AppleRssFeed(
        val title: String? = null,
        val country: String? = null,
        val updated: String? = null,
        val results: List<AppleRssItem> = emptyList(),
    )

    @Serializable
    internal data class AppleRssItem(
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
    internal data class AppleRssGenre(
        @SerialName("genreId") val genreId: String? = null,
        val name: String = "",
    )

    private fun resizeArtwork(url: String?, size: Int = 600): String {
        if (url.isNullOrBlank()) return ""
        return url
            .replace(Regex("""\d+x\d+bb\."""), "${size}x${size}bb.")
            .replace(Regex("""\d+x\d+\."""), "${size}x${size}.")
    }

    private fun fetchRawBody(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Android; Mobile) NimbleTune/1.0")
            .build()
        currentClient().newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Apple Music charts HTTP ${response.code}")
            }
            return response.body?.string() ?: throw IllegalStateException("Empty Apple Music response")
        }
    }

    internal fun parseMarketingToolsFeed(body: String): AppleRssFeed {
        return json.decodeFromString<AppleRssEnvelope>(body).feed
            ?: throw IllegalStateException("Missing feed payload")
    }

    internal fun parseItunesRssFeed(body: String): AppleRssFeed {
        val root = json.parseToJsonElement(body).jsonObject
        val feedObj = root["feed"]?.jsonObject
            ?: throw IllegalStateException("Missing iTunes RSS feed payload")
        val updated = feedObj["updated"]?.jsonObject?.get("label")?.jsonPrimitive?.contentOrNull
        val rawEntries = when (val entryEl = feedObj["entry"]) {
            is JsonArray -> entryEl
            is JsonObject -> JsonArray(listOf(entryEl))
            else -> JsonArray(emptyList())
        }

        val items = rawEntries.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val name = obj["im:name"]?.jsonObject?.get("label")?.jsonPrimitive?.contentOrNull?.trim()
                ?: return@mapNotNull null
            if (name.isBlank()) return@mapNotNull null

            val idAttrs = obj["id"]?.jsonObject?.get("attributes") as? JsonObject
            val id = idAttrs?.get("im:id")?.jsonPrimitive?.contentOrNull
                ?: obj["id"]?.jsonObject?.get("label")?.jsonPrimitive?.contentOrNull
                ?: ""

            val artistObj = obj["im:artist"] as? JsonObject
            val artistName = artistObj?.get("label")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val artistUrl = (artistObj?.get("attributes") as? JsonObject)
                ?.get("href")?.jsonPrimitive?.contentOrNull
            val artistId = artistUrl?.let { href ->
                Regex("""/artist/[^/]+/(\d+)""").find(href)?.groupValues?.getOrNull(1)
            }

            val images = obj["im:image"] as? JsonArray
            val bestArtwork = images?.lastOrNull()?.let { imgEl ->
                (imgEl as? JsonObject)?.get("label")?.jsonPrimitive?.contentOrNull
            }

            val releaseDate = obj["im:releaseDate"]?.jsonObject?.get("label")?.jsonPrimitive?.contentOrNull
                ?.substringBefore('T')

            val categoryAttrs = obj["category"]?.jsonObject?.get("attributes") as? JsonObject
            val genreName = categoryAttrs?.get("label")?.jsonPrimitive?.contentOrNull
                ?: categoryAttrs?.get("term")?.jsonPrimitive?.contentOrNull
            val genreId = categoryAttrs?.get("im:id")?.jsonPrimitive?.contentOrNull
            val genres = if (!genreName.isNullOrBlank()) {
                listOf(AppleRssGenre(genreId = genreId, name = genreName))
            } else {
                emptyList()
            }

            val contentRating = (obj["im:contentType"] as? JsonObject)
                ?.get("im:contentType")?.jsonObject
                ?.get("attributes")?.jsonObject
                ?.get("term")?.jsonPrimitive?.contentOrNull

            val appleUrl = extractAlternateLink(obj["link"])
                ?: obj["id"]?.jsonObject?.get("label")?.jsonPrimitive?.contentOrNull

            AppleRssItem(
                id = id,
                name = name,
                artistName = artistName,
                artistId = artistId,
                artistUrl = artistUrl,
                artworkUrl100 = bestArtwork,
                releaseDate = releaseDate,
                contentAdvisoryRating = contentRating,
                url = appleUrl,
                genres = genres,
            )
        }

        return AppleRssFeed(updated = updated, results = items)
    }

    private fun extractAlternateLink(linkEl: JsonElement?): String? {
        return when (linkEl) {
            is JsonArray -> linkEl.firstNotNullOfOrNull { item ->
                val attrs = (item as? JsonObject)?.get("attributes") as? JsonObject ?: return@firstNotNullOfOrNull null
                val rel = attrs["rel"]?.jsonPrimitive?.contentOrNull
                if (rel == null || rel == "alternate") attrs["href"]?.jsonPrimitive?.contentOrNull else null
            }
            is JsonObject -> (linkEl["attributes"] as? JsonObject)?.get("href")?.jsonPrimitive?.contentOrNull
            else -> null
        }
    }

    private fun fetchMarketingToolsFeed(url: String): AppleRssFeed =
        parseMarketingToolsFeed(fetchRawBody(url))

    private fun fetchItunesFeed(url: String): AppleRssFeed =
        parseItunesRssFeed(fetchRawBody(url))

    internal fun buildTrendingData(
        countryCode: String,
        songsFeed: AppleRssFeed,
        albumsFeed: AppleRssFeed?,
        source: TrendingDataSource = TrendingDataSource.APPLE_MUSIC,
        limit: Int = 50,
    ): AppleTrendingData {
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
            val maxScoreRank = maxOf(50, songsFeed.results.size, albumsFeed?.results?.size ?: 0) + 5
            val points = ((maxScoreRank - rank).coerceAtLeast(1)) * weight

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

        return AppleTrendingData(
            countryCode = countryCode,
            songs = songs,
            artists = artists,
            updated = songsFeed.updated,
            source = source,
            limit = limit,
        )
    }

    suspend fun fetchTrending(countryCode: String, limit: Int = 50): AppleTrendingData = withContext(Dispatchers.IO) {
        val normalizedCountry = countryCode.lowercase().ifBlank { "us" }
        val appleLimit = limit.coerceIn(1, 100)
        val appleAlbumsLimit = (appleLimit / 2).coerceIn(25, 50)
        val itunesLimit = limit.coerceIn(1, 200)
        val itunesAlbumsLimit = (itunesLimit / 2).coerceIn(25, 100)

        val marketingSongsUrl = "https://rss.marketingtools.apple.com/api/v2/$normalizedCountry/music/most-played/$appleLimit/songs.json"
        val marketingAlbumsUrl = "https://rss.marketingtools.apple.com/api/v2/$normalizedCountry/music/most-played/$appleAlbumsLimit/albums.json"
        val itunesSongsUrl = "https://itunes.apple.com/$normalizedCountry/rss/topsongs/limit=$itunesLimit/json"
        val itunesAlbumsUrl = "https://itunes.apple.com/$normalizedCountry/rss/topalbums/limit=$itunesAlbumsLimit/json"

        val primaryResult = runCatching {
            coroutineScope {
                val songsDeferred = async {
                    fetchMarketingToolsFeed(marketingSongsUrl).also {
                        if (it.results.isEmpty()) error("Empty marketing tools songs feed")
                    }
                }
                val albumsDeferred = async {
                    withTimeoutOrNull(6_000L) {
                        runCatching { fetchMarketingToolsFeed(marketingAlbumsUrl) }.getOrNull()
                    }
                }
                Triple(songsDeferred.await(), albumsDeferred.await(), TrendingDataSource.APPLE_MUSIC)
            }
        }

        val (songsFeed, albumsFeed, source) = primaryResult.getOrElse { primaryErr ->
            if (primaryErr is CancellationException) throw primaryErr
            DebugLogManager.logWarn("AppleTrending", "Primary chart feed failed for $normalizedCountry (${primaryErr.message}); using iTunes RSS fallback")
            coroutineScope {
                val itunesSongsDeferred = async { fetchItunesFeed(itunesSongsUrl) }
                val itunesAlbumsDeferred = async {
                    withTimeoutOrNull(6_000L) {
                        runCatching { fetchItunesFeed(itunesAlbumsUrl) }.getOrNull()
                    }
                }
                Triple(itunesSongsDeferred.await(), itunesAlbumsDeferred.await(), TrendingDataSource.ITUNES)
            }
        }

        val effectiveLimit = if (source == TrendingDataSource.APPLE_MUSIC) appleLimit else itunesLimit
        buildTrendingData(normalizedCountry, songsFeed, albumsFeed, source = source, limit = effectiveLimit)
    }

    internal fun buildNewReleases(
        albumsFeed: AppleRssFeed,
        limit: Int = 18,
    ): List<AppleNewReleaseItem> {
        val seenKeys = mutableSetOf<String>()
        val today = runCatching { java.time.LocalDate.now() }.getOrNull()
        val displayFormatter = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US)

        val candidates = albumsFeed.results
            .mapNotNull { item ->
                val title = item.name.trim()
                val artist = item.artistName.trim()
                if (title.isBlank() || artist.isBlank()) return@mapNotNull null
                val dedupeKey = "${title.lowercase()}|${artist.lowercase()}"
                if (!seenKeys.add(dedupeKey)) return@mapNotNull null

                val parsedDate = item.releaseDate?.take(10)?.let { raw ->
                    runCatching { java.time.LocalDate.parse(raw) }.getOrNull()
                }
                val primaryGenre = item.genres
                    .map { it.name.trim() }
                    .firstOrNull { it.isNotBlank() && !it.equals("Music", ignoreCase = true) }

                val isSingle = title.contains(" - Single", ignoreCase = true) ||
                    title.contains("(Single)", ignoreCase = true)
                val isEp = title.contains(" - EP", ignoreCase = true) ||
                    title.contains("(EP)", ignoreCase = true)

                val releaseType = when {
                    isSingle -> "Single"
                    isEp -> "EP"
                    else -> "Album"
                }

                val eyebrow = when {
                    isSingle -> "NEW SINGLE"
                    isEp -> "NEW EP"
                    !primaryGenre.isNullOrBlank() -> "NEW ${primaryGenre.uppercase()}"
                    else -> "NEW ALBUM"
                }

                val formattedDate = parsedDate?.format(displayFormatter)
                    ?: item.releaseDate?.take(4)?.takeIf { it.length == 4 }

                val blurb = buildString {
                    if (!formattedDate.isNullOrBlank()) {
                        append(formattedDate)
                    } else {
                        append("Out now")
                    }
                    append(" \u00B7 ")
                    append(releaseType)
                    if (!primaryGenre.isNullOrBlank()) {
                        append(" \u00B7 ")
                        append(primaryGenre)
                    }
                }

                val art = resizeArtwork(item.artworkUrl100, 1000)
                if (art.isBlank()) return@mapNotNull null

                val ageDays = if (today != null && parsedDate != null) {
                    java.time.temporal.ChronoUnit.DAYS.between(parsedDate, today)
                } else {
                    null
                }

                Pair(
                    ageDays,
                    AppleNewReleaseItem(
                        id = item.id.ifBlank { dedupeKey },
                        title = title
                            .replace(Regex("""\s*-\s*Single$""", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("""\s*-\s*EP$""", RegexOption.IGNORE_CASE), "")
                            .trim()
                            .ifBlank { title },
                        artistName = artist,
                        eyebrow = eyebrow,
                        blurb = blurb,
                        artworkUrl = art,
                        releaseDate = item.releaseDate,
                        genre = primaryGenre,
                        isExplicit = item.contentAdvisoryRating.equals("Explicit", ignoreCase = true),
                        appleUrl = item.url,
                    ),
                )
            }
            .sortedByDescending { it.second.releaseDate.orEmpty() }

        // Keep strictly recent releases first (last 120 days), widening only if a storefront is sparse.
        val recent120 = candidates.filter { (age, _) -> age != null && age in -30..120 }
        if (recent120.size >= 4) {
            return recent120.map { it.second }.take(limit)
        }
        val recent180 = candidates.filter { (age, _) -> age != null && age in -30..180 }
        if (recent180.size >= 4) {
            return recent180.map { it.second }.take(limit)
        }
        val recent365 = candidates.filter { (age, _) -> age != null && age in -30..365 }
        if (recent365.isNotEmpty()) {
            return recent365.map { it.second }.take(limit)
        }
        return candidates.map { it.second }.take(limit)
    }

    private val editorialNewCache =
        java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<AppleNewReleaseItem>>>()
    private val editorialNewCacheTtlMs = 15L * 60L * 1000L

    private fun resolveEditorialArtworkUrl(
        templateUrl: String?,
        width: Int,
        height: Int,
        crop: String,
    ): String {
        if (templateUrl.isNullOrBlank()) return ""
        return templateUrl
            .replace("{w}", width.toString())
            .replace("{h}", height.toString())
            .replace("{c}", crop)
            .replace("{f}", "jpg")
    }

    private fun extractSerializedServerData(html: String): String? {
        val marker = "id=\"serialized-server-data\""
        val markerIdx = html.indexOf(marker, ignoreCase = true)
        if (markerIdx == -1) return null
        val openEnd = html.indexOf('>', startIndex = markerIdx)
        if (openEnd == -1) return null
        val closeStart = html.indexOf("</script>", startIndex = openEnd + 1, ignoreCase = true)
        if (closeStart == -1) return null
        return html.substring(openEnd + 1, closeStart).trim().takeIf { it.isNotEmpty() }
    }

    internal fun parseEditorialNewReleases(html: String, limit: Int = 18): List<AppleNewReleaseItem> {
        val rawJson = extractSerializedServerData(html) ?: return emptyList()
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return emptyList()
        val pageData = root["data"]
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get("data")
            ?.jsonObject
            ?: return emptyList()
        val sections = pageData["sections"]?.jsonArray ?: return emptyList()
        val heroSection = sections.firstOrNull { elem ->
            val obj = elem as? JsonObject ?: return@firstOrNull false
            obj["itemKind"]?.jsonPrimitive?.contentOrNull == "flowcaseLockup"
        }?.jsonObject ?: return emptyList()
        val items = heroSection["items"]?.jsonArray ?: return emptyList()

        val seenKeys = mutableSetOf<String>()
        return items.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isBlank()) return@mapNotNull null
            val subtitle = obj["subtitle"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val heading = obj["heading"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "FEATURED" }
            val description = obj["description"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

            val descriptor = obj["contentDescriptor"] as? JsonObject
            val kind = descriptor?.get("kind")?.jsonPrimitive?.contentOrNull?.lowercase()?.ifBlank { "album" } ?: "album"
            val identifiers = descriptor?.get("identifiers") as? JsonObject
            val adamId = identifiers?.get("storeAdamID")?.jsonPrimitive?.contentOrNull?.trim()
            val appleUrl = descriptor?.get("url")?.jsonPrimitive?.contentOrNull

            val artworkObj = obj["artwork"] as? JsonObject
            val artworkDict = artworkObj?.get("dictionary") as? JsonObject
            val rawHeroUrl = artworkDict?.get("url")?.jsonPrimitive?.contentOrNull
            val cropStyle = artworkObj?.get("cropStyle")?.jsonPrimitive?.contentOrNull?.ifBlank { "sr" } ?: "sr"
            val heroUrl = resolveEditorialArtworkUrl(rawHeroUrl, width = 1280, height = 720, crop = cropStyle)
            if (heroUrl.isBlank()) return@mapNotNull null

            val coverDict = (obj["coverArtwork"] as? JsonObject)?.get("dictionary") as? JsonObject
            val rawCoverUrl = coverDict?.get("url")?.jsonPrimitive?.contentOrNull
            val coverUrl = resolveEditorialArtworkUrl(rawCoverUrl, width = 320, height = 320, crop = "bb")
                .takeIf { it.isNotBlank() }

            val dedupeKey = adamId?.ifBlank { null } ?: "${title.lowercase()}|${subtitle.lowercase()}"
            if (!seenKeys.add(dedupeKey)) return@mapNotNull null

            AppleNewReleaseItem(
                id = dedupeKey,
                title = title,
                artistName = subtitle,
                eyebrow = heading.uppercase(),
                blurb = description,
                artworkUrl = heroUrl,
                releaseDate = null,
                genre = null,
                isExplicit = false,
                appleUrl = appleUrl,
                coverArtworkUrl = coverUrl,
                kind = kind,
                isEditorial = true,
            )
        }.take(limit)
    }

    private suspend fun fetchEditorialNewReleases(normalizedCountry: String, limit: Int): List<AppleNewReleaseItem> {
        val now = System.currentTimeMillis()
        editorialNewCache[normalizedCountry]?.let { (cachedAt, cachedItems) ->
            if (now - cachedAt < editorialNewCacheTtlMs && cachedItems.isNotEmpty()) {
                return cachedItems.take(limit)
            }
        }

        val url = "https://music.apple.com/$normalizedCountry/new"
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
            )
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()

        val client = currentClient().newBuilder()
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build()

        val html = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Apple Music New page HTTP ${response.code}")
            }
            response.body?.string().orEmpty()
        }
        val parsed = parseEditorialNewReleases(html, limit = limit)
        if (parsed.isNotEmpty()) {
            editorialNewCache[normalizedCountry] = now to parsed
        }
        return parsed
    }

    suspend fun fetchNewReleases(countryCode: String, limit: Int = 18): List<AppleNewReleaseItem> =
        withContext(Dispatchers.IO) {
            val normalizedCountry = countryCode.lowercase().ifBlank { "us" }

            // Primary: real Apple Music editorial "New" tab hero feed (same data as music.apple.com/{country}/new).
            val editorial = runCatching {
                fetchEditorialNewReleases(normalizedCountry, limit = limit)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                DebugLogManager.logWarn(
                    "AppleTrending",
                    "Editorial New feed failed for $normalizedCountry (${err.message}); falling back to RSS",
                )
            }.getOrNull()
            if (!editorial.isNullOrEmpty()) {
                return@withContext editorial
            }

            // Fallback: merge Apple's public newreleases and most-played album RSS feeds.
            val marketingAlbumsUrl = "https://rss.marketingtools.apple.com/api/v2/$normalizedCountry/music/most-played/25/albums.json"
            val itunesNewReleasesUrl = "https://itunes.apple.com/$normalizedCountry/rss/newreleases/limit=25/json"
            val itunesTopAlbumsUrl = "https://itunes.apple.com/$normalizedCountry/rss/topalbums/limit=25/json"

            val (newReleasesFeed, marketingFeed) = coroutineScope {
                val nr = async {
                    withTimeoutOrNull(7_000L) {
                        runCatching { fetchItunesFeed(itunesNewReleasesUrl) }.getOrNull()
                    }
                }
                val mp = async {
                    withTimeoutOrNull(7_000L) {
                        runCatching { fetchMarketingToolsFeed(marketingAlbumsUrl) }.getOrNull()
                    }
                }
                nr.await() to mp.await()
            }

            val combinedResults = buildList {
                newReleasesFeed?.results?.let(::addAll)
                marketingFeed?.results?.let(::addAll)
            }
            if (combinedResults.isNotEmpty()) {
                val built = buildNewReleases(AppleRssFeed(results = combinedResults), limit = limit)
                if (built.isNotEmpty()) return@withContext built
            }

            val fallbackFeed = runCatching { fetchItunesFeed(itunesTopAlbumsUrl) }.getOrNull()
            if (fallbackFeed != null) {
                buildNewReleases(fallbackFeed, limit = limit)
            } else {
                emptyList()
            }
        }
}
