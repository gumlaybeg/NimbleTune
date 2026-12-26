/*
 * Copyright (C) 2025-2026 NimbleTune Project
 *
 * SPDX-License-Identifier: GPL-3.0
 */
package com.gumlaybeg.nimbletune.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.gumlaybeg.nimbletune.constants.AudioQuality
import com.gumlaybeg.nimbletune.utils.potoken.PoTokenGenerator
import com.music.innertube.YouTube
import com.music.innertube.models.IpVersion
import com.music.innertube.models.Thumbnail
import com.music.innertube.models.Thumbnails
import com.music.innertube.models.response.PlayerResponse
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.InnerTubeLogEvent
import com.metrolist.innertubex.InnerTubeLogLevel
import com.metrolist.innertubex.InnerTubeLogger
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.AudioQuality as TubeXAudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.ExtractedStream
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.StreamResolveException
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.TokenProviderCapabilities
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.extraction.strategy.PoTokenProviderKind
import com.metrolist.innertubex.models.YouTubeLocale
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import okhttp3.Dns
import timber.log.Timber
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

/** Stream extraction entry point backed by InnerTubeX. */
object TubeXPlayer {
    private const val TAG = "TubeXPlayer"
    private const val PREFS_NAME = "tubex_player_prefs"
    private const val PREF_PREMIUM_STATUS = "premium_status"
    private const val PREF_PREMIUM_COOKIE_HASH = "premium_cookie_hash"
    private const val PREF_COOLING_AUDIO_CLIENTS = "cooling_audio_clients"
    private const val PREF_COOLING_VIDEO_CLIENTS = "cooling_video_clients"
    private const val STREAM_CLIENT_FAILURE_TTL_MS = 5 * 60 * 1000L
    private const val DEFAULT_STREAM_TTL_SECONDS = 5 * 60
    private const val POTOKEN_WARMUP_VIDEO_ID = "jNQXAC9IVRw"
    private const val PREMIUM_PROBE_TIMEOUT_MS = 4_000L

    @Volatile
    private var applicationContext: Context? = null

    @Volatile
    private var currentBundle: ExtractionBundle? = null
    private val bundleMutex = Mutex()
    private val streamClientFailures = ConcurrentHashMap<String, FailedStreamClients>()
    // googlevideo loves handing out 403s past 1MiB to the same clients over and over, so remember who shit the bed
    private val recentVideoClientRefusals = ConcurrentHashMap<String, Long>()
    private val recentAudioClientRefusals = ConcurrentHashMap<String, Long>()
    private const val VIDEO_CLIENT_COOLDOWN_MS = 20 * 60 * 1000L
    private const val AUDIO_CLIENT_COOLDOWN_MS = 20 * 60 * 1000L
    private const val MAX_PRE_EXCLUDED_VIDEO_CLIENTS = 3
    private val videoResolveLocks = ConcurrentHashMap<String, Mutex>()
    private val recentVideoResults = ConcurrentHashMap<String, RecentVideoResult>()
    private const val RECENT_VIDEO_RESULT_TTL_MS = 10_000L
    // match both unplayable and bot-check login_required so dead clients get benched immediately
    private val CLIENT_REJECTED_REGEX = Regex("""->\s*([A-Z0-9_]+):\s*(?:UNPLAYABLE|LOGIN_REQUIRED)""")

    private val clientProfilesByVideo = ConcurrentHashMap<String, String>()
    private const val CPN_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private val cpnRandom = SecureRandom()

    // innertubex stopped exporting this helper so roll our own damn 16-char youtube nonce
    private fun generateClientPlaybackNonce(): String =
        String(CharArray(16) { CPN_ALPHABET[cpnRandom.nextInt(CPN_ALPHABET.length)] })

    private data class RecentVideoResult(
        val data: PlaybackData,
        val resolvedAtMs: Long,
    )

    private fun recordStreamProfile(videoId: String, clientName: String, profileId: String) {
        if (clientName.isNotBlank() && profileId.isNotBlank()) {
            clientProfilesByVideo["$videoId:$clientName"] = profileId
        }
    }

