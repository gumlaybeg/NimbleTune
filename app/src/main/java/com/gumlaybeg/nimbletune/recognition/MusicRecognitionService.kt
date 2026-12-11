package com.gumlaybeg.nimbletune.recognition

import com.gumlaybeg.lrclib.LrcLib
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Dns
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

enum class RecognitionSource {
    SHAZAM,
    LYRICS_AND_YTM,
    HUM_MELODY,
}

data class RecognizedTrack(
    val title: String,
    val artist: String,
    val album: String? = null,
    val coverUrl: String? = null,
    val lyricsSnippet: String? = null,
    val shazamUrl: String? = null,
    val source: RecognitionSource,
    val youtubeSong: SongItem? = null,
)

@Serializable
internal data class ShazamGeolocation(
    val altitude: Double = 300.0,
    val latitude: Double = 45.0,
    val longitude: Double = 2.0,
)

@Serializable
internal data class ShazamSignaturePayload(
    val uri: String,
    val samplems: Int,
)

@Serializable
internal data class ShazamDiscoveryRequest(
    val geolocation: ShazamGeolocation = ShazamGeolocation(),
    val signature: ShazamSignaturePayload,
    val timestamp: Long,
    val timezone: String,
    val context: Map<String, String> = emptyMap(),
)

@Singleton
class MusicRecognitionService @Inject constructor() {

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

    private val httpClient by lazy {
        HttpClient(OkHttp) {
            engine {
                config {
                    dns(ipv4FirstDns)
                    retryOnConnectionFailure(true)
                    connectTimeout(8, TimeUnit.SECONDS)
                    readTimeout(10, TimeUnit.SECONDS)
                    callTimeout(12, TimeUnit.SECONDS)
                    YouTube.proxy?.let { proxy(it) }
                }
            }
            install(ContentNegotiation) {
                json(json)
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 12_000
                connectTimeoutMillis = 8_000
            }
        }
    }

