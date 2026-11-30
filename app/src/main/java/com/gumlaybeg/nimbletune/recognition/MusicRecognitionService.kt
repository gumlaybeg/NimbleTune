package com.gumlaybeg.nimbletune.recognition

import com.gumlaybeg.lrclib.LrcLib
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class RecognitionSource {
    SHAZAM,
    LYRICS_AND_YTM,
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
private data class ShazamDiscoveryRequest(
    val timezone: String,
    val signature: ShazamSignaturePayload,
    val timestamp: Long,
    val context: Map<String, String> = emptyMap(),
    val geolocation: Map<String, String> = emptyMap(),
)

@Serializable
private data class ShazamSignaturePayload(
    val uri: String,
    val samplems: Int,
)

@Singleton
class MusicRecognitionService @Inject constructor() {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient by lazy {
        HttpClient(OkHttp) {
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
                ?: return@runCatching null

            val locale = Locale.getDefault()
            val lang = locale.language.ifBlank { "en" }
            val country = locale.country.ifBlank { "US" }
            val uuid1 = UUID.randomUUID().toString().uppercase(Locale.US)
            val uuid2 = UUID.randomUUID().toString().uppercase(Locale.US)

            val url =
                "https://amp.shazam.com/discovery/v5/$lang/$country/android/-/tag/$uuid1/$uuid2" +
                    "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&hidelb=true&video=v3"

            val payload = ShazamDiscoveryRequest(
                timezone = TimeZone.getDefault().id,
                signature = ShazamSignaturePayload(
                    uri = signatureUri,
                    samplems = sampleMs,
                ),
                timestamp = System.currentTimeMillis(),
            )

            val responseText = httpClient.post(url) {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.AcceptLanguage, "$lang-$country")
                header(
                    HttpHeaders.UserAgent,
                    "Dalvik/2.1.0 (Linux; U; Android 14; Pixel 8 Build/AP1A.240305.019.A1)"
                )
                setBody(payload)
            }.body<String>()

            val root = json.parseToJsonElement(responseText).jsonObject
            val trackObj = root["track"] as? JsonObject ?: return@runCatching null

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

            val ytmSong = resolveYouTubeSong("$title $artist")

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

    private suspend fun resolveYouTubeSong(query: String): SongItem? {
        return YouTube.search(query.trim(), YouTube.SearchFilter.FILTER_SONG)
            .getOrNull()?.items
            ?.filterIsInstance<SongItem>()
            ?.firstOrNull()
    }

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
}