    private fun parseCoolingPrefs(raw: String?, ttlMs: Long, nowMs: Long): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, Long>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return@forEach
            val client = parts[0].trim().uppercase(java.util.Locale.ROOT)
            val ts = parts[1].trim().toLongOrNull() ?: return@forEach
            if (client.isNotEmpty() && client != "VISIONOS" && (nowMs - ts) in 0 until ttlMs) {
                result[client] = ts
            }
        }
        return result
    }

    private fun encodeCoolingPrefs(map: Map<String, Long>, ttlMs: Long, nowMs: Long): String =
        map.entries
            .filter { (client, ts) ->
                client.isNotEmpty() && client != "VISIONOS" && (nowMs - ts) in 0 until ttlMs
            }
            .joinToString(",") { "${it.key}:${it.value}" }

    private fun loadPersistedClientCooldowns(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        parseCoolingPrefs(prefs.getString(PREF_COOLING_AUDIO_CLIENTS, null), AUDIO_CLIENT_COOLDOWN_MS, now)
            .forEach { (client, ts) -> recentAudioClientRefusals.putIfAbsent(client, ts) }
        parseCoolingPrefs(prefs.getString(PREF_COOLING_VIDEO_CLIENTS, null), VIDEO_CLIENT_COOLDOWN_MS, now)
            .forEach { (client, ts) -> recentVideoClientRefusals.putIfAbsent(client, ts) }
    }

    private fun persistAudioCooldowns(nowMs: Long = System.currentTimeMillis()) {
        val ctx = applicationContext ?: return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_COOLING_AUDIO_CLIENTS, encodeCoolingPrefs(recentAudioClientRefusals, AUDIO_CLIENT_COOLDOWN_MS, nowMs))
            .apply()
    }

    private fun persistVideoCooldowns(nowMs: Long = System.currentTimeMillis()) {
        val ctx = applicationContext ?: return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_COOLING_VIDEO_CLIENTS, encodeCoolingPrefs(recentVideoClientRefusals, VIDEO_CLIENT_COOLDOWN_MS, nowMs))
            .apply()
    }

    fun markAudioClientCooling(clientName: String, nowMs: Long = System.currentTimeMillis()) {
        val normalized = clientName.trim().uppercase(java.util.Locale.ROOT)
        if (normalized.isEmpty() || normalized == "VISIONOS") return
        val prev = recentAudioClientRefusals.put(normalized, nowMs)
        if (prev == null || (nowMs - prev) > 30_000L) {
            persistAudioCooldowns(nowMs)
        }
    }

    private fun markVideoClientCooling(clientName: String, nowMs: Long = System.currentTimeMillis()) {
        val normalized = clientName.trim().uppercase(java.util.Locale.ROOT)
        if (normalized.isEmpty() || normalized == "VISIONOS") return
        val prev = recentVideoClientRefusals.put(normalized, nowMs)
        if (prev == null || (nowMs - prev) > 30_000L) {
            persistVideoCooldowns(nowMs)
        }
    }

    private fun activeCoolingAudioClients(nowMs: Long = System.currentTimeMillis()): Set<String> {
        val expired = mutableListOf<String>()
        val active = mutableSetOf<String>()
        recentAudioClientRefusals.forEach { (client, failedAt) ->
            if ((nowMs - failedAt) !in 0 until AUDIO_CLIENT_COOLDOWN_MS) {
                expired += client
            } else {
                active += client
            }
        }
        if (expired.isNotEmpty()) {
            expired.forEach { recentAudioClientRefusals.remove(it) }
            persistAudioCooldowns(nowMs)
        }
        return active
    }
    private val urlHeadersCache: MutableMap<String, Map<String, String>> =
        java.util.Collections.synchronizedMap(
            object : LinkedHashMap<String, Map<String, String>>(256, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<String, String>>?): Boolean =
                    size > 250
            }
        )

    private data class FailedStreamClients(
        val clientNames: Set<String>,
        val failedAtMs: Long,
    )

    @Volatile
    var disabledStreamClients: Set<String> = emptySet()

    @Volatile
    private var lastKnownCookie: String? = null

    @Volatile
    private var isAccountPremiumConfirmed: Boolean? = null

    private fun loadCachedPremiumStatus(cookie: String?): Boolean? {
        val ctx = applicationContext ?: return null
        if (cookie.isNullOrBlank()) return null
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(PREF_PREMIUM_STATUS)) return null
        val storedHash = prefs.getInt(PREF_PREMIUM_COOKIE_HASH, 0)
        return if (storedHash == cookie.hashCode()) prefs.getBoolean(PREF_PREMIUM_STATUS, false) else null
    }

    private fun saveCachedPremiumStatus(cookie: String?, isPremium: Boolean) {
        val ctx = applicationContext ?: return
        if (cookie.isNullOrBlank()) return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(PREF_PREMIUM_COOKIE_HASH, cookie.hashCode())
            .putBoolean(PREF_PREMIUM_STATUS, isPremium)
            .apply()
    }

    private val httpClient = HttpClient(OkHttp) {
        engine {
            config {
                dns(object : Dns {
                    override fun lookup(hostname: String): List<InetAddress> {
                        val addresses = Dns.SYSTEM.lookup(hostname)
                        return when (YouTube.ipVersion) {
                            IpVersion.IPV4 -> addresses.filterIsInstance<Inet4Address>().ifEmpty { addresses }
                            IpVersion.IPV6 -> addresses.filterIsInstance<Inet6Address>().ifEmpty { addresses }
                            IpVersion.AUTO -> {
                                val ipv4 = addresses.filterIsInstance<Inet4Address>()
                                val ipv6 = addresses.filterIsInstance<Inet6Address>()
                                ipv4 + ipv6
                            }
                        }
                    }
                })
                proxySelector(object : ProxySelector() {
                    override fun select(uri: URI?): List<Proxy> = listOf(YouTube.proxy ?: Proxy.NO_PROXY)
                    override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {}
                })
                proxyAuthenticator { _, response ->
                    YouTube.proxyAuth?.let { auth ->
                        response.request.newBuilder()
                            .header("Proxy-Authorization", auth)
                            .build()
                    }
                }
            }
        }
        expectSuccess = false
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    explicitNulls = false
                    encodeDefaults = true
                }
            )
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 60_000
        }
    }

    private val logger = InnerTubeLogger { event ->
        val details = event.details.entries.joinToString(prefix = " [", postfix = "]") { "${it.key}=${it.value}" }
        val message = event.message + details.takeUnless { event.details.isEmpty() }.orEmpty()
        when (event.level) {
            InnerTubeLogLevel.DEBUG -> {
                Timber.tag(event.tag).d(message)
            }
            InnerTubeLogLevel.INFO -> {
                Timber.tag(event.tag).i(message)
                DebugLogManager.logInfo(event.tag, message)
            }
            InnerTubeLogLevel.WARN -> {
                val isOfflineDns = message.contains("UnknownHostException", ignoreCase = true) ||
                    message.contains("Unable to resolve host", ignoreCase = true)
                if (isOfflineDns) {
                    Timber.tag(event.tag).d(message)
                    return@InnerTubeLogger
                }
                Timber.tag(event.tag).w(message)
                DebugLogManager.logWarn(event.tag, message)
                CLIENT_REJECTED_REGEX.find(message)?.groupValues?.getOrNull(1)?.let { rejectedClient ->
                    if (!rejectedClient.equals("VISIONOS", ignoreCase = true)) {
                        val now = System.currentTimeMillis()
                        markAudioClientCooling(rejectedClient, now)
                        markVideoClientCooling(rejectedClient, now)
                    }
                }
            }
            InnerTubeLogLevel.ERROR -> {
                val isOfflineDns = message.contains("UnknownHostException", ignoreCase = true) ||
                    message.contains("Unable to resolve host", ignoreCase = true)
                if (isOfflineDns) {
                    Timber.tag(event.tag).d(message)
                    return@InnerTubeLogger
                }
                Timber.tag(event.tag).e(message)
                DebugLogManager.logError(event.tag, message)
            }
        }
    }

    val innerTube = InnerTube(httpClient, logger = logger)

    @Synchronized
    fun initialize(context: Context) {
        if (applicationContext == null) {
            val appCtx = context.applicationContext
            applicationContext = appCtx
            // reload benched clients so restarting the app doesn't immediately faceplant into the same 403s
            loadPersistedClientCooldowns(appCtx)
        }
    }

    private fun syncYouTubeContext() {
        innerTube.cookie = YouTube.cookie
        innerTube.visitorData = YouTube.visitorData
        innerTube.locale = YouTubeLocale(
            gl = YouTube.locale.gl,
            hl = YouTube.locale.hl,
        )
    }

    fun getHeadersForUrl(url: String): Map<String, String>? = urlHeadersCache[url]

    /**
     * Largest single byte-range googlevideo reliably serves for the client baked into [url].
     * ANDROID_VR, IOS, IOS_MUSIC, VISIONOS, and TVHTML5_SIMPLY* cap out at 512 KiB; other googlevideo URLs use 1 MiB.
     */
    fun rangeBytesFor(url: String): Long {
        val parsed = try {
            URI(url)
        } catch (_: Exception) {
            return Long.MAX_VALUE
        }
        val host = parsed.host?.lowercase(java.util.Locale.ROOT) ?: return Long.MAX_VALUE
        if (!host.endsWith("googlevideo.com")) return Long.MAX_VALUE
        val clientParam = parsed.rawQuery
            ?.split('&')
            ?.firstOrNull { it.startsWith("c=") }
            ?.substringAfter('=')
            ?.uppercase(java.util.Locale.ROOT)
        return if (
            clientParam == "ANDROID_VR" ||
            clientParam == "IOS" ||
            clientParam == "IOS_MUSIC" ||
            clientParam == "VISIONOS" ||
            clientParam?.startsWith("TVHTML5_SIMPLY") == true
        ) {
            NARROW_RANGE_BYTES
        } else {
            STANDARD_RANGE_BYTES
        }
    }

    private const val STANDARD_RANGE_BYTES = 1024L * 1024L
    private const val NARROW_RANGE_BYTES = 512L * 1024L

    private fun trackUrlHeaders(url: String, headers: Map<String, String>) {
        if (headers.isNotEmpty()) {
            urlHeadersCache[url] = headers
        }
    }

    suspend fun prewarm() {
        if (applicationContext == null) return
        syncYouTubeContext()
        runCatching { bundle().extractor.prewarm() }
        runCatching { prewarmPoToken() }

        try {
            val cookie = YouTube.cookie
            val isLoggedIn = !cookie.isNullOrBlank()
            if (isLoggedIn) {
                lastKnownCookie = cookie
                if (isAccountPremiumConfirmed == null) {
                    isAccountPremiumConfirmed = loadCachedPremiumStatus(cookie)
                }
            }
            if (isLoggedIn && isAccountPremiumConfirmed == null) {
                val candidate = withTimeoutOrNull(PREMIUM_PROBE_TIMEOUT_MS) {
                    bundle().extractor.extract(
                        videoId = POTOKEN_WARMUP_VIDEO_ID,
                        hints = ContentHints(playbackClientOverrideId = "WEB_REMIX").withPremium(true),
                        excludedClients = disabledStreamClients,
                        audioQuality = TubeXAudioQuality.HIGH,
                    )
                }
                val detected = candidate != null && (candidate.itag == 141 || (candidate.bitrate ?: 0) >= 250_000)
                isAccountPremiumConfirmed = detected
                saveCachedPremiumStatus(cookie, detected)
            }
            if (isAccountPremiumConfirmed != true) {
                bundle().extractor.extract(
                    videoId = POTOKEN_WARMUP_VIDEO_ID,
                    hints = ContentHints(),
                    excludedClients = disabledStreamClients + "WEB_REMIX",
                    audioQuality = TubeXAudioQuality.AUTO,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
        contentHints: ContentHints = ContentHints(),
        allowBoundedRange: Boolean = false,
        preferAvoidClients: Set<String> = emptySet(),
    ): Result<PlaybackData> =
        try {
            syncYouTubeContext()

            val isHighQualityWanted = audioQuality != AudioQuality.LOW
            val cookie = YouTube.cookie
            val isUserLoggedIn = !cookie.isNullOrBlank()
            if (cookie != lastKnownCookie) {
                lastKnownCookie = cookie
                isAccountPremiumConfirmed = loadCachedPremiumStatus(cookie)
            } else if (isUserLoggedIn && isAccountPremiumConfirmed == null) {
                isAccountPremiumConfirmed = loadCachedPremiumStatus(cookie)
            }

            val failedClients = failedStreamClients(videoId)
            val isUploaded = contentHints.isUploaded == true ||
                playlistId == "MLPT" ||
                playlistId?.contains("MLPT") == true

            var stream: ExtractedStream? = null

            val shouldTryPremium =
                isHighQualityWanted &&
                    isUserLoggedIn &&
                    isAccountPremiumConfirmed != false &&
                    "WEB_REMIX" !in failedClients

            if (shouldTryPremium) {
                val premiumHints = contentHints.copy(
                    isUploaded = isUploaded,
                    playbackClientOverrideId = "WEB_REMIX",
                ).withStreamCapabilities(
                    allowHls = false,
                    allowSabr = false,
                    allowBoundedRange = allowBoundedRange,
                ).withPremium(true)

                try {
                    val extractor = bundle().extractor
                    val candidate = if (isAccountPremiumConfirmed == true) {
                        extractor.extract(
                            videoId = videoId,
                            hints = premiumHints,
                            excludedClients = failedClients + disabledStreamClients,
                            audioQuality = TubeXAudioQuality.HIGH,
                            clientPlaybackNonce = generateClientPlaybackNonce(),
                        )
                    } else {
                        withTimeoutOrNull(PREMIUM_PROBE_TIMEOUT_MS) {
                            extractor.extract(
                                videoId = videoId,
                                hints = premiumHints,
                                excludedClients = failedClients + disabledStreamClients,
                                audioQuality = TubeXAudioQuality.HIGH,
                                clientPlaybackNonce = generateClientPlaybackNonce(),
                            )
                        }
                    }
                    if (candidate != null && (candidate.itag == 141 || (candidate.bitrate ?: 0) >= 250_000)) {
                        isAccountPremiumConfirmed = true
                        saveCachedPremiumStatus(cookie, true)
                        stream = candidate
                        Timber.tag(TAG).i(
                            "Extracted Premium 256+ kbps stream for $videoId (client=${candidate.clientName}, itag=${candidate.itag}, bitrate=${candidate.bitrate})"
                        )
                    } else {
                        if (candidate != null) {
                            isAccountPremiumConfirmed = false
                            saveCachedPremiumStatus(cookie, false)
                            Timber.tag(TAG).d(
                                "WEB_REMIX returned non-premium stream (itag=${candidate.itag}, bitrate=${candidate.bitrate}); falling back"
                            )
                        }
                        markStreamClientFailed(videoId, "WEB_REMIX")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.tag(TAG).w(e, "WEB_REMIX extraction failed for $videoId; falling back to standard extraction")
                    markStreamClientFailed(videoId, "WEB_REMIX")
                }
            }

            if (stream == null) {
                val standardHints = contentHints.copy(
                    isUploaded = isUploaded,
                ).withStreamCapabilities(
                    allowHls = false,
                    allowSabr = false,
                    allowBoundedRange = allowBoundedRange,
                )
                val baseExcludedClients = failedStreamClients(videoId) + disabledStreamClients + "WEB_REMIX"
                val effectiveAvoidClients = preferAvoidClients + activeCoolingAudioClients()
                val preferredExcluded = if (effectiveAvoidClients.isNotEmpty()) {
                    baseExcludedClients + effectiveAvoidClients
                } else {
                    baseExcludedClients
                }
                val extractor = bundle().extractor
                val extracted = try {
                    extractor.extract(
                        videoId = videoId,
                        hints = standardHints,
                        excludedClients = preferredExcluded,
                        audioQuality = audioQuality.toTubeX(connectivityManager),
                        clientPlaybackNonce = generateClientPlaybackNonce(),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (effectiveAvoidClients.isEmpty()) throw e
                    Timber.tag(TAG).d(e, "Preferred clients failed for $videoId; retrying with cooled clients allowed")
                    extractor.extract(
                        videoId = videoId,
                        hints = standardHints,
                        excludedClients = baseExcludedClients,
                        audioQuality = audioQuality.toTubeX(connectivityManager),
                        clientPlaybackNonce = generateClientPlaybackNonce(),
                    )
                }
                stream = requireNotNull(extracted) { "innertubex returned no playable stream" }
            }

            check(stream.sabrBootstrap == null) { "SABR is not supported by this playback engine" }
            recordStreamProfile(videoId, stream.clientName, stream.profileId)
            val playbackData = stream.toPlaybackData()
            trackUrlHeaders(playbackData.streamUrl, playbackData.streamHeaders)
            Result.success(playbackData)
        } catch (error: CancellationException) {
            throw error
        } catch (error: StreamResolveException) {
            val cause = error.cause
            Result.failure(
                if (error.reason == StreamResolveException.Reason.NETWORK && cause != null) {
                    cause
                } else {
                    error
                },
            )
        } catch (error: Exception) {
            Result.failure(error)
        }

    fun resolveAdaptiveVideoMaxHeight(context: Context): Int {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return 720
        val network = cm.activeNetwork ?: return 360
        val caps = cm.getNetworkCapabilities(network) ?: return 360
        val isMetered = cm.isActiveNetworkMetered
        val downKbps = caps.linkDownstreamBandwidthKbps
        return when {
            !isMetered && downKbps >= 8_000 -> 1080
            !isMetered || downKbps >= 3_500 -> 720
            downKbps >= 1_500 -> 480
            else -> 360
        }
    }

    suspend fun resolveVideoStream(
        videoId: String,
        maxHeight: Int = 720,
    ): Result<PlaybackData> {
        val lockKey = "$videoId:$maxHeight"
        val mutex = videoResolveLocks.computeIfAbsent(lockKey) { Mutex() }
        // stop firing two identical video probes 10ms apart and getting double-slapped with 403s
        return mutex.withLock {
            val cached = recentVideoResults[lockKey]
            val nowCheck = System.currentTimeMillis()
            if (cached != null && (nowCheck - cached.resolvedAtMs) in 0 until RECENT_VIDEO_RESULT_TTL_MS) {
                return@withLock Result.success(cached.data)
            }
            resolveVideoStreamInternal(videoId, maxHeight).also { res ->
                res.getOrNull()?.let { data ->
                    recentVideoResults[lockKey] = RecentVideoResult(data, System.currentTimeMillis())
                }
            }
        }
    }

    private suspend fun resolveVideoStreamInternal(
        videoId: String,
        maxHeight: Int = 720,
    ): Result<PlaybackData> {
        syncYouTubeContext()
        val nowMs = System.currentTimeMillis()
        val preExcluded = recentVideoClientRefusals.entries
            .filter { (nowMs - it.value) in 0 until VIDEO_CLIENT_COOLDOWN_MS }
            .sortedByDescending { it.value }
            .take(MAX_PRE_EXCLUDED_VIDEO_CLIENTS)
            .map { it.key }
        if (preExcluded.isNotEmpty()) {
            preExcluded.forEach { client -> markStreamClientFailed(videoId, client, nowMs) }
        }
        var clearedPreExcluded = false
        var lastRefusalReason: String? = null
        val videoHints = ContentHints(
            wantVideo = true,
            maxVideoHeight = maxHeight,
        ).withStreamCapabilities(
            allowHls = false,
            allowSabr = false,
            allowBoundedRange = true,
        )
        repeat(MAX_VIDEO_PROBE_ATTEMPTS) { attempt ->
            val excluded = failedStreamClients(videoId) + disabledStreamClients
            var result = extractVideoPlaybackData(videoId, videoHints, excluded)
            if (result.isFailure && preExcluded.isNotEmpty() && !clearedPreExcluded) {
                // oops we cooled off too many clients, wipe the slate and let innertubex try them all once
                clearedPreExcluded = true
                clearStreamClientFailures(videoId)
                result = extractVideoPlaybackData(videoId, videoHints, disabledStreamClients)
            }
            val data = result.getOrNull() ?: return result
            trackUrlHeaders(data.streamUrl, data.streamHeaders)

            val rawMime = data.format.mimeType.substringBefore(';').trim()
            if (rawMime.isNotBlank() && !rawMime.startsWith("video/", ignoreCase = true)) {
                val reason = "non-video mime ($rawMime)"
                DebugLogManager.logWarn(TAG, "[$videoId] Rejecting video client ${data.streamClient}: $reason")
                markStreamClientFailed(videoId, data.streamClient)
                if (attempt == 0) refreshAfterStreamRejection()
                lastRefusalReason = reason
                return@repeat
            }

            when (val probe = YTPlayerUtils.probeVideoStream(data.streamUrl, data.streamHeaders, data.format.contentLength)) {
                is YTPlayerUtils.VideoProbeResult.Refused -> {
                    // keep a single warning here because timber already pipes straight into DebugLogManager
                    DebugLogManager.logWarn(
                        TAG,
                        "[$videoId] Video client ${data.streamClient} failed pre-flight probe (${probe.reason}); rotating client",
                    )
                    if (!data.streamClient.equals("VISIONOS", ignoreCase = true) && probe.reason.contains("403")) {
                        markVideoClientCooling(data.streamClient, System.currentTimeMillis())
                    }
                    markStreamClientFailed(videoId, data.streamClient)
                    if (attempt == 0) refreshAfterStreamRejection()
                    lastRefusalReason = probe.reason
                }
                YTPlayerUtils.VideoProbeResult.Ok,
                YTPlayerUtils.VideoProbeResult.Inconclusive -> {
                    if (recentVideoClientRefusals.remove(data.streamClient) != null) {
                        persistVideoCooldowns()
                    }
                    return Result.success(data)
                }
            }
        }
        return Result.failure(IOException("Video stream refused across clients (${lastRefusalReason ?: "unknown"})"))
    }

    private suspend fun extractVideoPlaybackData(
        videoId: String,
        hints: ContentHints,
        excludedClients: Set<String>,
    ): Result<PlaybackData> =
        try {
            val stream = bundle().extractor.extract(
                videoId = videoId,
                hints = hints,
                excludedClients = excludedClients,
                audioQuality = TubeXAudioQuality.LOW,
                clientPlaybackNonce = generateClientPlaybackNonce(),
            ) ?: return Result.failure(IOException("innertubex returned no playable video stream for $videoId"))
            if (stream.videoUrl.isNullOrBlank()) {
                return Result.failure(IOException("innertubex returned no video URL for $videoId"))
            }
            recordStreamProfile(videoId, stream.clientName, stream.profileId)
            Result.success(stream.toVideoPlaybackData())
        } catch (error: CancellationException) {
            throw error
        } catch (error: StreamResolveException) {
            val cause = error.cause
            Result.failure(
                if (error.reason == StreamResolveException.Reason.NETWORK && cause != null) {
                    cause
                } else {
                    error
                },
            )
        } catch (error: Exception) {
            Result.failure(error)
        }

    private const val MAX_VIDEO_PROBE_ATTEMPTS = 4

    fun markStreamClientFailed(
        videoId: String,
        clientName: String,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val profileId = clientProfilesByVideo["$videoId:$clientName"]
        recentVideoResults.keys.removeIf { it.startsWith("$videoId:") }
        streamClientFailures.compute(videoId) { _, failures ->
            val updated = buildSet {
                addAll(failures?.clientNames.orEmpty())
                add(clientName)
                if (!profileId.isNullOrBlank()) add(profileId)
            }
            FailedStreamClients(updated, nowMs)
        }
    }

    fun clearStreamClientFailures(videoId: String? = null) {
        if (videoId == null) {
            streamClientFailures.clear()
            recentVideoResults.clear()
            clientProfilesByVideo.clear()
        } else {
            streamClientFailures.remove(videoId)
            recentVideoResults.keys.removeIf { it.startsWith("$videoId:") }
            clientProfilesByVideo.keys.removeIf { it.startsWith("$videoId:") }
        }
    }

    suspend fun refreshAfterStreamRejection(): Boolean =
        runCatching { bundle().cipherService.refreshAfterStreamRejection() }.getOrDefault(false)

    fun failedStreamClients(
        videoId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Set<String> {
        val failures = streamClientFailures[videoId] ?: return emptySet()
        if ((nowMs - failures.failedAtMs) !in 0 until STREAM_CLIENT_FAILURE_TTL_MS) {
            streamClientFailures.remove(videoId, failures)
            return emptySet()
        }
        return failures.clientNames
    }

    private suspend fun bundle(): ExtractionBundle {
        val currentGeneration = 0L
        currentBundle?.let { return it }
        return bundleMutex.withLock {
            currentBundle?.let { return@withLock it }
            try {
                currentBundle?.cipherService?.dispose()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.log(
                    InnerTubeLogEvent(
                        level = InnerTubeLogLevel.WARN,
                        tag = TAG,
                        message = "old cipher disposal failed",
                        details = mapOf("exceptionType" to (error::class.simpleName ?: "unknown")),
                    ),
                )
            }

            val remoteStore = RemotePlayerConfigStore(httpClient, configRepository, logger)
            val cipherService = YouTubeCipherService(httpClient, remoteStore, logger)
            val extractor = InnerTubeExtractor(
                configParser = YtConfigParserImpl(
                    httpClient,
                    innerTube,
                    remoteStore,
                    logger,
                ),
                cipherService = cipherService,
                innerTube = innerTube,
                tokenProvider = tokenProvider,
                logger = logger,
            )
            ExtractionBundle(currentGeneration, cipherService, extractor).also { currentBundle = it }
        }
    }

    private val configRepository: PlayerConfigRepository by lazy {
        AndroidPlayerConfigRepository()
    }

    private val poTokenGenerator: PoTokenGenerator by lazy {
        PoTokenGenerator(requireNotNull(applicationContext) { "TubeXPlayer is not initialized" })
    }

    private val tokenProvider = object : TokenProvider {
        override val capabilities = TokenProviderCapabilities(
            providers = setOf(PoTokenProviderKind.WEB_BOTGUARD),
            usesWebView = true,
        )

        override suspend fun getPoToken(
            videoId: String,
            visitorData: String,
            cookie: String?,
        ): PoTokenResult? {
            val effectiveVisitorData = visitorData.ifBlank {
                innerTube.visitorData ?: YouTube.visitorData.orEmpty()
            }
            if (effectiveVisitorData.isBlank()) return null
            return poTokenGenerator.getWebClientPoToken(videoId, effectiveVisitorData)?.let { token ->
                PoTokenResult(
                    playerRequestToken = token.playerRequestPoToken,
                    streamingDataToken = token.streamingDataPoToken,
                    visitorData = effectiveVisitorData,
                )
            }
        }

        override suspend fun close() {
            poTokenGenerator.close()
        }
    }

    private suspend fun prewarmPoToken() {
        val visitorData = innerTube.visitorData ?: YouTube.visitorData
        if (!visitorData.isNullOrBlank()) {
            poTokenGenerator.getWebClientPoToken(POTOKEN_WARMUP_VIDEO_ID, visitorData)
        }
    }

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val playbackTracking: PlayerResponse.PlaybackTracking?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val streamClient: String,
        val streamHeaders: Map<String, String>,
        val requireBoundedRange: Boolean,
        val rangeChunkSizeBytes: Long,
        val useRangeChunks: Boolean,
    )

    private data class ExtractionBundle(
        val transportGeneration: Long,
        val cipherService: YouTubeCipherService,
        val extractor: InnerTubeExtractor,
    )

    private class AndroidPlayerConfigRepository : PlayerConfigRepository {
        override val enabled: Boolean = false
        override val sourceUrl: String = ""
        override val defaultSourceUrl: String = ""
        override var cachedJson: String = ""
        override var cachedAtMs: Long = 0L
        override var cachedSourceUrl: String = ""
        override var cachedEtag: String = ""
    }

    private fun AudioQuality.toTubeX(connectivityManager: ConnectivityManager): TubeXAudioQuality =
        when (this) {
            AudioQuality.HIGH -> TubeXAudioQuality.HIGH
            AudioQuality.LOW -> TubeXAudioQuality.LOW
            AudioQuality.AUTO -> NetworkStreamingProfile.current(connectivityManager).autoQuality
        }

    @OptIn(kotlin.time.ExperimentalTime::class)
    private fun ExtractedStream.toPlaybackData(): PlaybackData {
        val metadata = mediaMetadata
        val tracking = playbackTracking
        val fullMimeType = if (codecs.isNullOrBlank()) {
            mimeType.orEmpty()
        } else {
            "${mimeType.orEmpty()}; codecs=\"$codecs\""
        }
        return PlaybackData(
            audioConfig = if (loudnessDb != null || perceptualLoudnessDb != null) {
                PlayerResponse.PlayerConfig.AudioConfig(loudnessDb, perceptualLoudnessDb)
            } else {
                null
            },
            videoDetails = metadata?.let {
                PlayerResponse.VideoDetails(
                    videoId = videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId.orEmpty(),
                    lengthSeconds = it.durationSeconds?.toString().orEmpty(),
                    musicVideoType = it.musicVideoType,
                    viewCount = it.viewCount,
                    thumbnail = Thumbnails(
                        it.thumbnails.map { thumbnail ->
                            Thumbnail(thumbnail.url, thumbnail.width, thumbnail.height)
                        },
                    ),
                )
            },
            playbackTracking = tracking?.let {
                PlayerResponse.PlaybackTracking(
                    videostatsPlaybackUrl = it.playbackUrl?.let(PlayerResponse.PlaybackTracking::VideostatsPlaybackUrl),
                    videostatsWatchtimeUrl = it.watchtimeUrl?.let(PlayerResponse.PlaybackTracking::VideostatsWatchtimeUrl),
                    atrUrl = null,
                )
            },
            format = PlayerResponse.StreamingData.Format(
                itag = itag,
                url = audioUrl,
                mimeType = fullMimeType,
                bitrate = bitrate ?: 0,
                width = null,
                height = null,
                contentLength = contentLengthBytes,
                quality = "",
                fps = null,
                qualityLabel = null,
                averageBitrate = bitrate,
                audioQuality = null,
                approxDurationMs = metadata?.durationSeconds?.times(1000)?.toString(),
                audioSampleRate = sampleRate,
                audioChannels = null,
                loudnessDb = loudnessDb,
                lastModified = null,
                signatureCipher = null,
                cipher = null,
                audioTrack = null,
            ),
            streamUrl = audioUrl,
            streamExpiresInSeconds = expiresAt
                ?.let { ((it.toEpochMilliseconds() - System.currentTimeMillis()) / 1000L).toInt() }
                ?.coerceAtLeast(1)
                ?: DEFAULT_STREAM_TTL_SECONDS,
            streamClient = clientName,
            streamHeaders = headers,
            requireBoundedRange = this.requireBoundedRange,
            rangeChunkSizeBytes = this.rangeChunkSizeBytes,
            useRangeChunks = this.useRangeChunks,
        )
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    private fun ExtractedStream.toVideoPlaybackData(): PlaybackData {
        val resolvedVideoUrl = requireNotNull(videoUrl)
        val metadata = mediaMetadata
        val tracking = playbackTracking
        val baseMime = videoMimeType.orEmpty().ifBlank { "video/mp4" }
        val fullVideoMime = if (videoCodecs.isNullOrBlank()) {
            baseMime
        } else {
            "$baseMime; codecs=\"$videoCodecs\""
        }
        return PlaybackData(
            audioConfig = if (loudnessDb != null || perceptualLoudnessDb != null) {
                PlayerResponse.PlayerConfig.AudioConfig(loudnessDb, perceptualLoudnessDb)
            } else {
                null
            },
            videoDetails = metadata?.let {
                PlayerResponse.VideoDetails(
                    videoId = videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId.orEmpty(),
                    lengthSeconds = it.durationSeconds?.toString().orEmpty(),
                    musicVideoType = it.musicVideoType,
                    viewCount = it.viewCount,
                    thumbnail = Thumbnails(
                        it.thumbnails.map { thumbnail ->
                            Thumbnail(thumbnail.url, thumbnail.width, thumbnail.height)
                        },
                    ),
                )
            },
            playbackTracking = tracking?.let {
                PlayerResponse.PlaybackTracking(
                    videostatsPlaybackUrl = it.playbackUrl?.let(PlayerResponse.PlaybackTracking::VideostatsPlaybackUrl),
                    videostatsWatchtimeUrl = it.watchtimeUrl?.let(PlayerResponse.PlaybackTracking::VideostatsWatchtimeUrl),
                    atrUrl = null,
                )
            },
            format = PlayerResponse.StreamingData.Format(
                itag = 0,
                url = resolvedVideoUrl,
                mimeType = fullVideoMime,
                bitrate = 0,
                width = videoWidth,
                height = videoHeight,
                contentLength = null,
                quality = "",
                fps = null,
                qualityLabel = videoHeight?.let { "${it}p" },
                averageBitrate = null,
                audioQuality = null,
                approxDurationMs = metadata?.durationSeconds?.times(1000)?.toString(),
                audioSampleRate = null,
                audioChannels = null,
                loudnessDb = loudnessDb,
                lastModified = null,
                signatureCipher = null,
                cipher = null,
                audioTrack = null,
            ),
            streamUrl = resolvedVideoUrl,
            streamExpiresInSeconds = expiresAt
                ?.let { ((it.toEpochMilliseconds() - System.currentTimeMillis()) / 1000L).toInt() }
                ?.coerceAtLeast(1)
                ?: DEFAULT_STREAM_TTL_SECONDS,
            streamClient = clientName,
            streamHeaders = headers,
            requireBoundedRange = this.requireBoundedRange,
            rangeChunkSizeBytes = this.rangeChunkSizeBytes,
            useRangeChunks = this.useRangeChunks,
        )
    }
}
