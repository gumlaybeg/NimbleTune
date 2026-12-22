package com.gumlaybeg.nimbletune.playback

import android.content.Context
import android.media.MediaCodec
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.ConnectionPool
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class TrackAudioAnalysis(
    val bpm: Float?,
    val keyIndex: Int?,
    val isMajor: Boolean?,
    val confidence: Float,
    val source: String = "audio",
) {
    val keyLabel: String?
        get() = keyIndex?.let { idx ->
            val note = KEY_NAMES.getOrNull(idx.mod(12)) ?: return@let null
            if (isMajor == false) "${note}m" else note
        }

    companion object {
        val KEY_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    }
}

data class QueueTrackMeta(
    val mediaId: String,
    val title: String?,
    val artist: String?,
    val durationSec: Int? = null,
)

data class AutoMixPlan(
    val speedMultiplier: Float = 1f,
    val pitchMultiplier: Float = 1f,
    val pitchSemitones: Float = 0f,
    val sourceBpm: Float? = null,
    val targetBpm: Float? = null,
    val sourceKey: String? = null,
    val targetKey: String? = null,
    val keyShiftLabel: String? = null,
    val statusNote: String? = null,
) {
    // if the diff is microscopic don't wake up sonic for nothing, that bastard breaks audio enough already
    val hasAdjustment: Boolean
        get() = abs(speedMultiplier - 1f) > 0.005f || abs(pitchSemitones) > 0.05f

    fun formatCompactSummary(): String {
        val parts = mutableListOf<String>()
        if (abs(speedMultiplier - 1f) > 0.005f) {
            val pct = (speedMultiplier - 1f) * 100f
            val sign = if (pct >= 0f) "+" else ""
            val bpmPart = if (sourceBpm != null && targetBpm != null) {
                "${targetBpm.roundToInt()} → ${sourceBpm.roundToInt()} BPM (${sign}${String.format(Locale.US, "%.1f", pct)}%)"
            } else {
                String.format(Locale.US, "%.2fx tempo", speedMultiplier)
            }
            parts += bpmPart
        } else if (sourceBpm != null && targetBpm != null) {
            parts += "${sourceBpm.roundToInt()} ↔ ${targetBpm.roundToInt()} BPM"
        }
        if (keyShiftLabel != null) {
            parts += keyShiftLabel
        } else if (sourceKey != null && targetKey != null) {
            parts += "$sourceKey / $targetKey"
        }
        return if (parts.isNotEmpty()) parts.joinToString(" · ") else (statusNote ?: "Exact beat/key match")
    }
}

enum class AutoMixAnalysisStage {
    IDLE,
    ANALYZING,
    READY,
    UNAVAILABLE,
}