    suspend fun recognizeWithShazam(
        pcmSamples: ShortArray,
        sampleMs: Int,
    ): Result<RecognizedTrack?> = withContext(Dispatchers.IO) {
        runCatching {
            val signatureUri = ShazamSignatureGenerator.generateSignatureUri(pcmSamples)
            if (signatureUri == null) {
                DebugLogManager.logWarn("MusicRecognition", "Shazam signature generation returned null (sampleMs=$sampleMs)")
                return@runCatching null
            }

            val uuid1 = UUID.randomUUID().toString().uppercase(Locale.US)
            val uuid2 = UUID.randomUUID().toString().uppercase(Locale.US)
            val payload = ShazamDiscoveryRequest(
                geolocation = ShazamGeolocation(altitude = 300.0, latitude = 45.0, longitude = 2.0),
                signature = ShazamSignaturePayload(
                    uri = signatureUri,
                    samplems = sampleMs,
                ),
                timestamp = System.currentTimeMillis(),
                timezone = "Europe/Paris",
            )

            val endpoints = listOf(
                ShazamEndpoint(
                    url = "https://amp.shazam.com/discovery/v5/en-US/US/iphone/-/tag/$uuid1/$uuid2" +
                        "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&hubv5minorversion=v5.1&hidelb=true&video=v3",
                    platform = "IPHONE",
                    appVersion = "14.1.0",
                    userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1",
                ),
                ShazamEndpoint(
                    url = "https://amp.shazam.com/discovery/v5/en-US/US/android/-/tag/$uuid1/$uuid2" +
                        "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&hubv5minorversion=v5.1&hidelb=true&video=v3",
                    platform = "ANDROID",
                    appVersion = "14.23.0",
                    userAgent = "Dalvik/2.1.0 (Linux; U; Android 14; Pixel 8 Build/AP1A.240305.019.A1)",
                ),
            )

            var lastHttpError: String? = null
            var rootJson: JsonObject? = null

            for (ep in endpoints) {
                val httpResponse = try {
                    httpClient.post(ep.url) {
                        contentType(ContentType.Application.Json)
                        header(HttpHeaders.Accept, "application/json, text/plain, */*")
                        header(HttpHeaders.AcceptLanguage, "en-US,en;q=0.5")
                        header("X-Shazam-Platform", ep.platform)
                        header("X-Shazam-AppVersion", ep.appVersion)
                        header(HttpHeaders.UserAgent, ep.userAgent)
                        setBody(payload)
                    }
                } catch (e: Exception) {
                    lastHttpError = "${ep.platform}: ${e.localizedMessage ?: e.javaClass.simpleName}"
                    DebugLogManager.logWarn("MusicRecognition", "Shazam ${ep.platform} request error: $lastHttpError")
                    continue
                }

                val bodyText = httpResponse.body<String>()
                if (!httpResponse.status.isSuccess()) {
                    lastHttpError = "${ep.platform} HTTP ${httpResponse.status.value}: ${bodyText.take(200)}"
                    DebugLogManager.logWarn("MusicRecognition", "Shazam HTTP failure: $lastHttpError")
                    continue
                }

                val parsed = runCatching { json.parseToJsonElement(bodyText) as? JsonObject }.getOrNull()
                if (parsed == null) {
                    lastHttpError = "${ep.platform} invalid JSON response"
                    DebugLogManager.logWarn("MusicRecognition", lastHttpError)
                    continue
                }

                rootJson = parsed
                break
            }

            if (rootJson == null) {
                val msg = lastHttpError ?: "Shazam request failed"
                DebugLogManager.logError("MusicRecognition", msg)
                throw IllegalStateException(msg)
            }

            val trackObj = rootJson["track"] as? JsonObject
            if (trackObj == null) {
                val matchesArr = rootJson["matches"] as? JsonArray
                DebugLogManager.logInfo(
                    "MusicRecognition",
                    "Shazam response (${sampleMs}ms): no track object (matches=${matchesArr?.size ?: 0}, retryms=${rootJson["retryms"]?.jsonPrimitive?.contentOrNull})"
                )
                return@runCatching null
            }

            val title = trackObj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@runCatching null
            val artist = trackObj["subtitle"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val shazamUrl = trackObj["url"]?.jsonPrimitive?.contentOrNull

            val images = trackObj["images"] as? JsonObject
            val coverUrl = images?.get("coverarthq")?.jsonPrimitive?.contentOrNull
                ?: images?.get("coverart")?.jsonPrimitive?.contentOrNull

            var albumName: String? = null
            var lyricsSnippet: String? = null
            val sections = trackObj["sections"] as? JsonArray
            sections?.forEach { sectionEl ->
                val sec = sectionEl as? JsonObject ?: return@forEach
                when (sec["type"]?.jsonPrimitive?.contentOrNull) {
                    "SONG" -> {
                        val metadata = sec["metadata"] as? JsonArray
                        metadata?.forEach { metaEl ->
                            val metaObj = metaEl as? JsonObject ?: return@forEach
                            if (metaObj["title"]?.jsonPrimitive?.contentOrNull.equals("Album", ignoreCase = true)) {
                                albumName = metaObj["text"]?.jsonPrimitive?.contentOrNull
                            }
                        }
                    }
                    "LYRICS" -> {
                        val textArr = sec["text"] as? JsonArray
                        val lines = textArr?.mapNotNull { it.jsonPrimitive.contentOrNull }
                        if (!lines.isNullOrEmpty()) {
                            lyricsSnippet = lines.take(4).joinToString(" / ")
                        }
                    }
                }
            }

            DebugLogManager.logInfo("MusicRecognition", "Shazam matched: $title - $artist")
            val ytmSong = runCatching { resolveYouTubeSong("$title $artist") }.getOrNull()

            RecognizedTrack(
                title = title,
                artist = artist,
                album = albumName ?: ytmSong?.album?.name,
                coverUrl = coverUrl ?: ytmSong?.thumbnail,
                lyricsSnippet = lyricsSnippet,
                shazamUrl = shazamUrl,
                source = RecognitionSource.SHAZAM,
                youtubeSong = ytmSong,
            )
        }
    }

    suspend fun searchBySungLyrics(spokenQuery: String): Result<List<RecognizedTrack>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleaned = spokenQuery.trim()
                if (cleaned.isBlank()) return@runCatching emptyList()

                val queryWords = cleaned.lowercase(Locale.ROOT)
                    .split(Regex("[^\\p{L}\\p{Nd}']+"))
                    .filter { it.length >= 2 }
                    .distinct()

                coroutineScope {
                    val lrcDeferred = async {
                        LrcLib.searchByQuery(cleaned).getOrElse { emptyList() }
                    }
                    val ytmDeferred = async {
                        YouTube.search(cleaned, YouTube.SearchFilter.FILTER_SONG)
                            .getOrNull()?.items
                            ?.filterIsInstance<SongItem>()
                            ?.take(6)
                            ?: emptyList()
                    }

                    val lrcTracks = lrcDeferred.await()
                    val ytmSongs = ytmDeferred.await()

                    val scoredLrc = lrcTracks
                        .distinctBy { "${it.trackName.lowercase()}|${it.artistName.lowercase()}" }
                        .map { track ->
                            val lyricText = (track.plainLyrics ?: track.syncedLyrics ?: "").lowercase(Locale.ROOT)
                            val titleArtist = "${track.trackName} ${track.artistName}".lowercase(Locale.ROOT)
                            val phraseBonus = if (lyricText.contains(cleaned.lowercase(Locale.ROOT))) 10 else 0
                            val wordHits = queryWords.count { lyricText.contains(it) || titleArtist.contains(it) }
                            val snippet = extractSnippet(track.plainLyrics ?: track.syncedLyrics, queryWords)
                            Triple(track, phraseBonus + wordHits, snippet)
                        }
                        .sortedByDescending { it.second }
                        .take(5)

                    val resolvedLrc = scoredLrc.map { (track, _, snippet) ->
                        async {
                            val ytmSong = resolveYouTubeSong("${track.trackName} ${track.artistName}")
                            RecognizedTrack(
                                title = track.trackName,
                                artist = track.artistName,
                                album = ytmSong?.album?.name,
                                coverUrl = ytmSong?.thumbnail,
                                lyricsSnippet = snippet,
                                source = RecognitionSource.LYRICS_AND_YTM,
                                youtubeSong = ytmSong,
                            )
                        }
                    }.awaitAll()

                    val seen = HashSet<String>()
                    val combined = ArrayList<RecognizedTrack>(resolvedLrc.size + ytmSongs.size)

                    for (item in resolvedLrc) {
                        val key = "${item.title.lowercase()}|${item.artist.lowercase()}"
                        if (seen.add(key)) {
                            combined.add(item)
                        }
                    }

                    for (song in ytmSongs) {
                        val artistName = song.artists.joinToString(", ") { it.name }
                        val key = "${song.title.lowercase()}|${artistName.lowercase()}"
                        if (seen.add(key)) {
                            combined.add(
                                RecognizedTrack(
                                    title = song.title,
                                    artist = artistName,
                                    album = song.album?.name,
                                    coverUrl = song.thumbnail,
                                    source = RecognitionSource.LYRICS_AND_YTM,
                                    youtubeSong = song,
                                )
                            )
                        }
                    }

                    combined
                }
            }
        }

    suspend fun recognizeHummedMelody(
        pcmSamples: ShortArray,
        sampleRate: Int = 16000,
        hintQuery: String = "",
    ): Result<HumRecognitionResult> = withContext(Dispatchers.IO) {
        runCatching {
            val query = HumMelodyRecognizer.extractMelody(pcmSamples, sampleRate)
            val cleanedHint = hintQuery.trim()
            val dtwMatches = HumMelodyRecognizer.matchMelody(query, maxResults = 6)

            // Best-effort Musipedia Parsons contour search when DTW doesn't already have an ultra-confident match
            val topDtwScore = dtwMatches.firstOrNull()?.score ?: 0f
            val remoteMatches = if (query.parsons.length >= 6 && topDtwScore < 0.72f) {
                queryMusipediaContour(query.parsons)
            } else {
                emptyList()
            }

            val candidatePairs = LinkedHashMap<String, Pair<String, String>>()
            for (c in dtwMatches) {
                candidatePairs.putIfAbsent(
                    "${c.title.lowercase(Locale.ROOT)}|${c.artist.lowercase(Locale.ROOT)}",
                    c.title to c.artist
                )
            }
            for (c in remoteMatches) {
                candidatePairs.putIfAbsent(
                    "${c.first.lowercase(Locale.ROOT)}|${c.second.lowercase(Locale.ROOT)}",
                    c.first to c.second
                )
            }

            val resolvedCandidates = coroutineScope {
                val melodyDeferred = candidatePairs.values.take(5).map { (title, artist) ->
                    async {
                        val ytmSong = resolveYouTubeSong("$title $artist")
                        RecognizedTrack(
                            title = ytmSong?.title ?: title,
                            artist = ytmSong?.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() } ?: artist,
                            album = ytmSong?.album?.name,
                            coverUrl = ytmSong?.thumbnail,
                            lyricsSnippet = if (query.parsons.isNotBlank()) "Contour ${query.parsons}" else null,
                            source = RecognitionSource.HUM_MELODY,
                            youtubeSong = ytmSong,
                        )
                    }
                }
                val hintDeferred = if (cleanedHint.isNotBlank()) {
                    async { searchBySungLyrics(cleanedHint).getOrElse { emptyList() } }
                } else null

                val melodyTracks = melodyDeferred.awaitAll()
                val hintTracks = hintDeferred?.await().orEmpty()

                val seen = HashSet<String>()
                val merged = ArrayList<RecognizedTrack>(melodyTracks.size + hintTracks.size)

                // If user supplied an explicit hint, boost melody candidates matching the hint first
                if (cleanedHint.isNotBlank()) {
                    val hintWords = cleanedHint.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.length >= 2 }
                    val matchingMelody = melodyTracks.filter { track ->
                        val hay = "${track.title} ${track.artist}".lowercase(Locale.ROOT)
                        hintWords.any { hay.contains(it) }
                    }
                    for (t in matchingMelody + hintTracks + melodyTracks) {
                        val key = "${t.title.lowercase(Locale.ROOT)}|${t.artist.lowercase(Locale.ROOT)}"
                        if (seen.add(key)) merged.add(t)
                    }
                } else {
                    for (t in melodyTracks) {
                        val key = "${t.title.lowercase(Locale.ROOT)}|${t.artist.lowercase(Locale.ROOT)}"
                        if (seen.add(key)) merged.add(t)
                    }
                }

                merged
            }

            DebugLogManager.logInfo(
                "MusicRecognition",
                "Hum recognition: notes=${query.notes.size}, contour=${query.parsons}, dtwTop=$topDtwScore, matches=${resolvedCandidates.size}"
            )

            HumRecognitionResult(
                query = query,
                matches = resolvedCandidates,
            )
        }
    }

    private suspend fun queryMusipediaContour(parsonsContour: String): List<Pair<String, String>> {
        val cleanContour = parsonsContour.replace("*", "").filter { it == 'U' || it == 'D' || it == 'R' }
        if (cleanContour.length < 5) return emptyList()
        return withTimeoutOrNull(3500L) {
            runCatching {
                val encoded = URLEncoder.encode("*$cleanContour", "UTF-8")
                val url = "https://www.musipedia.org/result.php?sourceid=melody-url&text=$encoded&submit=Search"
                val html = httpClient.get(url) {
                    header(HttpHeaders.Accept, "text/html,application/xhtml+xml")
                    header(HttpHeaders.UserAgent, "Mozilla/5.0 (Android 14; Mobile) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36")
                }.body<String>()

                val regex = Regex("""<b>([^<]{2,80})</b>\s*(?:by|[-–])\s*([^<\n\r]{2,60})""", RegexOption.IGNORE_CASE)
                regex.findAll(html)
                    .mapNotNull { m ->
                        val title = m.groupValues[1].trim()
                        val artist = m.groupValues[2].trim().trimEnd('.', ',', ';')
                        if (title.isNotBlank() && artist.isNotBlank() && !title.contains("Musipedia", ignoreCase = true)) {
                            title to artist
                        } else null
                    }
                    .take(4)
                    .toList()
            }.getOrElse { emptyList() }
        }.orEmpty()
    }

    private suspend fun resolveYouTubeSong(query: String): SongItem? {
        return YouTube.search(query.trim(), YouTube.SearchFilter.FILTER_SONG)
            .getOrNull()?.items
            ?.filterIsInstance<SongItem>()
            ?.firstOrNull()
    }

    data class HumRecognitionResult(
        val query: HumMelodyQuery,
        val matches: List<RecognizedTrack>,
    )

    private fun extractSnippet(rawLyrics: String?, queryWords: List<String>): String? {
        if (rawLyrics.isNullOrBlank()) return null
        val lines = rawLyrics.lines()
            .map { it.replace(Regex("^\\[\\d{2}:\\d{2}\\.\\d{2,3}]\\s*"), "").trim() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return null
        val bestIdx = lines.indexOfFirst { line ->
            val lower = line.lowercase(Locale.ROOT)
            queryWords.any { lower.contains(it) }
        }.let { if (it >= 0) it else 0 }
        return lines.drop(bestIdx).take(2).joinToString(" / ")
    }

    private data class ShazamEndpoint(
        val url: String,
        val platform: String,
        val appVersion: String,
        val userAgent: String,
    )
}
