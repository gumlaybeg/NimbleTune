package com.gumlaybeg.nimbletune.utils

import com.gumlaybeg.nimbletune.models.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Rich song metadata aggregated from Apple Music (iTunes Search/Lookup API)
 * and YouTube Music's player description for the Details cascading menu.
 */
data class RichSongDetails(
    val releaseDate: String? = null,
    val artist: String? = null,
    val albumName: String? = null,
    val releaseType: String? = null,
    val trackCount: Int? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val genre: String? = null,
    val label: String? = null,
    val copyright: String? = null,
    val explicitness: String? = null,
    val composers: List<String> = emptyList(),
    val lyricists: List<String> = emptyList(),
    val producers: List<String> = emptyList(),
    val description: String? = null,
    val appleMusicUrl: String? = null,
    val sourceAppleMusic: Boolean = false,
    val sourceYouTubeMusic: Boolean = false,
)

object SongDetailsFetcher {
    private val json = Json { ignoreUnknownKeys = true }
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }
    private val cache = ConcurrentHashMap<String, RichSongDetails>()

    suspend fun fetch(metadata: MediaMetadata): RichSongDetails = withContext(Dispatchers.IO) {
        val cacheKey = metadata.id
        cache[cacheKey]?.let { return@withContext it }

        val artistName = metadata.artists.joinToString(", ") { it.name }.trim()
        val (appleInfo, ytInfo) = coroutineScope {
            val appleDeferred = async {
                runCatching { fetchAppleMusicInfo(metadata.title, artistName, metadata.album?.title, metadata.duration) }
                    .getOrNull()
            }
            val ytDeferred = async {
                if (!metadata.isLocal && YTPlayerUtils.isLikelyYouTubeVideoId(metadata.id)) {
                    runCatching { fetchYouTubeDescription(metadata.id) }.getOrNull()
                } else null
            }
            appleDeferred.await() to ytDeferred.await()
        }

        val parsedCredits = ytInfo?.description?.let(::parseYouTubeCredits)

        val merged = RichSongDetails(
            releaseDate = appleInfo?.releaseDate ?: parsedCredits?.releaseDate ?: metadata.getDateString(),
            artist = appleInfo?.artistName ?: artistName.takeIf { it.isNotBlank() },
            albumName = appleInfo?.collectionName ?: metadata.album?.title ?: parsedCredits?.albumName,
            releaseType = appleInfo?.releaseType,
            trackCount = appleInfo?.trackCount,
            trackNumber = appleInfo?.trackNumber,
            discNumber = appleInfo?.discNumber,
            genre = appleInfo?.genre,
            label = parsedCredits?.label,
            copyright = appleInfo?.copyright ?: parsedCredits?.copyright,
            explicitness = appleInfo?.explicitness,
            composers = parsedCredits?.composers.orEmpty(),
            lyricists = parsedCredits?.lyricists.orEmpty(),
            producers = parsedCredits?.producers.orEmpty(),
            description = ytInfo?.description?.trim()?.takeIf { it.isNotBlank() },
            appleMusicUrl = appleInfo?.trackViewUrl,
            sourceAppleMusic = appleInfo != null,
            sourceYouTubeMusic = !ytInfo?.description.isNullOrBlank(),
        )

        if (merged.sourceAppleMusic || merged.sourceYouTubeMusic) {
            cache[cacheKey] = merged
        }
        merged
    }

    private data class AppleInfo(
        val artistName: String?,
        val collectionName: String?,
        val releaseType: String?,
        val releaseDate: String?,
        val trackCount: Int?,
        val trackNumber: Int?,
        val discNumber: Int?,
        val genre: String?,
        val copyright: String?,
        val explicitness: String?,
        val trackViewUrl: String?,
    )

    private data class YouTubeInfo(
        val description: String?,
    )

    internal data class ParsedCredits(
        val releaseDate: String? = null,
        val albumName: String? = null,
        val label: String? = null,
        val copyright: String? = null,
        val composers: List<String> = emptyList(),
        val lyricists: List<String> = emptyList(),
        val producers: List<String> = emptyList(),
    )

    private fun fetchAppleMusicInfo(
        title: String,
        artist: String,
        albumHint: String?,
        durationSec: Int,
    ): AppleInfo? {
        val cleanTitle = stripTitleNoise(title)
        val term = listOf(cleanTitle, artist).filter { it.isNotBlank() }.joinToString(" ")
        if (term.isBlank()) return null

        val encoded = URLEncoder.encode(term, "UTF-8")
        val searchReq = Request.Builder()
            .url("https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=8")
            .header("User-Agent", "NimbleTune/1.0")
            .get()
            .build()

        val bestTrack = client.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val results = root["results"]?.jsonArray ?: return null
            pickBestTrack(results, cleanTitle, artist, albumHint, durationSec)
        } ?: return null

        val collectionId = bestTrack["collectionId"]?.jsonPrimitive?.longOrNull
        var copyright: String? = null
        var lookupTrackCount: Int? = null
        if (collectionId != null) {
            runCatching {
                val lookupReq = Request.Builder()
                    .url("https://itunes.apple.com/lookup?id=$collectionId&entity=album")
                    .header("User-Agent", "NimbleTune/1.0")
                    .get()
                    .build()
                client.newCall(lookupReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                        val first = root["results"]?.jsonArray?.firstOrNull()?.jsonObject
                        copyright = first?.get("copyright")?.jsonPrimitive?.contentOrNull?.trim()
                        lookupTrackCount = first?.get("trackCount")?.jsonPrimitive?.intOrNull
                    }
                }
            }
        }

        val rawCollectionName = bestTrack["collectionName"]?.jsonPrimitive?.contentOrNull?.trim()
        val trackCount = lookupTrackCount ?: bestTrack["trackCount"]?.jsonPrimitive?.intOrNull
        val releaseType = inferReleaseType(rawCollectionName, trackCount)
        val cleanCollectionName = rawCollectionName
            ?.replace(Regex("\\s*-\\s*(Single|EP)\\s*$", RegexOption.IGNORE_CASE), "")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        val rawDate = bestTrack["releaseDate"]?.jsonPrimitive?.contentOrNull
        val formattedDate = rawDate?.let(::formatIsoDate)
        val explicitRaw = bestTrack["trackExplicitness"]?.jsonPrimitive?.contentOrNull
        val explicitness = when {
            explicitRaw.equals("explicit", ignoreCase = true) -> "Explicit"
            explicitRaw.equals("cleaned", ignoreCase = true) -> "Clean"
            explicitRaw.equals("notExplicit", ignoreCase = true) -> "Not Explicit"
            else -> null
        }

        return AppleInfo(
            artistName = bestTrack["artistName"]?.jsonPrimitive?.contentOrNull?.trim(),
            collectionName = cleanCollectionName ?: rawCollectionName,
            releaseType = releaseType,
            releaseDate = formattedDate,
            trackCount = trackCount,
            trackNumber = bestTrack["trackNumber"]?.jsonPrimitive?.intOrNull,
            discNumber = bestTrack["discNumber"]?.jsonPrimitive?.intOrNull,
            genre = bestTrack["primaryGenreName"]?.jsonPrimitive?.contentOrNull?.trim(),
            copyright = copyright?.takeIf { it.isNotBlank() },
            explicitness = explicitness,
            trackViewUrl = bestTrack["trackViewUrl"]?.jsonPrimitive?.contentOrNull,
        )
    }

    private fun pickBestTrack(
        results: JsonArray,
        cleanTitle: String,
        artist: String,
        albumHint: String?,
        durationSec: Int,
    ): JsonObject? {
        val normTitle = normalizeForMatch(cleanTitle)
        val normArtist = normalizeForMatch(artist)
        val normAlbum = albumHint?.let(::normalizeForMatch).orEmpty()

        return results.mapNotNull { it as? JsonObject }.maxByOrNull { obj ->
            val trackName = normalizeForMatch(obj["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val artistName = normalizeForMatch(obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val albumName = normalizeForMatch(obj["collectionName"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val trackMillis = obj["trackTimeMillis"]?.jsonPrimitive?.longOrNull ?: 0L

            var score = 0
            if (trackName == normTitle) score += 50
            else if (trackName.contains(normTitle) || normTitle.contains(trackName)) score += 28
            if (normArtist.isNotBlank()) {
                if (artistName == normArtist) score += 40
                else if (artistName.contains(normArtist) || normArtist.contains(artistName)) score += 22
            }
            if (normAlbum.isNotBlank() && (albumName == normAlbum || albumName.contains(normAlbum))) {
                score += 18
            }
            if (durationSec > 0 && trackMillis > 0L) {
                val diffSec = kotlin.math.abs((trackMillis / 1000L) - durationSec)
                score += when {
                    diffSec <= 2 -> 20
                    diffSec <= 5 -> 12
                    diffSec <= 12 -> 5
                    else -> -10
                }
            }
            score
        }
    }

    private fun fetchYouTubeDescription(videoId: String): YouTubeInfo? {
        val payload = """
            {
              "context": {
                "client": {
                  "clientName": "WEB_REMIX",
                  "clientVersion": "1.20241201.01.00",
                  "hl": "en",
                  "gl": "US"
                }
              },
              "videoId": "$videoId"
            }
        """.trimIndent()
        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/player?prettyPrint=false")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .header("Origin", "https://music.youtube.com")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            val videoDetails = root["videoDetails"]?.jsonObject ?: return null
            val desc = videoDetails["shortDescription"]?.jsonPrimitive?.contentOrNull
            if (desc.isNullOrBlank()) null else YouTubeInfo(description = desc)
        }
    }

    internal fun parseYouTubeCredits(description: String): ParsedCredits {
        val lines = description.lines().map { it.trim() }.filter { it.isNotBlank() }
        val composers = mutableListOf<String>()
        val lyricists = mutableListOf<String>()
        val producers = mutableListOf<String>()
        var releaseDate: String? = null
        var label: String? = null
        var copyright: String? = null
        var albumName: String? = null

        lines.forEachIndexed { idx, line ->
            when {
                line.startsWith("Provided to YouTube by", ignoreCase = true) -> {
                    label = line.substringAfter("by", "").trim().takeIf { it.isNotBlank() }
                }
                line.startsWith("℗") || line.startsWith("©") -> {
                    if (copyright == null) copyright = line
                }
                line.startsWith("Released on:", ignoreCase = true) -> {
                    val raw = line.substringAfter(":").trim()
                    releaseDate = formatIsoDate(raw) ?: raw
                }
                line.startsWith("Composer:", ignoreCase = true) ||
                    line.startsWith("Composer & Lyricist:", ignoreCase = true) ||
                    line.startsWith("Writer:", ignoreCase = true) -> {
                    composers += line.substringAfter(":").trim()
                }
                line.startsWith("Lyricist:", ignoreCase = true) -> {
                    lyricists += line.substringAfter(":").trim()
                }
                line.startsWith("Producer:", ignoreCase = true) -> {
                    producers += line.substringAfter(":").trim()
                }
                line.startsWith("Auto-generated by YouTube", ignoreCase = true) -> Unit
                idx == 2 && line.contains("·") -> {
                    val parts = line.split("·").map { it.trim() }.filter { it.isNotBlank() }
                    if (parts.size >= 3) {
                        albumName = parts[2]
                    }
                }
            }
        }

        // Standard YouTube Music auto-generated art track layout: line 0=label, 1="Title · Artist", 2=Album
        if (albumName == null && lines.size >= 3 && lines[0].startsWith("Provided to YouTube by", ignoreCase = true)) {
            val candidate = lines[2]
            if (!candidate.startsWith("℗") && !candidate.startsWith("©") &&
                !candidate.contains(":") && candidate.length in 1..120
            ) {
                albumName = candidate
            }
        }

        return ParsedCredits(
            releaseDate = releaseDate,
            albumName = albumName,
            label = label,
            copyright = copyright,
            composers = composers.filter { it.isNotBlank() }.distinct(),
            lyricists = lyricists.filter { it.isNotBlank() }.distinct(),
            producers = producers.filter { it.isNotBlank() }.distinct(),
        )
    }

    internal fun inferReleaseType(collectionName: String?, trackCount: Int?): String? {
        val name = collectionName.orEmpty()
        return when {
            name.endsWith("- Single", ignoreCase = true) || name.endsWith("(Single)", ignoreCase = true) -> "Single"
            name.endsWith("- EP", ignoreCase = true) || name.endsWith("(EP)", ignoreCase = true) -> "EP"
            trackCount == 1 -> "Single"
            trackCount in 2..6 -> "EP"
            trackCount != null && trackCount > 6 -> "Album"
            name.isNotBlank() -> "Album"
            else -> null
        }
    }

    private fun stripTitleNoise(title: String): String =
        title
            .replace(Regex("\\s*\\((official|music video|lyric video|audio|visualizer|remaster(ed)?\\s*\\d*)\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[(official|music video|lyric video|audio|visualizer|hd|4k)\\]", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun normalizeForMatch(raw: String): String =
        raw.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun formatIsoDate(raw: String): String? {
        val datePart = raw.substringBefore('T').trim()
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
            val parsed = parser.parse(datePart) ?: return null
            formatter.format(parsed)
        }.getOrNull()
    }
}