data class AutoMixTransitionPoint(
    val progress: Float,
    val bpm: Float?,
    val pitchSemitones: Float,
    val speedMultiplier: Float,
    val phase: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class AutoMixUiState(
    val enabled: Boolean = false,
    val crossfadeMs: Int = 0,
    val currentTrackId: String? = null,
    val currentTrackTitle: String? = null,
    val currentAnalysis: TrackAudioAnalysis? = null,
    val currentStage: AutoMixAnalysisStage = AutoMixAnalysisStage.IDLE,
    val nextTrackId: String? = null,
    val nextTrackTitle: String? = null,
    val nextAnalysis: TrackAudioAnalysis? = null,
    val nextStage: AutoMixAnalysisStage = AutoMixAnalysisStage.IDLE,
    val plannedTransition: AutoMixPlan? = null,
    val isTransitionActive: Boolean = false,
    val activeAppliedPlan: AutoMixPlan? = null,
    val lastTransitionSummary: String? = null,
    val lastTransitionTimestampMs: Long = 0L,
    val transitionHistory: List<AutoMixTransitionPoint> = emptyList(),
    val liveProgress: Float = 0f,
    val livePhase: String = "Standby",
    val livePitchSemitones: Float = 0f,
    val liveSpeedMultiplier: Float = 1f,
    val liveBpm: Float? = null,
    val detailMessage: String? = null,
    val activity: String = "Idle",
)

/**
 * Fast BPM & musical key analyzer powered by batch ReccoBeats API lookups with on-device
 * MediaExtractor + MediaCodec fallback for offline/unlisted/local tracks.
 */
object AutoMixEngine {
    private const val TAG = "AutoMixEngine"
    private const val RECCO_BASE_URL = "https://api.reccobeats.com/v1"
    private const val RECCO_MISS_TTL_MS = 10 * 60_000L
    private const val RECCO_RATE_LIMIT_COOLDOWN_MS = 15_000L
    private const val MAX_PREFETCH_TRACKS = 14
    private const val BATCH_AUDIO_FEATURES_CHUNK = 25

    private const val MAX_DECODE_SECONDS = 16.0
    private const val MAX_SAMPLES = 48_000 * 16
    private const val ENVELOPE_HOP = 1024
    private const val MAX_ATTEMPTS_PER_TRACK = 2
    private const val PARTIAL_DOWNLOAD_MAX_BYTES = 1_572_864L // 1.5 MB slice

    private data class ReccoTrackCandidate(
        val id: String,
        val spotifyId: String?,
        val isrc: String?,
    )

    private class HttpStatusException(val code: Int) : IllegalStateException("HTTP $code")

    // Krumhansl-Schmuckler tonal hierarchy templates (C major / C minor)
    private val MAJOR_PROFILE = doubleArrayOf(
        6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88
    )
    private val MINOR_PROFILE = doubleArrayOf(
        6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17
    )

    private val reccoClient by lazy {
        YTPlayerUtils.createPlaybackOkHttpClient()
            .newBuilder()
            .connectionPool(ConnectionPool(4, 3, TimeUnit.MINUTES))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val analysisCache = ConcurrentHashMap<String, TrackAudioAnalysis>()
    private val reccoCandidateCache = ConcurrentHashMap<String, ReccoTrackCandidate>()
    private val reccoMissCache = ConcurrentHashMap<String, Long>()
    private val attemptCounts = ConcurrentHashMap<String, Int>()
    private val lastFailureReason = ConcurrentHashMap<String, String>()
    private val inFlightMediaIds = ConcurrentHashMap.newKeySet<String>()
    @Volatile
    private var reccoRateLimitedUntilMs = 0L

    private val _uiState = MutableStateFlow(AutoMixUiState())
    val uiState: StateFlow<AutoMixUiState> = _uiState.asStateFlow()

    fun getCached(mediaId: String): TrackAudioAnalysis? = analysisCache[mediaId]

    fun getLastFailureReason(mediaId: String): String? = lastFailureReason[mediaId]

    fun updateUiState(transform: (AutoMixUiState) -> AutoMixUiState) {
        _uiState.value = transform(_uiState.value)
    }

    fun recordTransitionPoint(point: AutoMixTransitionPoint, reset: Boolean = false) {
        _uiState.value = _uiState.value.let { state ->
            val updated = if (reset) listOf(point) else (state.transitionHistory + point).takeLast(60)
            state.copy(transitionHistory = updated)
        }
    }

    fun clearCache() {
        analysisCache.clear()
        reccoCandidateCache.clear()
        reccoMissCache.clear()
        attemptCounts.clear()
        lastFailureReason.clear()
        reccoRateLimitedUntilMs = 0L
        _uiState.value = AutoMixUiState(enabled = _uiState.value.enabled, crossfadeMs = _uiState.value.crossfadeMs)
    }

    /**
     * Searches ReccoBeats in bounded parallel and batch-fetches BPM & key for multiple queued tracks
     * in a single `/audio-features?ids=...` request.
     */
    suspend fun prefetchQueueMetadata(tracks: List<QueueTrackMeta>): Int {
        if (tracks.isEmpty()) return 0
        val now = System.currentTimeMillis()
        if (now < reccoRateLimitedUntilMs) return 0

        val pending = tracks
            .asSequence()
            .distinctBy { it.mediaId }
            .filter { track ->
                !track.title.isNullOrBlank() &&
                    !track.mediaId.startsWith("LA") &&
                    analysisCache[track.mediaId] == null &&
                    (reccoMissCache[track.mediaId]?.let { now - it < RECCO_MISS_TTL_MS } != true)
            }
            .take(MAX_PREFETCH_TRACKS)
            .toList()

        if (pending.isEmpty()) return 0

        updateUiState { it.copy(activity = "Fetching BPM & key from ReccoBeats API…") }
        val semaphore = Semaphore(4)
        val matchedPairs: List<Pair<String, ReccoTrackCandidate>> = coroutineScope {
            pending.map { track ->
                async {
                    val existing = reccoCandidateCache[track.mediaId]
                    if (existing != null) {
                        track.mediaId to existing
                    } else {
                        semaphore.withPermit {
                            val candidate = runCatching { searchReccoTrack(track) }.getOrNull()
                            if (candidate != null) {
                                reccoCandidateCache[track.mediaId] = candidate
                                track.mediaId to candidate
                            } else {
                                reccoMissCache[track.mediaId] = System.currentTimeMillis()
                                null
                            }
                        }
                    }
                }
            }.awaitAll().filterNotNull()
        }

        if (matchedPairs.isEmpty()) return 0

        var resolvedCount = 0
        for (chunk in matchedPairs.chunked(BATCH_AUDIO_FEATURES_CHUNK)) {
            if (System.currentTimeMillis() < reccoRateLimitedUntilMs) break
            val fetched = runCatching { fetchBatchAudioFeatures(chunk) }.getOrNull().orEmpty()
            for ((mediaId, _) in chunk) {
                val analysis = fetched[mediaId]
                if (analysis != null) {
                    analysisCache[mediaId] = analysis
                    attemptCounts.remove(mediaId)
                    lastFailureReason.remove(mediaId)
                    reccoMissCache.remove(mediaId)
                    resolvedCount++
                } else {
                    reccoMissCache[mediaId] = System.currentTimeMillis()
                }
            }
        }

        if (resolvedCount > 0) {
            DebugLogManager.logInfo(
                TAG,
                "Batch fetched BPM & Key via API for $resolvedCount/${pending.size} queue tracks"
            )
            updateUiState { it.copy(activity = "Fetched $resolvedCount/${pending.size} tracks from ReccoBeats API") }
        } else {
            DebugLogManager.logInfo(
                TAG,
                "ReccoBeats API had no matches for ${pending.size} queued track(s); using phone analysis fallback"
            )
            updateUiState { it.copy(activity = "No API match — falling back to on-device detection") }
        }
        return resolvedCount
    }

    fun analyzeIfNeeded(
        context: Context,
        mediaId: String,
        title: String? = null,
        artist: String? = null,
        durationSec: Int? = null,
        localPath: String? = null,
        streamUrl: String? = null,
        downloadCache: SimpleCache? = null,
        onStreamUrlRejected: ((String) -> Unit)? = null,
    ): TrackAudioAnalysis? {
        analysisCache[mediaId]?.let { return it }
        if (!inFlightMediaIds.add(mediaId)) {
            return analysisCache[mediaId]
        }

        try {
            val hasLocal = !localPath.isNullOrBlank()
            val now = System.currentTimeMillis()
            val canTryRecco = !title.isNullOrBlank() &&
                now >= reccoRateLimitedUntilMs &&
                (reccoMissCache[mediaId]?.let { now - it < RECCO_MISS_TTL_MS } != true)

            // For streaming tracks, prefer the zero-download ReccoBeats API first.
            if (!hasLocal && canTryRecco) {
                updateUiState { it.copy(activity = "Fetching BPM & key from ReccoBeats API…") }
                val apiResult = runCatching {
                    fetchSingleViaReccoBeats(QueueTrackMeta(mediaId, title, artist, durationSec))
                }.getOrNull()
                if (apiResult != null) {
                    analysisCache[mediaId] = apiResult
                    attemptCounts.remove(mediaId)
                    lastFailureReason.remove(mediaId)
                    reccoMissCache.remove(mediaId)
                    updateUiState { it.copy(activity = "Loaded BPM & key from ReccoBeats API") }
                    DebugLogManager.logInfo(
                        TAG,
                        "[$mediaId] Analyzed (${apiResult.source}): BPM=${apiResult.bpm?.let { "%.1f".format(Locale.US, it) } ?: "?"}, Key=${apiResult.keyLabel ?: "?"}"
                    )
                    return apiResult
                }
                reccoMissCache[mediaId] = System.currentTimeMillis()
            }

            val attempts = attemptCounts[mediaId] ?: 0
            if (attempts >= MAX_ATTEMPTS_PER_TRACK) return null

            val cachedBytes = runCatching {
                downloadCache?.getCachedBytes(mediaId, 0, PARTIAL_DOWNLOAD_MAX_BYTES) ?: 0L
            }.getOrDefault(0L)
            val hasHttp = !streamUrl.isNullOrBlank() && streamUrl.startsWith("http")
            val hasUsableCache = cachedBytes >= 196_608L
            if (!hasLocal && !hasHttp && !hasUsableCache) {
                lastFailureReason[mediaId] = "Waiting for stream URL or cached audio"
                updateUiState { it.copy(activity = "Waiting for audio stream or cache") }
                return null
            }

            attemptCounts[mediaId] = attempts + 1
            var errorReason: String? = null

            val result: TrackAudioAnalysis? = try {
                var decoded: TrackAudioAnalysis? = null

                // 1. Direct local file or Content URI
                if (decoded == null && hasLocal) {
                    updateUiState { it.copy(activity = "Detecting BPM & key on phone (local file)…") }
                    decoded = runCatching {
                        analyzeDataSource(sourceLabel = "local") { extractor ->
                            if (localPath!!.startsWith("content://") || localPath.startsWith("file://")) {
                                extractor.setDataSource(context, Uri.parse(localPath), null)
                            } else {
                                extractor.setDataSource(localPath)
                            }
                        }
                    }.onFailure { errorReason = it.message ?: it.javaClass.simpleName }.getOrNull()
                }

                // 1b. If local decode failed and metadata is present, try ReccoBeats API as fallback
                if (decoded == null && hasLocal && canTryRecco) {
                    updateUiState { it.copy(activity = "Fetching BPM & key from ReccoBeats API…") }
                    decoded = runCatching {
                        fetchSingleViaReccoBeats(QueueTrackMeta(mediaId, title, artist, durationSec))
                    }.getOrNull()
                }

                // 2. ExoPlayer SimpleCache span reader via MediaDataSource
                if (decoded == null && downloadCache != null && hasUsableCache) {
                    updateUiState { it.copy(activity = "Detecting BPM & key on phone (cached audio)…") }
                    decoded = runCatching {
                        analyzeSimpleCache(downloadCache, mediaId, cachedBytes)
                    }.onFailure { errorReason = it.message ?: it.javaClass.simpleName }.getOrNull()
                }

                // 3. Stream URL via MediaExtractor with YouTube/GoogleVideo playback headers
                if (decoded == null && hasHttp) {
                    updateUiState { it.copy(activity = "Detecting BPM & key on phone (streaming audio)…") }
                    val headers = YTPlayerUtils.headersForStreamUrl(streamUrl!!)
                    decoded = runCatching {
                        analyzeDataSource(sourceLabel = "stream") { extractor ->
                            extractor.setDataSource(streamUrl, headers)
                        }
                    }.onFailure { errorReason = it.message ?: it.javaClass.simpleName }.getOrNull()
                }

                // 4. Reliable OkHttp ranged download (first ~1.5 MB) to temp file + local MediaExtractor
                if (decoded == null && hasHttp) {
                    updateUiState { it.copy(activity = "Downloading 1.5 MB clip to detect on phone…") }
                    decoded = runCatching {
                        analyzeViaRangedDownload(context, mediaId, streamUrl!!)
                    }.onFailure { t ->
                        errorReason = t.message ?: t.javaClass.simpleName
                        if (t is HttpStatusException && (t.code == 403 || t.code == 401 || t.code == 410)) {
                            onStreamUrlRejected?.invoke(mediaId)
                        }
                    }.getOrNull()
                }

                decoded
            } catch (t: Throwable) {
                errorReason = t.message ?: t.javaClass.simpleName
                Log.w(TAG, "[$mediaId] Auto-Mix analysis failed: $errorReason")
                null
            }

            return if (result != null && (result.bpm != null || result.keyIndex != null)) {
                analysisCache[mediaId] = result
                attemptCounts.remove(mediaId)
                lastFailureReason.remove(mediaId)
                updateUiState {
                    it.copy(
                        activity = if (result.source == "api") {
                            "Loaded BPM & key from ReccoBeats API"
                        } else {
                            "Detected BPM & key on phone (${result.source})"
                        }
                    )
                }
                DebugLogManager.logInfo(
                    TAG,
                    "[$mediaId] Analyzed (${result.source}): BPM=${result.bpm?.let { "%.1f".format(Locale.US, it) } ?: "?"}, Key=${result.keyLabel ?: "?"} (${(result.confidence * 100).roundToInt()}%)"
                )
                result
            } else {
                val reason = errorReason ?: "Audio frames could not be decoded"
                lastFailureReason[mediaId] = reason
                updateUiState { it.copy(activity = "Detection failed: $reason") }
                if (attempts + 1 < MAX_ATTEMPTS_PER_TRACK && (reason.contains("403") || reason.contains("401") || reason.contains("410"))) {
                    Log.d(TAG, "[$mediaId] Auto-Mix refreshing stream URL after HTTP rejection ($reason)")
                } else {
                    DebugLogManager.logWarn(TAG, "[$mediaId] Auto-Mix analysis attempt ${attempts + 1} failed: $reason")
                }
                null
            }
        } finally {
            inFlightMediaIds.remove(mediaId)
        }
    }

    private fun fetchSingleViaReccoBeats(meta: QueueTrackMeta): TrackAudioAnalysis? {
        val candidate = reccoCandidateCache[meta.mediaId] ?: searchReccoTrack(meta)?.also {
            reccoCandidateCache[meta.mediaId] = it
        } ?: return null
        val batch = fetchBatchAudioFeatures(listOf(meta.mediaId to candidate))
        return batch[meta.mediaId]
    }

    private fun searchReccoTrack(meta: QueueTrackMeta): ReccoTrackCandidate? {
        val rawTitle = meta.title?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val cleanArtist = cleanArtistText(meta.artist.orEmpty())
        val cleanedTitle = stripLeadingArtist(cleanSearchTitle(rawTitle), cleanArtist)
        if (cleanedTitle.isBlank()) return null

        val primaryQuery = if (cleanArtist.isNotBlank() && !cleanedTitle.contains(cleanArtist, ignoreCase = true)) {
            "$cleanedTitle $cleanArtist"
        } else {
            cleanedTitle
        }

        val firstHits = executeTrackSearch(primaryQuery)
        findBestReccoMatch(firstHits, rawTitle, cleanedTitle, cleanArtist, meta.durationSec)?.let { return it }

        // Retry with base title before dash/colon subtitle if initial query missed
        val simplifiedTitle = cleanedTitle.substringBefore(" - ").substringBefore(": ").trim()
        if (simplifiedTitle.isNotBlank() && simplifiedTitle != cleanedTitle) {
            val fallbackQuery = if (cleanArtist.isNotBlank()) "$simplifiedTitle $cleanArtist" else simplifiedTitle
            val secondHits = executeTrackSearch(fallbackQuery)
            findBestReccoMatch(secondHits, rawTitle, simplifiedTitle, cleanArtist, meta.durationSec)?.let { return it }
        }
        return null
    }

    private fun executeTrackSearch(query: String): JSONArray? {
        if (System.currentTimeMillis() < reccoRateLimitedUntilMs) return null
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "$RECCO_BASE_URL/track/search?searchText=$encoded&page=0&size=8"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "NimbleTune/1.0 (Android)")
            .get()
            .build()
        reccoClient.newCall(req).execute().use { resp ->
            if (resp.code == 429) {
                reccoRateLimitedUntilMs = System.currentTimeMillis() + RECCO_RATE_LIMIT_COOLDOWN_MS
                return null
            }
            if (!resp.isSuccessful) return null
            val body = resp.body?.string()?.trim().orEmpty()
            if (body.isEmpty()) return null
            return when {
                body.startsWith("{") -> JSONObject(body).optJSONArray("content")
                body.startsWith("[") -> JSONArray(body)
                else -> null
            }
        }
    }

    private fun findBestReccoMatch(
        content: JSONArray?,
        rawTitle: String,
        cleanedTitle: String,
        cleanArtist: String,
        durationSec: Int?,
    ): ReccoTrackCandidate? {
        if (content == null || content.length() == 0) return null

        val normTargetTitle = normalizeForMatch(cleanedTitle)
        if (normTargetTitle.isBlank()) return null
        val targetTokens = normTargetTitle.split(' ').filter { it.length > 1 }.toSet()
            .ifEmpty { normTargetTitle.split(' ').filter { it.isNotBlank() }.toSet() }
        val rawLower = rawTitle.lowercase(Locale.ROOT)
        val requiredVersionTags = VERSION_TAGS.filter { rawLower.contains(it) }.toSet()
        val normTargetArtists = cleanArtist.lowercase(Locale.ROOT)
            .split(ARTIST_SPLIT_REGEX)
            .map { normalizeForMatch(it) }
            .filter { it.isNotBlank() }

        var bestCandidate: ReccoTrackCandidate? = null
        var bestScore = Int.MIN_VALUE

        for (i in 0 until content.length()) {
            val item = content.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id.isEmpty()) continue

            val candRawTitle = item.optString("trackTitle").ifBlank { item.optString("title") }.trim()
            if (candRawTitle.isEmpty()) continue

            val candLower = candRawTitle.lowercase(Locale.ROOT)
            val unexpectedTag = VERSION_TAGS.any { tag -> tag !in requiredVersionTags && candLower.contains(tag) }
            if (unexpectedTag) continue

            val normCandTitle = normalizeForMatch(cleanSearchTitle(candRawTitle))
            if (normCandTitle.isBlank()) continue
            val candTokens = normCandTitle.split(' ').filter { it.length > 1 }.toSet()
                .ifEmpty { normCandTitle.split(' ').filter { it.isNotBlank() }.toSet() }

            val overlap = if (targetTokens.isNotEmpty()) {
                targetTokens.intersect(candTokens).size.toDouble() / targetTokens.size.toDouble()
            } else 0.0
            val exactTitle = normCandTitle == normTargetTitle
            val containsTitle = normCandTitle.contains(normTargetTitle) || normTargetTitle.contains(normCandTitle)
            if (!exactTitle && !containsTitle && overlap < 0.55) continue

            var score = when {
                exactTitle -> 100
                containsTitle -> 70
                else -> (overlap * 65.0).roundToInt()
            }

            if (normTargetArtists.isNotEmpty()) {
                val artistsArr = item.optJSONArray("artists")
                val candArtists = buildList {
                    if (artistsArr != null) {
                        for (a in 0 until artistsArr.length()) {
                            val name = artistsArr.optJSONObject(a)?.optString("name")?.trim().orEmpty()
                            if (name.isNotEmpty()) add(normalizeForMatch(name))
                        }
                    }
                }
                val candArtistBlob = candArtists.joinToString(" ")
                val exactArtist = normTargetArtists.any { ta -> candArtists.any { ca -> ca == ta } }
                val partialArtist = normTargetArtists.any { ta ->
                    candArtistBlob.contains(ta) || candArtists.any { ca -> ca.isNotBlank() && ta.contains(ca) }
                }
                when {
                    exactArtist -> score += 60
                    partialArtist -> score += 35
                    candArtists.isNotEmpty() -> continue
                }
            }

            val candDurationMs = item.optLong("durationMs", -1L)
            if (durationSec != null && durationSec > 0 && candDurationMs > 0L) {
                val candSec = (candDurationMs / 1000L).toInt()
                val diff = abs(candSec - durationSec)
                if (diff > 40 && !exactTitle) continue
                score += when {
                    diff <= 5 -> 25
                    diff <= 15 -> 12
                    diff <= 30 -> 4
                    else -> -15
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestCandidate = ReccoTrackCandidate(
                    id = id,
                    spotifyId = extractSpotifyTrackId(item.optString("href")),
                    isrc = item.optString("isrc").trim().takeIf { it.isNotEmpty() },
                )
            }
        }

        return bestCandidate
    }

    private fun fetchBatchAudioFeatures(
        items: List<Pair<String, ReccoTrackCandidate>>,
    ): Map<String, TrackAudioAnalysis> {
        if (items.isEmpty() || System.currentTimeMillis() < reccoRateLimitedUntilMs) return emptyMap()
        val idsParam = items.joinToString(",") { it.second.id }
        val url = "$RECCO_BASE_URL/audio-features?ids=$idsParam"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "NimbleTune/1.0 (Android)")
            .get()
            .build()

        val featuresArray: JSONArray? = reccoClient.newCall(req).execute().use { resp ->
            if (resp.code == 429) {
                reccoRateLimitedUntilMs = System.currentTimeMillis() + RECCO_RATE_LIMIT_COOLDOWN_MS
                return emptyMap()
            }
            if (!resp.isSuccessful) return emptyMap()
            val body = resp.body?.string()?.trim().orEmpty()
            if (body.isEmpty()) return emptyMap()
            when {
                body.startsWith("{") -> {
                    val root = JSONObject(body)
                    root.optJSONArray("content") ?: root.optJSONArray("data")
                }
                body.startsWith("[") -> JSONArray(body)
                else -> null
            }
        }

        if (featuresArray == null || featuresArray.length() == 0) return emptyMap()

        val byTrackId = HashMap<String, MutableList<String>>(items.size)
        val bySpotifyId = HashMap<String, MutableList<String>>(items.size)
        val byIsrc = HashMap<String, MutableList<String>>(items.size)
        for ((mediaId, candidate) in items) {
            byTrackId.getOrPut(candidate.id) { mutableListOf() }.add(mediaId)
            candidate.spotifyId?.let { sp ->
                bySpotifyId.getOrPut(sp) { mutableListOf() }.add(mediaId)
            }
            candidate.isrc?.let { isrc ->
                byIsrc.getOrPut(isrc) { mutableListOf() }.add(mediaId)
            }
        }

        val results = HashMap<String, TrackAudioAnalysis>(items.size)
        for (i in 0 until featuresArray.length()) {
            val obj = featuresArray.optJSONObject(i) ?: continue
            val rawTempo = if (obj.has("tempo") && !obj.isNull("tempo")) obj.optDouble("tempo", Double.NaN) else Double.NaN
            val bpm = rawTempo.takeIf { !it.isNaN() && it in 40.0..240.0 }?.toFloat()
            val rawKey = if (obj.has("key") && !obj.isNull("key")) obj.optInt("key", -1) else -1
            val keyIndex = rawKey.takeIf { it in 0..11 }
            val isMajor: Boolean? = if (obj.has("mode") && !obj.isNull("mode")) obj.optInt("mode", 1) == 1 else null
            if (bpm == null && keyIndex == null) continue

            val analysis = TrackAudioAnalysis(
                bpm = bpm,
                keyIndex = keyIndex,
                isMajor = isMajor,
                confidence = 0.95f,
                source = "api",
            )

            val featId = obj.optString("id").trim()
            val featTrackId = obj.optString("trackId").trim()
            val featSpotifyId = extractSpotifyTrackId(obj.optString("href"))
            val featIsrc = obj.optString("isrc").trim().takeIf { it.isNotEmpty() }

            val matchedMediaIds = linkedSetOf<String>()
            byTrackId[featTrackId]?.let(matchedMediaIds::addAll)
            byTrackId[featId]?.let(matchedMediaIds::addAll)
            featSpotifyId?.let { bySpotifyId[it]?.let(matchedMediaIds::addAll) }
            featIsrc?.let { byIsrc[it]?.let(matchedMediaIds::addAll) }
            if (matchedMediaIds.isEmpty() && items.size == 1 && featuresArray.length() == 1) {
                matchedMediaIds.add(items[0].first)
            }

            for (mediaId in matchedMediaIds) {
                results[mediaId] = analysis
            }
        }
        return results
    }

    private fun extractSpotifyTrackId(href: String?): String? {
        if (href.isNullOrBlank()) return null
        val path = href.substringBefore('?').trimEnd('/')
        val segment = path.substringAfterLast('/', "").trim()
        return segment.takeIf { it.isNotEmpty() && it.length in 10..40 }
    }

    private fun cleanSearchTitle(raw: String): String =
        raw.replace(TITLE_NOISE_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    private fun cleanArtistText(raw: String): String =
        raw.replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
            .split(ARTIST_SPLIT_REGEX)
            .firstOrNull()
            ?.trim()
            .orEmpty()

    private fun stripLeadingArtist(title: String, artist: String): String {
        if (artist.isBlank()) return title
        val prefixPattern = Regex("^${Regex.escape(artist)}\\s*[-–—:]\\s*", RegexOption.IGNORE_CASE)
        val stripped = title.replace(prefixPattern, "").trim()
        return stripped.ifBlank { title }
    }

    private fun normalizeForMatch(raw: String): String =
        raw.lowercase(Locale.ROOT)
            .replace(NON_WORD_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    private val TITLE_NOISE_REGEX = Regex(
        """\([^)]*(official|audio|video|lyric|visualizer|remaster|remastered|hd|4k|explicit|clean|album version|radio edit|feat\.?|ft\.?)[^)]*\)|\[[^\]]*(official|audio|video|lyric|visualizer|remaster|remastered|hd|4k|explicit|clean|feat\.?|ft\.?)[^\]]*]""",
        RegexOption.IGNORE_CASE,
    )
    private val ARTIST_SPLIT_REGEX = Regex(
        """\s*(?:,|&|/|;|\bfeat\.?\b|\bft\.?\b|\band\b|\bx\b|•)\s*""",
        RegexOption.IGNORE_CASE,
    )
    private val NON_WORD_REGEX = Regex("""[^\p{L}\p{N}]+""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val VERSION_TAGS = listOf(
        "live", "remix", "cover", "karaoke", "instrumental", "acoustic",
        "slowed", "reverb", "sped up", "nightcore", "8d", "parody", "tribute", "demo",
    )

    private fun analyzeSimpleCache(
        cache: SimpleCache,
        mediaId: String,
        cachedBytes: Long,
    ): TrackAudioAnalysis? {
        val dataSource = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(null)
            .createDataSource()
        val maxRead = cachedBytes.coerceAtMost(PARTIAL_DOWNLOAD_MAX_BYTES)
        val buffer = ByteArray(maxRead.toInt())
        var totalRead = 0
        try {
            val spec = DataSpec.Builder()
                .setKey(mediaId)
                .setUri(Uri.parse("cache://$mediaId"))
                .setPosition(0L)
                .setLength(maxRead)
                .build()
            dataSource.open(spec)
            while (totalRead < buffer.size) {
                val n = dataSource.read(buffer, totalRead, buffer.size - totalRead)
                if (n <= 0) break
                totalRead += n
            }
        } finally {
            runCatching { dataSource.close() }
        }
        if (totalRead < 65_536) return null
        val mediaDataSource = object : MediaDataSource() {
            override fun getSize(): Long = totalRead.toLong()
            override fun readAt(position: Long, out: ByteArray, offset: Int, size: Int): Int {
                if (position >= totalRead) return -1
                val available = (totalRead - position.toInt()).coerceAtMost(size)
                System.arraycopy(buffer, position.toInt(), out, offset, available)
                return available
            }
            override fun close() {}
        }
        return analyzeDataSource(sourceLabel = "cache") { extractor ->
            extractor.setDataSource(mediaDataSource)
        }
    }

    private fun analyzeViaRangedDownload(
        context: Context,
        mediaId: String,
        streamUrl: String,
    ): TrackAudioAnalysis? {
        val client = YTPlayerUtils.createPlaybackOkHttpClient()
        val tempFile = File(context.cacheDir, "automix_${mediaId.hashCode()}.tmp")
        try {
            val reqBuilder = Request.Builder()
                .url(streamUrl)
                .header("Range", "bytes=0-${PARTIAL_DOWNLOAD_MAX_BYTES - 1L}")
            YTPlayerUtils.headersForStreamUrl(streamUrl).forEach { (name, value) ->
                if (!name.equals("Range", ignoreCase = true)) {
                    reqBuilder.header(name, value)
                }
            }
            val req = reqBuilder.build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) {
                    throw HttpStatusException(resp.code)
                }
                val body = resp.body ?: throw IllegalStateException("Empty body")
                FileOutputStream(tempFile).use { out ->
                    body.byteStream().use { input ->
                        val chunk = ByteArray(16_384)
                        var copied = 0L
                        while (copied < PARTIAL_DOWNLOAD_MAX_BYTES) {
                            val read = input.read(chunk)
                            if (read <= 0) break
                            out.write(chunk, 0, read)
                            copied += read
                        }
                    }
                    out.flush()
                }
            }
            if (!tempFile.exists() || tempFile.length() < 65_536L) return null
            return analyzeDataSource(sourceLabel = "http-range") { extractor ->
                extractor.setDataSource(tempFile.absolutePath)
            }
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    fun computeTransitionPlan(outgoingId: String, incomingId: String): AutoMixPlan {
        val outgoing = analysisCache[outgoingId] ?: return AutoMixPlan(statusNote = "Outgoing track not analyzed yet")
        val incoming = analysisCache[incomingId] ?: return AutoMixPlan(statusNote = "Next track not analyzed yet")

        var speedMultiplier = 1f
        val outBpm = outgoing.bpm
        val inBpm = incoming.bpm
        var bpmNote: String? = null
        if (outBpm != null && inBpm != null && outBpm in 55f..210f && inBpm in 55f..210f) {
            val candidates = listOf(
                outBpm / inBpm,
                outBpm / (inBpm * 2f),
                outBpm / (inBpm * 0.5f),
            )
            val bestRatio = candidates.minByOrNull { abs(it - 1f) } ?: 1f
            // keep dj tempo matching gentle (+/- 6%) instead of yeeting the song into chipmunk mode
            if (bestRatio in 0.88f..1.14f) {
                speedMultiplier = bestRatio.coerceIn(0.94f, 1.06f)
            } else {
                bpmNote = "BPM gap too large (${outBpm.roundToInt()} vs ${inBpm.roundToInt()})"
            }
        }

        var pitchSemitones = 0f
        var keyShiftLabel: String? = null
        val outKey = outgoing.keyIndex
        val inKey = incoming.keyIndex
        if (outKey != null && inKey != null) {
            val targetKey = if (outgoing.isMajor == null || incoming.isMajor == null || outgoing.isMajor == incoming.isMajor) {
                outKey
            } else if (outgoing.isMajor == true) {
                // Incoming is minor, outgoing is major -> relative minor is +9 semitones (-3)
                (outKey + 9).mod(12)
            } else {
                // Incoming is major, outgoing is minor -> relative major is +3 semitones
                (outKey + 3).mod(12)
            }
            var delta = (targetKey - inKey).mod(12)
            if (delta > 6) delta -= 12
            // Clamp key adjustment to [-2, +2] semitones so vocals remain natural.
            if (delta in -2..2 && delta != 0) {
                pitchSemitones = delta.toFloat()
                keyShiftLabel = "${if (delta > 0) "+" else ""}$delta st (${incoming.keyLabel ?: "?"} -> ${outgoing.keyLabel ?: "?"})"
            } else if (delta == 0 && incoming.keyLabel != null) {
                keyShiftLabel = "Harmonic (${incoming.keyLabel})"
            }
        }

        val pitchMultiplier = 2f.pow(pitchSemitones / 12f)
        return AutoMixPlan(
            speedMultiplier = speedMultiplier,
            pitchMultiplier = pitchMultiplier,
            pitchSemitones = pitchSemitones,
            sourceBpm = outBpm,
            targetBpm = inBpm,
            sourceKey = outgoing.keyLabel,
            targetKey = incoming.keyLabel,
            keyShiftLabel = keyShiftLabel,
            statusNote = bpmNote,
        )
    }

    private fun analyzeDataSource(
        sourceLabel: String,
        configure: (MediaExtractor) -> Unit,
    ): TrackAudioAnalysis? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            configure(extractor)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 2
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            extractor.selectTrack(audioTrackIndex)
            // Skip quiet intros when full duration is available locally.
            if (durationUs > 45_000_000L && sourceLabel == "local") {
                extractor.seekTo((durationUs * 15L) / 100L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val monoSamples = FloatArray(MAX_SAMPLES.coerceAtMost((sampleRate * MAX_DECODE_SECONDS).toInt().coerceAtLeast(sampleRate * 8)))
            var sampleCount = 0
            var inputDone = false
            var outputDone = false
            var stallIterations = 0

            while (!outputDone && sampleCount < monoSamples.size && stallIterations < 120) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inIndex)
                        if (inputBuffer != null) {
                            val size = extractor.readSampleData(inputBuffer, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIndex >= 0 -> {
                        stallIterations = 0
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val frameCount = shortBuf.remaining() / channelCount
                            var f = 0
                            while (f < frameCount && sampleCount < monoSamples.size) {
                                var sum = 0f
                                for (ch in 0 until channelCount) {
                                    sum += shortBuf.get(f * channelCount + ch) / 32768f
                                }
                                monoSamples[sampleCount++] = sum / channelCount
                                f++
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    else -> {
                        stallIterations++
                    }
                }
            }

            if (sampleCount < sampleRate * 4) return null

            val bpm = estimateBpm(monoSamples, sampleCount, sampleRate)
            val (keyIndex, isMajor, confidence) = estimateKey(monoSamples, sampleCount, sampleRate)
            return TrackAudioAnalysis(
                bpm = bpm,
                keyIndex = keyIndex,
                isMajor = isMajor,
                confidence = confidence,
                source = sourceLabel,
            )
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun estimateBpm(samples: FloatArray, count: Int, sampleRate: Int): Float? {
        val frameCount = count / ENVELOPE_HOP
        if (frameCount < 32) return null

        val energy = FloatArray(frameCount)
        for (i in 0 until frameCount) {
            var sumSq = 0f
            val base = i * ENVELOPE_HOP
            for (j in 0 until ENVELOPE_HOP) {
                val s = samples[base + j]
                sumSq += s * s
            }
            energy[i] = sqrt(sumSq / ENVELOPE_HOP)
        }

        // Positive half-wave rectified onset flux envelope.
        val flux = FloatArray(frameCount)
        var mean = 0f
        for (i in 1 until frameCount) {
            val diff = (energy[i] - energy[i - 1]).coerceAtLeast(0f)
            flux[i] = diff
            mean += diff
        }
        mean /= frameCount.coerceAtLeast(1)
        for (i in flux.indices) {
            flux[i] = (flux[i] - mean).coerceAtLeast(0f)
        }

        val envRate = sampleRate.toDouble() / ENVELOPE_HOP.toDouble()
        val minLag = (envRate * 60.0 / 190.0).roundToInt().coerceAtLeast(2)
        val maxLag = (envRate * 60.0 / 65.0).roundToInt().coerceAtMost(frameCount / 2)
        if (minLag >= maxLag) return null

        var bestLag = minLag
        var bestScore = -1.0
        val scores = DoubleArray(maxLag + 1)

        for (lag in minLag..maxLag) {
            var corr = 0.0
            val n = frameCount - lag
            for (i in 0 until n) {
                corr += flux[i] * flux[i + lag]
            }
            val normalized = if (n > 0) corr / n else 0.0
            // Slight perceptual weighting toward 105-130 BPM reduces octave/half-time misreads.
            val bpmForLag = (envRate * 60.0) / lag
            val weight = 1.0 - 0.12 * abs(log2(bpmForLag / 118.0))
            val weighted = normalized * weight.coerceAtLeast(0.75)
            scores[lag] = weighted
            if (weighted > bestScore) {
                bestScore = weighted
                bestLag = lag
            }
        }

        if (bestScore <= 1e-8) return null

        // Parabolic peak interpolation for sub-hop BPM accuracy.
        val refinedLag = if (bestLag in (minLag + 1) until maxLag) {
            val s0 = scores[bestLag - 1]
            val s1 = scores[bestLag]
            val s2 = scores[bestLag + 1]
            val denom = s0 - 2.0 * s1 + s2
            if (abs(denom) > 1e-12) bestLag + 0.5 * (s0 - s2) / denom else bestLag.toDouble()
        } else {
            bestLag.toDouble()
        }

        val bpm = (envRate * 60.0 / refinedLag).toFloat()
        return bpm.takeIf { it in 60f..200f }
    }

    private fun estimateKey(samples: FloatArray, count: Int, sampleRate: Int): Triple<Int?, Boolean?, Float> {
        // Compute 12-bin chroma using Goertzel across octaves 2..5 (MIDI 36..83, ~65Hz..988Hz)
        val chroma = DoubleArray(12)
        val windowLen = minOf(count, sampleRate * 10)
        val step = (windowLen / 4096).coerceAtLeast(1)
        val effectiveRate = sampleRate.toDouble() / step.toDouble()
        val effectiveN = windowLen / step
        if (effectiveN < 256) return Triple(null, null, 0f)

        val startOffset = ((count - windowLen) / 2).coerceAtLeast(0)

        for (pitchClass in 0 until 12) {
            var binEnergy = 0.0
            for (octave in 2..5) {
                val midi = (octave + 1) * 12 + pitchClass
                val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
                if (freq >= effectiveRate * 0.45) continue

                val omega = 2.0 * PI * freq / effectiveRate
                val coeff = 2.0 * cos(omega)
                var sPrev = 0.0
                var sPrev2 = 0.0
                var i = 0
                while (i < effectiveN) {
                    val sample = samples[startOffset + i * step].toDouble()
                    val s = sample + coeff * sPrev - sPrev2
                    sPrev2 = sPrev
                    sPrev = s
                    i++
                }
                val power = sPrev2 * sPrev2 + sPrev * sPrev - coeff * sPrev * sPrev2
                binEnergy += power.coerceAtLeast(0.0)
            }
            chroma[pitchClass] = binEnergy
        }

        val maxChroma = chroma.maxOrNull() ?: 0.0
        if (maxChroma <= 1e-6) return Triple(null, null, 0f)
        for (i in chroma.indices) chroma[i] /= maxChroma

        var bestKey = 0
        var bestIsMajor = true
        var bestCorr = -2.0

        for (shift in 0 until 12) {
            val majorCorr = pearsonCorrelation(chroma, MAJOR_PROFILE, shift)
            if (majorCorr > bestCorr) {
                bestCorr = majorCorr
                bestKey = shift
                bestIsMajor = true
            }
            val minorCorr = pearsonCorrelation(chroma, MINOR_PROFILE, shift)
            if (minorCorr > bestCorr) {
                bestCorr = minorCorr
                bestKey = shift
                bestIsMajor = false
            }
        }

        val confidence = ((bestCorr + 1.0) / 2.0).toFloat().coerceIn(0f, 1f)
        return if (bestCorr > 0.20) {
            Triple(bestKey, bestIsMajor, confidence)
        } else {
            Triple(null, null, confidence)
        }
    }

    private fun pearsonCorrelation(chroma: DoubleArray, profile: DoubleArray, shift: Int): Double {
        var meanC = 0.0
        var meanP = 0.0
        for (i in 0 until 12) {
            meanC += chroma[(i + shift).mod(12)]
            meanP += profile[i]
        }
        meanC /= 12.0
        meanP /= 12.0

        var num = 0.0
        var denC = 0.0
        var denP = 0.0
        for (i in 0 until 12) {
            val dc = chroma[(i + shift).mod(12)] - meanC
            val dp = profile[i] - meanP
            num += dc * dp
            denC += dc * dc
            denP += dp * dp
        }
        val denom = sqrt(denC * denP)
        return if (denom > 1e-12) num / denom else 0.0
    }
}
