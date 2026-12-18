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

                val normalizedPhrase = normalizeLyricText(cleaned)
                if (normalizedPhrase.isBlank()) return@runCatching emptyList()

                val allWords = normalizedPhrase.split(' ').filter { it.isNotBlank() }
                val contentWords = allWords
                    .filter { it.length >= 3 && it !in LYRIC_STOP_WORDS }
                    .distinct()
                val matchWords = contentWords.ifEmpty { allWords.filter { it.length >= 2 }.distinct() }
                val keywordQuery = contentWords
                    .sortedByDescending { it.length }
                    .take(3)
                    .joinToString(" ")
                    .ifBlank { normalizedPhrase }
                val topKeyword = contentWords
                    .sortedByDescending { it.length }
                    .firstOrNull()

                val trigrams = buildNGrams(allWords, 3)
                val bigrams = buildNGrams(allWords, 2)

                coroutineScope {
                    val lrcFullDeferred = async {
                        LrcLib.searchByQuery(cleaned).getOrElse { emptyList() }
                    }
                    val lrcKeywordDeferred = if (keywordQuery != normalizedPhrase) {
                        async { LrcLib.searchByQuery(keywordQuery).getOrElse { emptyList() } }
                    } else null
                    val lrcTopWordDeferred = if (topKeyword != null && topKeyword.length >= 4 && topKeyword != keywordQuery) {
                        async { LrcLib.searchByQuery(topKeyword).getOrElse { emptyList() } }
                    } else null
                    val ytmExactDeferred = async {
                        YouTube.search(cleaned, YouTube.SearchFilter.FILTER_SONG)
                            .getOrNull()?.items
                            ?.filterIsInstance<SongItem>()
                            ?.take(8)
                            ?: emptyList()
                    }
                    val ytmLyricsDeferred = async {
                        YouTube.search("$normalizedPhrase lyrics", YouTube.SearchFilter.FILTER_SONG)
                            .getOrNull()?.items
                            ?.filterIsInstance<SongItem>()
                            ?.take(8)
                            ?: emptyList()
                    }

                    val lrcPool = buildList {
                        addAll(lrcFullDeferred.await())
                        addAll(lrcKeywordDeferred?.await().orEmpty())
                        addAll(lrcTopWordDeferred?.await().orEmpty())
                    }.distinctBy { candidateKey(it.trackName, it.artistName) }

                    val ytmPool = buildList {
                        addAll(ytmExactDeferred.await())
                        addAll(ytmLyricsDeferred.await())
                    }.distinctBy { item ->
                        candidateKey(item.title, item.artists.joinToString(", ") { it.name })
                    }

                    data class LyricCandidate(
                        val key: String,
                        val title: String,
                        val artist: String,
                        val rawLyrics: String?,
                        val ytmSong: SongItem?,
                        val rankHint: Int,
                    )

                    val candidatesByKey = LinkedHashMap<String, LyricCandidate>()
                    for (t in lrcPool) {
                        val key = candidateKey(t.trackName, t.artistName)
                        candidatesByKey.putIfAbsent(
                            key,
                            LyricCandidate(
                                key = key,
                                title = t.trackName,
                                artist = t.artistName,
                                rawLyrics = t.plainLyrics ?: t.syncedLyrics,
                                ytmSong = null,
                                rankHint = 0,
                            )
                        )
                    }
                    ytmPool.forEachIndexed { idx, song ->
                        val artistName = song.artists.joinToString(", ") { it.name }
                        val key = candidateKey(song.title, artistName)
                        val existing = candidatesByKey[key]
                        if (existing != null) {
                            if (existing.ytmSong == null) {
                                candidatesByKey[key] = existing.copy(ytmSong = song, rankHint = maxOf(existing.rankHint, (10 - idx).coerceAtLeast(0)))
                            }
                        } else {
                            candidatesByKey[key] = LyricCandidate(
                                key = key,
                                title = song.title,
                                artist = artistName,
                                rawLyrics = null,
                                ytmSong = song,
                                rankHint = (10 - idx).coerceAtLeast(0),
                            )
                        }
                    }

                    // Pre-score so we fetch full lyrics only for the most promising unverified candidates
                    val preSorted = candidatesByKey.values
                        .sortedByDescending { c ->
                            val titleNorm = normalizeLyricText(c.title)
                            val titleWords = titleNorm.split(' ').toSet()
                            val lyricBonus = if (!c.rawLyrics.isNullOrBlank()) {
                                val normLyrics = normalizeLyricText(stripLrcTimestamps(c.rawLyrics))
                                if (normLyrics.contains(normalizedPhrase)) 120
                                else trigrams.count { normLyrics.contains(it) } * 20 +
                                    matchWords.count { containsWholeWord(normLyrics, it) } * 10
                            } else 0
                            val titleHits = matchWords.count { it in titleWords } * 14
                            lyricBonus + titleHits + c.rankHint
                        }
                        .take(14)

                    val verified = preSorted.map { candidate ->
                        async {
                            val fetchedLyrics = if (candidate.rawLyrics.isNullOrBlank()) {
                                withTimeoutOrNull(3500L) {
                                    fetchCandidateLyrics(candidate.title, candidate.artist)
                                }
                            } else {
                                candidate.rawLyrics
                            }

                            val score = scoreLyricCandidate(
                                title = candidate.title,
                                artist = candidate.artist,
                                rawLyrics = fetchedLyrics,
                                normalizedPhrase = normalizedPhrase,
                                matchWords = matchWords,
                                allWords = allWords,
                                bigrams = bigrams,
                                trigrams = trigrams,
                                rankHint = candidate.rankHint,
                            )

                            Triple(candidate, fetchedLyrics, score)
                        }
                    }.awaitAll()

                    val sortedVerified = verified
                        .sortedByDescending { it.third }

                    val hasStrongLyricMatch = sortedVerified.any { it.third >= 45 }
                    val topSelection = sortedVerified
                        .filter { !hasStrongLyricMatch || it.third >= 12 }
                        .take(6)

                    // Resolve YouTube SongItem metadata only for the top ranked matches
                    topSelection.map { (candidate, lyrics, _) ->
                        async {
                            val resolvedSong = candidate.ytmSong
                                ?: resolveYouTubeSong("${candidate.title} ${candidate.artist}")
                            val snippet = extractSnippet(lyrics, matchWords, normalizedPhrase)
                            RecognizedTrack(
                                title = candidate.title,
                                artist = candidate.artist,
                                album = resolvedSong?.album?.name,
                                coverUrl = resolvedSong?.thumbnail,
                                lyricsSnippet = snippet,
                                source = RecognitionSource.LYRICS_AND_YTM,
                                youtubeSong = resolvedSong,
                            )
                        }
                    }.awaitAll()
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

    private suspend fun fetchCandidateLyrics(title: String, artist: String): String? {
        val cleanArtist = artist.split(",", "&", "feat.", "ft.", ignoreCase = true)
            .firstOrNull()
            ?.trim()
            .orEmpty()
        return runCatching {
            val direct = if (cleanArtist.isNotBlank()) {
                LrcLib.lyrics(cleanArtist, title).getOrNull()
            } else {
                null
            }
            val match = direct?.firstOrNull { !it.plainLyrics.isNullOrBlank() || !it.syncedLyrics.isNullOrBlank() }
            if (match != null) {
                return@runCatching match.plainLyrics ?: match.syncedLyrics
            }
            val fallback = LrcLib.searchByQuery("$title $cleanArtist").getOrNull().orEmpty()
            val titleNorm = normalizeLyricText(title)
            val best = fallback.firstOrNull {
                val tNorm = normalizeLyricText(it.trackName)
                (tNorm == titleNorm || tNorm.contains(titleNorm) || titleNorm.contains(tNorm)) &&
                    (!it.plainLyrics.isNullOrBlank() || !it.syncedLyrics.isNullOrBlank())
            } ?: fallback.firstOrNull { !it.plainLyrics.isNullOrBlank() || !it.syncedLyrics.isNullOrBlank() }
            best?.plainLyrics ?: best?.syncedLyrics
        }.getOrNull()
    }

    private fun scoreLyricCandidate(
        title: String,
        artist: String,
        rawLyrics: String?,
        normalizedPhrase: String,
        matchWords: List<String>,
        allWords: List<String>,
        bigrams: List<String>,
        trigrams: List<String>,
        rankHint: Int,
    ): Int {
        val titleNorm = normalizeLyricText(title)
        val artistNorm = normalizeLyricText(artist)
        val titleWords = titleNorm.split(' ').filter { it.isNotBlank() }.toSet()
        val artistWords = artistNorm.split(' ').filter { it.isNotBlank() }.toSet()

        var score = 0

        val titleHits = matchWords.count { it in titleWords }
        score += titleHits * 10
        if (titleNorm == normalizedPhrase) score += 80
        else if (titleNorm.isNotBlank() && normalizedPhrase.contains(titleNorm) && titleNorm.length >= 4) score += 18

        if (!rawLyrics.isNullOrBlank()) {
            val cleanLyrics = normalizeLyricText(stripLrcTimestamps(rawLyrics))
            val lyricWordsSet = cleanLyrics.split(' ').filter { it.isNotBlank() }.toSet()

            // Strong exact phrase match in actual song lyrics
            if (cleanLyrics.contains(normalizedPhrase)) {
                score += 120
            }

            // Ordered consecutive phrase n-grams (distinguishes real lyric lines from scattered words)
            score += trigrams.count { cleanLyrics.contains(it) } * 20
            score += bigrams.count { cleanLyrics.contains(it) } * 7

            // Whole-word content matches (never substring matches like "is" inside "this")
            val contentHits = matchWords.count { it in lyricWordsSet }
            score += contentHits * 12

            if (matchWords.isNotEmpty()) {
                val coverage = contentHits.toFloat() / matchWords.size.toFloat()
                score += (coverage * 40f).toInt()
            }

            val allHits = allWords.distinct().count { it in lyricWordsSet }
            if (allWords.isNotEmpty()) {
                score += ((allHits.toFloat() / allWords.distinct().size.toFloat()) * 15f).toInt()
            }

            // Strongly penalize verified songs whose lyrics contain NONE of the distinctive words
            val anyInMeta = matchWords.any { it in titleWords || it in artistWords }
            if (contentHits == 0 && !anyInMeta) {
                score -= 60
            } else if (matchWords.size >= 2 && contentHits == 1 && titleHits == 0) {
                score -= 12
            }
        } else {
            // Unverified candidate (no lyrics retrieved): only modest weight from metadata + search rank
            score += (rankHint / 2)
        }

        // Tiny tie-breaker from YouTube Music rank
        score += (rankHint / 4)
        return score
    }

    private fun extractSnippet(
        rawLyrics: String?,
        queryWords: List<String>,
        normalizedPhrase: String,
    ): String? {
        if (rawLyrics.isNullOrBlank()) return null
        val lines = rawLyrics.lines()
            .map { stripLrcTimestamps(it).trim() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return null
        val bestIdx = lines.indices.maxByOrNull { idx ->
            val normLine = normalizeLyricText(lines[idx])
            val lineWords = normLine.split(' ').toSet()
            var s = 0
            if (normalizedPhrase.isNotBlank() && normLine.contains(normalizedPhrase)) s += 100
            s += queryWords.count { it in lineWords } * 12
            s
        } ?: 0
        return lines.drop(bestIdx).take(2).joinToString(" / ")
    }

    private fun stripLrcTimestamps(raw: String): String =
        raw.replace(Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?]"), "")
            .replace(Regex("<\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?>"), "")
            .replace("{bg}", "")

    private fun normalizeLyricText(text: String): String {
        val cleaned = text.lowercase(Locale.ROOT)
            .replace('\u2019', '\'')
            .replace('\u2018', '\'')
            .replace(Regex("[^\\p{L}\\p{Nd}'\\s]"), " ")
            .replace(Regex("\\b'cause\\b"), "cause")
            .replace("'", "")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned
    }

    private fun containsWholeWord(normalizedText: String, word: String): Boolean {
        if (word.isBlank()) return false
        return (" $normalizedText ").contains(" $word ")
    }

    private fun buildNGrams(words: List<String>, n: Int): List<String> {
        if (words.size < n) return emptyList()
        return (0..words.size - n)
            .map { words.subList(it, it + n).joinToString(" ") }
            .distinct()
    }

    private fun candidateKey(title: String, artist: String): String =
        "${normalizeLyricText(title)}|${normalizeLyricText(artist)}"

    private data class ShazamEndpoint(
        val url: String,
        val platform: String,
        val appVersion: String,
        val userAgent: String,
    )

    private companion object {
        val LYRIC_STOP_WORDS = setOf(
            "the", "and", "for", "are", "but", "not", "you", "all", "can", "had",
            "her", "was", "one", "our", "out", "day", "get", "has", "him", "his",
            "how", "its", "may", "new", "now", "old", "see", "two", "way", "who",
            "did", "got", "let", "put", "say", "she", "too", "use", "this", "that",
            "with", "have", "from", "they", "know", "want", "been", "good", "much",
            "some", "time", "very", "when", "come", "here", "just", "like", "long",
            "make", "many", "more", "only", "over", "such", "take", "than", "them",
            "well", "were", "what", "will", "your", "into", "could", "would", "there",
            "their", "about", "which", "cause", "because", "yeah", "ooh", "ohh",
            "hey", "gonna", "wanna", "dont", "cant", "aint", "im", "ive", "youre",
            "thats", "its", "ill", "youll", "were", "weve", "theyre",
        )
    }
}
