/*
 * Copyright (C) 2025-2026 NimbleTune Project
 *
 * SPDX-License-Identifier: GPL-3.0
 *
 * For any other attributions, refer to the git commit history
 */

package com.gumlaybeg.nimbletune.utils

import android.net.ConnectivityManager
import android.util.Log
import com.gumlaybeg.nimbletune.App
import androidx.media3.common.PlaybackException
import com.gumlaybeg.nimbletune.constants.AudioQuality
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.utils.potoken.PoTokenGenerator
import com.gumlaybeg.nimbletune.utils.potoken.PoTokenResult
import com.music.innertube.NewPipeExtractor
import com.music.innertube.YouTube
import com.music.innertube.models.YouTubeClient
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_CREATOR
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_MUSIC
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_NO_SDK
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_TESTSUITE
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_UNPLUGGED
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_43_32
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_61_48
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_65_10
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_NO_AUTH
import com.music.innertube.models.YouTubeClient.Companion.IOS
import com.music.innertube.models.YouTubeClient.Companion.IOS_MUSIC
import com.music.innertube.models.YouTubeClient.Companion.IPADOS
import com.music.innertube.models.YouTubeClient.Companion.MOBILE
import com.music.innertube.models.YouTubeClient.Companion.MWEB
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5_SIMPLY
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5_SIMPLY_EMBEDDED_PLAYER
import com.music.innertube.models.YouTubeClient.Companion.VISIONOS
import com.music.innertube.models.YouTubeClient.Companion.WEB
import com.music.innertube.models.YouTubeClient.Companion.WEB_CREATOR
import com.music.innertube.models.YouTubeClient.Companion.WEB_EMBEDDED
import com.music.innertube.models.YouTubeClient.Companion.WEB_MUSIC
import com.music.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.music.innertube.models.YouTubeClient.Companion.WEB_SAFARI
import com.music.innertube.models.response.PlayerResponse
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.SongItem
import com.music.innertube.models.IpVersion
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.TimeUnit

object YTPlayerUtils {

    private const val TAG = "YTPlayerUtils"
    private const val PLAYER_REQUEST_TIMEOUT_MS = 8_000L

    private val sharedConnectionPool = ConnectionPool(8, 5, TimeUnit.MINUTES)

    private val dynamicProxySelector = object : ProxySelector() {
        override fun select(uri: URI?): List<Proxy> = listOf(YouTube.proxy ?: Proxy.NO_PROXY)
        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {}
    }

    private val playbackDns = object : Dns {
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
    }

    private val httpClient = OkHttpClient.Builder()
        .proxySelector(dynamicProxySelector)
        .dns(playbackDns)
        .connectionPool(sharedConnectionPool)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private data class CachedPlayerResponseEntry(
        val client: YouTubeClient,
        val response: PlayerResponse,
        val webStreamingPot: String?,
        val cachedAtMs: Long,
    )

    private val poTokenGenerator by lazy { PoTokenGenerator(App.instance) }
    private val urlClientHints: MutableMap<String, YouTubeClient> =
        java.util.Collections.synchronizedMap(
            object : LinkedHashMap<String, YouTubeClient>(256, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, YouTubeClient>?): Boolean = size > 250
            }
        )
    private val cachedOkResponses = java.util.concurrent.ConcurrentHashMap<String, CachedPlayerResponseEntry>()
    private val failedAudioClients = java.util.concurrent.ConcurrentHashMap<String, MutableSet<String>>()
    private val lastResolvedAudioClient = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val failedVideoClients = java.util.concurrent.ConcurrentHashMap<String, MutableSet<String>>()
    private val lastResolvedVideoClient = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val audioUrlOrigin: MutableMap<String, Pair<String, String>> =
        java.util.Collections.synchronizedMap(
            object : LinkedHashMap<String, Pair<String, String>>(128, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<String, String>>?): Boolean =
                    size > 120
            }
        )

    private val resolvedFallbackIds: MutableMap<String, String> =
        java.util.Collections.synchronizedMap(
            object : LinkedHashMap<String, String>(128, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
                    size > 120
            }
        )

    private val YT_VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

    fun isLikelyYouTubeVideoId(id: String?): Boolean =
        !id.isNullOrBlank() && YT_VIDEO_ID_REGEX.matches(id)

    fun resolveTargetVideoId(rawId: String): String =
        resolvedFallbackIds[rawId] ?: rawId

    private val REFUSAL_CODES = setOf(403, 404, 410)
    private const val PROBE_TIMEOUT_SECONDS = 4L
    private const val AUTH_BOUNDARY_BYTES = 1024L * 1024L
    private const val PROBE_READ_BYTES = 8192L
    private const val MAX_AUDIO_PROBE_ATTEMPTS = 4
    private const val FAILED_FALLBACK_TTL_MS = 5 * 60 * 1000L
    private const val CLIENT_403_COOLDOWN_MS = 10 * 60 * 1000L
    private val failedFallbackSearches = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val coolingAudioClients = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun activeCoolingAudioClients(nowMs: Long = System.currentTimeMillis()): Set<String> {
        val expired = mutableListOf<String>()
        val active = mutableSetOf<String>()
        coolingAudioClients.forEach { (client, untilMs) ->
            if (untilMs <= nowMs) expired += client else active += client
        }
        expired.forEach { coolingAudioClients.remove(it) }
        return active
    }

    private fun coolAudioClient(clientName: String) {
        if (clientName.equals("VISIONOS", ignoreCase = true)) return
        coolingAudioClients[clientName] = System.currentTimeMillis() + CLIENT_403_COOLDOWN_MS
        TubeXPlayer.markAudioClientCooling(clientName)
    }

    private fun isFallbackSearchRecentlyFailed(videoId: String): Boolean {
        val failedAt = failedFallbackSearches[videoId] ?: return false
        if (System.currentTimeMillis() - failedAt > FAILED_FALLBACK_TTL_MS) {
            failedFallbackSearches.remove(videoId)
            return false
        }
        return true
    }

    private enum class AudioProbeVerdict {
        OK,
        REFUSED,
        UNREACHABLE,
    }

    private val audioProberClient: OkHttpClient by lazy {
        sharedPlaybackHttpClient.newBuilder()
            .connectTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    fun clearCachedVideoStream(videoId: String) {
        cachedOkResponses.remove(videoId)
    }

    fun markLastAudioClientFailed(videoId: String) {
        val clientName = lastResolvedAudioClient.remove(videoId) ?: return
        TubeXPlayer.markStreamClientFailed(videoId, clientName)
        failedAudioClients
            .getOrPut(videoId) { java.util.Collections.synchronizedSet(mutableSetOf()) }
            .add(clientName)
    }

    fun onAudioPlaybackRefused(url: String, responseCode: Int) {
        if (responseCode !in REFUSAL_CODES) return
        val host = url.toHttpUrlOrNull()?.host?.lowercase(java.util.Locale.ROOT) ?: return
        if (!host.endsWith("googlevideo.com")) return
        val (videoId, clientName) = audioUrlOrigin.remove(url) ?: return
        DebugLogManager.logWarn(TAG, "[$videoId] Audio URL refused mid-stream (HTTP $responseCode) for $clientName")
        TubeXPlayer.markStreamClientFailed(videoId, clientName)
        if (responseCode == 403) {
            coolAudioClient(clientName)
        }
        failedAudioClients
            .getOrPut(videoId) { java.util.Collections.synchronizedSet(mutableSetOf()) }
            .add(clientName)
    }

    fun markLastVideoClientFailed(videoId: String) {
        // Track video failures separately so a bad video stream never benches an audio client.
        val clientName = lastResolvedVideoClient.remove(videoId) ?: return
        failedVideoClients
            .getOrPut(videoId) { java.util.Collections.synchronizedSet(mutableSetOf()) }
            .add(clientName)
    }

    fun clearClientFailures(videoId: String? = null) {
        TubeXPlayer.clearStreamClientFailures(videoId)
        if (videoId == null) {
            failedAudioClients.clear()
            lastResolvedAudioClient.clear()
            failedVideoClients.clear()
            lastResolvedVideoClient.clear()
            audioUrlOrigin.clear()
        } else {
            failedAudioClients.remove(videoId)
            lastResolvedAudioClient.remove(videoId)
            failedVideoClients.remove(videoId)
            lastResolvedVideoClient.remove(videoId)
        }
    }

    fun clearVideoClientFailures(videoId: String? = null) {
        clearClientFailures(videoId)
    }

    private fun trackUrlClientHint(url: String, client: YouTubeClient) {
        urlClientHints[url] = client
    }

    private fun userAgentForClientParam(clientParam: String?, clientVersion: String? = null): String = when (clientParam?.uppercase()) {
        "IOS" -> IOS.userAgent
        "IOS_MUSIC" -> IOS_MUSIC.userAgent
        "IPADOS" -> IPADOS.userAgent
        "VISIONOS" -> VISIONOS.userAgent
        "ANDROID_VR" -> when (clientVersion) {
            "1.65.10" -> ANDROID_VR_1_65_10.userAgent
            "1.43.32" -> ANDROID_VR_1_43_32.userAgent
            else -> ANDROID_VR_1_61_48.userAgent
        }
        "ANDROID" -> MOBILE.userAgent
        "ANDROID_MUSIC" -> ANDROID_MUSIC.userAgent
        "ANDROID_CREATOR" -> ANDROID_CREATOR.userAgent
        "ANDROID_TESTSUITE" -> ANDROID_TESTSUITE.userAgent
        "ANDROID_UNPLUGGED" -> ANDROID_UNPLUGGED.userAgent
        "MWEB" -> MWEB.userAgent
        "TVHTML5" -> TVHTML5.userAgent
        "TVHTML5_SIMPLY" -> TVHTML5_SIMPLY.userAgent
        "TVHTML5_SIMPLY_EMBEDDED_PLAYER" -> TVHTML5_SIMPLY_EMBEDDED_PLAYER.userAgent
        "WEB_EMBEDDED_PLAYER" -> WEB_EMBEDDED.userAgent
        "WEB_REMIX" -> WEB_REMIX.userAgent
        "WEB" -> WEB.userAgent
        "WEB_CREATOR" -> WEB_CREATOR.userAgent
        else -> YouTubeClient.USER_AGENT_WEB
    }

    private fun isNativeAppClientParam(clientParam: String?): Boolean =
        clientParam?.uppercase() in YouTubeClient.NATIVE_CLIENT_NAMES

    private fun clientForStreamName(name: String): YouTubeClient = when (name.uppercase()) {
        "VISIONOS" -> VISIONOS
        "ANDROID_VR" -> ANDROID_VR_1_61_48
        "ANDROID_VR_NO_AUTH" -> ANDROID_VR_NO_AUTH
        "ANDROID_VR_1_65_10" -> ANDROID_VR_1_65_10
        "ANDROID_VR_1_61_48" -> ANDROID_VR_1_61_48
        "ANDROID_VR_1_43_32" -> ANDROID_VR_1_43_32
        "IOS" -> IOS
        "IOS_MUSIC" -> IOS_MUSIC
        "IPADOS" -> IPADOS
        "ANDROID_MUSIC" -> ANDROID_MUSIC
        "ANDROID_NO_SDK" -> ANDROID_NO_SDK
        "ANDROID", "MOBILE" -> MOBILE
        "ANDROID_CREATOR" -> ANDROID_CREATOR
        "ANDROID_UNPLUGGED" -> ANDROID_UNPLUGGED
        "ANDROID_TESTSUITE" -> ANDROID_TESTSUITE
        "MWEB" -> MWEB
        "WEB_REMIX" -> WEB_REMIX
        "WEB_MUSIC" -> WEB_MUSIC
        "WEB_SAFARI" -> WEB_SAFARI
        "WEB" -> WEB
        "WEB_EMBEDDED_PLAYER", "WEB_EMBEDDED" -> WEB_EMBEDDED
        "WEB_CREATOR" -> WEB_CREATOR
        "TVHTML5" -> TVHTML5
        "TVHTML5_SIMPLY" -> TVHTML5_SIMPLY
        "TVHTML5_SIMPLY_EMBEDDED_PLAYER" -> TVHTML5_SIMPLY_EMBEDDED_PLAYER
        else -> MAIN_CLIENT.copy(clientName = name, friendlyName = "$name (InnerTubeX)")
    }

    fun headersForStreamUrl(streamUrl: String): Map<String, String> {
        TubeXPlayer.getHeadersForUrl(streamUrl)?.takeIf { it.isNotEmpty() }?.let { cached ->
            return LinkedHashMap(cached).apply {
                putIfAbsent("Accept-Encoding", "identity")
            }
        }
        val httpUrl = streamUrl.toHttpUrlOrNull() ?: return emptyMap()
        val host = httpUrl.host
        if (!host.contains("googlevideo.com") && !host.contains("youtube.com")) {
            return mapOf("Accept-Encoding" to "identity")
        }
        val hintedClient = urlClientHints[streamUrl]
        val clientParam = httpUrl.queryParameter("c")?.uppercase()
        val clientVersion = httpUrl.queryParameter("cver")
        val userAgent = hintedClient?.userAgent ?: userAgentForClientParam(clientParam, clientVersion)
        val isNative = hintedClient?.isNativeClient() ?: isNativeAppClientParam(clientParam)
        val headers = linkedMapOf(
            "User-Agent" to userAgent,
            "Accept-Encoding" to "identity",
        )
        if (!isNative) {
            val isMusic = clientParam == "WEB_REMIX"
            val origin = hintedClient?.requestOrigin()
                ?: if (isMusic) YouTubeClient.ORIGIN_YOUTUBE_MUSIC else YouTubeClient.ORIGIN_YOUTUBE
            val referer = hintedClient?.requestReferer()
                ?: when {
                    isMusic -> YouTubeClient.REFERER_YOUTUBE_MUSIC
                    clientParam?.startsWith("TVHTML5") == true -> YouTubeClient.REFERER_YOUTUBE_TV
                    else -> YouTubeClient.REFERER_YOUTUBE
                }
            headers["Referer"] = referer
            headers["Origin"] = origin
        }
        return headers
    }

    private val sharedPlaybackHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxySelector(dynamicProxySelector)
            .dns(playbackDns)
            .connectionPool(sharedConnectionPool)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request()
                val url = request.url
                val urlString = url.toString()
                val host = url.host
                val hasExplicitUa = !request.header("User-Agent").isNullOrBlank()
                val tubexHeaders = TubeXPlayer.getHeadersForUrl(urlString)
                if (!tubexHeaders.isNullOrEmpty()) {
                    val builder = request.newBuilder()
                    tubexHeaders.forEach { (k, v) ->
                        if (request.header(k).isNullOrBlank()) {
                            builder.header(k, v)
                        }
                    }
                    if (request.header("Accept-Encoding").isNullOrBlank() && !tubexHeaders.containsKey("Accept-Encoding")) {
                        builder.header("Accept-Encoding", "identity")
                    }
                    chain.proceed(builder.build())
                } else if (!hasExplicitUa && (host.contains("googlevideo.com") || host.contains("youtube.com"))) {
                    val hintedClient = urlClientHints[urlString]
                    val clientParam = url.queryParameter("c")?.uppercase()
                    val clientVersion = url.queryParameter("cver")
                    val userAgent = hintedClient?.userAgent ?: userAgentForClientParam(clientParam, clientVersion)
                    val isNative = hintedClient?.isNativeClient() ?: isNativeAppClientParam(clientParam)
                    val newRequestBuilder = request.newBuilder()
                        .header("User-Agent", userAgent)
                    if (request.header("Accept-Encoding").isNullOrBlank()) {
                        newRequestBuilder.header("Accept-Encoding", "identity")
                    }
                    if (!isNative) {
                        val isMusic = clientParam == "WEB_REMIX"
                        val origin = hintedClient?.requestOrigin()
                            ?: if (isMusic) YouTubeClient.ORIGIN_YOUTUBE_MUSIC else YouTubeClient.ORIGIN_YOUTUBE
                        val referer = hintedClient?.requestReferer()
                            ?: when {
                                isMusic -> YouTubeClient.REFERER_YOUTUBE_MUSIC
                                clientParam?.startsWith("TVHTML5") == true -> YouTubeClient.REFERER_YOUTUBE_TV
                                else -> YouTubeClient.REFERER_YOUTUBE
                            }
                        if (request.header("Referer").isNullOrBlank()) {
                            newRequestBuilder.header("Referer", referer)
                        }
                        if (request.header("Origin").isNullOrBlank()) {
                            newRequestBuilder.header("Origin", origin)
                        }
                    }
                    chain.proceed(newRequestBuilder.build())
                } else {
                    chain.proceed(request)
                }
            }
            .build()
    }

    private val videoOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxySelector(dynamicProxySelector)
            .dns(playbackDns)
            .connectionPool(sharedConnectionPool)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request()
                val url = request.url
                val urlString = url.toString()
                val host = url.host
                val hasExplicitUa = !request.header("User-Agent").isNullOrBlank()
                val tubexHeaders = TubeXPlayer.getHeadersForUrl(urlString)
                if (!tubexHeaders.isNullOrEmpty()) {
                    val builder = request.newBuilder()
                    tubexHeaders.forEach { (k, v) ->
                        if (request.header(k).isNullOrBlank()) {
                            builder.header(k, v)
                        }
                    }
                    if (request.header("Accept-Encoding").isNullOrBlank() && !tubexHeaders.containsKey("Accept-Encoding")) {
                        builder.header("Accept-Encoding", "identity")
                    }
                    chain.proceed(builder.build())
                } else if (!hasExplicitUa && (host.contains("googlevideo.com") || host.contains("youtube.com"))) {
                    val clientParam = url.queryParameter("c")?.uppercase()
                    val clientVersion = url.queryParameter("cver")
                    val hintedClient = urlClientHints[urlString]
                    val userAgent = hintedClient?.userAgent ?: userAgentForClientParam(clientParam, clientVersion)
                    val isNative = hintedClient?.isNativeClient() ?: isNativeAppClientParam(clientParam)
                    val builder = request.newBuilder()
                        .header("User-Agent", userAgent)
                    if (request.header("Accept-Encoding").isNullOrBlank()) {
                        builder.header("Accept-Encoding", "identity")
                    }
                    if (!isNative) {
                        val isMusic = clientParam == "WEB_REMIX"
                        val origin = hintedClient?.requestOrigin()
                            ?: if (isMusic) YouTubeClient.ORIGIN_YOUTUBE_MUSIC else YouTubeClient.ORIGIN_YOUTUBE
                        val referer = hintedClient?.requestReferer()
                            ?: when {
                                isMusic -> YouTubeClient.REFERER_YOUTUBE_MUSIC
                                clientParam?.startsWith("TVHTML5") == true -> YouTubeClient.REFERER_YOUTUBE_TV
                                else -> YouTubeClient.REFERER_YOUTUBE
                            }
                        if (request.header("Referer").isNullOrBlank()) builder.header("Referer", referer)
                        if (request.header("Origin").isNullOrBlank()) builder.header("Origin", origin)
                    }
                    chain.proceed(builder.build())
                } else if (request.header("Accept-Encoding").isNullOrBlank()) {
                    chain.proceed(request.newBuilder().header("Accept-Encoding", "identity").build())
                } else {
                    chain.proceed(request)
                }
            }
            .build()
    }

    private val videoProbeHttpClient: OkHttpClient by lazy {
        videoOkHttpClient.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(7, TimeUnit.SECONDS)
            .build()
    }

    sealed interface VideoProbeResult {
        data object Ok : VideoProbeResult
        data class Refused(val reason: String) : VideoProbeResult
        data object Inconclusive : VideoProbeResult
    }

    /**
     * Quick head + past-auth-boundary range check so broken video clients (e.g. those serving HTTP 403
     * past 1 MiB or HTML error pages) are rotated immediately before ExoPlayer buffers and stalls.
     */
    fun probeVideoStream(
        url: String,
        headers: Map<String, String>,
        contentLength: Long?,
    ): VideoProbeResult {
        fun buildRequest(rangeHeader: String): okhttp3.Request {
            val builder = okhttp3.Request.Builder()
                .url(url)
                .header("Range", rangeHeader)
                .header("Accept-Encoding", "identity")
            headers.forEach { (k, v) ->
                if (!k.equals("Range", ignoreCase = true) && !k.equals("Accept-Encoding", ignoreCase = true)) {
                    builder.header(k, v)
                }
            }
            return builder.build()
        }

        try {
            // Probe 1: Opening container box (bytes 0..1023)
            videoProbeHttpClient.newCall(buildRequest("bytes=0-1023")).execute().use { resp ->
                if (resp.code == 403 || resp.code == 404 || resp.code == 410) {
                    return VideoProbeResult.Refused("HTTP ${resp.code} on head probe")
                }
                if (!resp.isSuccessful && resp.code != 206) {
                    return VideoProbeResult.Inconclusive
                }
                val contentType = resp.header("Content-Type")?.lowercase().orEmpty()
                if (contentType.contains("text/html") || contentType.contains("application/json")) {
                    return VideoProbeResult.Refused("Invalid content type: $contentType")
                }
                val bytes = resp.body?.bytes() ?: return VideoProbeResult.Inconclusive
                if (bytes.size >= 8) {
                    val headAscii = String(bytes, 0, minOf(bytes.size, 64), Charsets.ISO_8859_1).lowercase()
                    if (headAscii.contains("<html") || headAscii.contains("<!doctype")) {
                        return VideoProbeResult.Refused("HTML error payload returned instead of video")
                    }
                    val boxType = String(bytes, 4, 4, Charsets.ISO_8859_1)
                    val isMp4 = boxType in setOf("ftyp", "moov", "styp", "sidx", "free", "mdat")
                    val isEbml = bytes[0] == 0x1A.toByte() && bytes[1] == 0x45.toByte() &&
                        bytes[2] == 0xDF.toByte() && bytes[3] == 0xA3.toByte()
                    if (!isMp4 && !isEbml) {
                        return VideoProbeResult.Refused("Unrecognized video header ($boxType)")
                    }
                }
            }

            // Probe 2: Past-1MiB / mid-stream boundary check where n-sig / client auth often fails with 403
            val clen = url.toHttpUrlOrNull()?.queryParameter("clen")?.toLongOrNull() ?: contentLength
            if (clen != null && clen > 1_150_000L) {
                val probeStart = minOf(clen - 512L, maxOf(1_114_112L, clen / 2L))
                videoProbeHttpClient.newCall(buildRequest("bytes=$probeStart-${probeStart + 63L}")).execute().use { resp ->
                    if (resp.code == 403 || resp.code == 404 || resp.code == 410) {
                        return VideoProbeResult.Refused("HTTP ${resp.code} past-1MiB probe at $probeStart")
                    }
                }
            }
            return VideoProbeResult.Ok
        } catch (e: Exception) {
            Log.d(TAG, "Video stream probe skipped due to transient I/O", e)
            return VideoProbeResult.Inconclusive
        }
    }

    fun createPlaybackOkHttpClient(): OkHttpClient = sharedPlaybackHttpClient

    fun createVideoOkHttpClient(): OkHttpClient = videoOkHttpClient

    val MAIN_CLIENT: YouTubeClient = VISIONOS

    val STREAM_FALLBACK_CLIENTS: Array<YouTubeClient> = arrayOf(
        ANDROID_VR_1_61_48,
        ANDROID_VR_1_65_10,
        ANDROID_VR_NO_AUTH,
        IOS,
        IPADOS,
        ANDROID_VR_1_43_32,
        IOS_MUSIC,
        ANDROID_MUSIC,
        ANDROID_NO_SDK,
        MOBILE,
        ANDROID_CREATOR,
        ANDROID_UNPLUGGED,
        ANDROID_TESTSUITE,
        MWEB,
        WEB_MUSIC,
        WEB_REMIX,
        WEB_SAFARI,
        WEB,
        WEB_EMBEDDED,
        TVHTML5,
        TVHTML5_SIMPLY_EMBEDDED_PLAYER,
        TVHTML5_SIMPLY,
        WEB_CREATOR,
    )

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val playbackTracking: PlayerResponse.PlaybackTracking?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val client: YouTubeClient,
        val requestedClient: YouTubeClient? = null,
        val fallbackReason: String? = null,
        val streamHeaders: Map<String, String> = emptyMap(),
        val requireBoundedRange: Boolean = false,
        val rangeChunkSizeBytes: Long = 0L,
        val useRangeChunks: Boolean = false,
    )

    data class VideoStreamData(
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val client: YouTubeClient,
        val streamHeaders: Map<String, String> = emptyMap(),
    )

    enum class ExportQuality {
        ORIGINAL,
        HIGH,
        MEDIUM,
        LOW,
    }

    data class ExportStreamData(
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val extension: String,
        val mimeType: String,
        val client: YouTubeClient,
        val streamHeaders: Map<String, String> = emptyMap(),
    )

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        playedFormat: FormatEntity?,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
        allowFallback: Boolean = true,
        fallbackTitle: String? = null,
        fallbackAuthor: String? = null,
    ): Result<PlaybackData> = runCatching {
        Log.d(TAG, "Playback info requested: $videoId (innertubex)")

        val cachedFallbackId = resolvedFallbackIds[videoId]?.takeIf { isLikelyYouTubeVideoId(it) }
        val effectiveVideoId = cachedFallbackId ?: videoId

        if ((videoId.startsWith("ytp_") || !isLikelyYouTubeVideoId(effectiveVideoId)) && allowFallback) {
            val queryTitle = fallbackTitle?.takeIf { it.isNotBlank() }
            val queryAuthor = fallbackAuthor?.takeIf { it.isNotBlank() }
            if (!queryTitle.isNullOrBlank()) {
                val searchQuery = if (!queryAuthor.isNullOrBlank()) "$queryTitle $queryAuthor" else queryTitle
                DebugLogManager.logInfo(TAG, "[$videoId] Synthetic/non-YouTube track, executing direct fallback search: $searchQuery")
                val songHits = runCatching {
                    YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                }.getOrNull().orEmpty()
                val videoHits = if (songHits.none { it is SongItem && isLikelyYouTubeVideoId(it.id) }) {
                    runCatching {
                        YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.items
                    }.getOrNull().orEmpty()
                } else emptyList()

                val fallbackCandidates = selectFallbackCandidates(
                    hits = songHits + videoHits,
                    excludedVideoId = videoId,
                    targetTitle = queryTitle,
                    targetAuthor = queryAuthor,
                    targetDurationSec = null,
                    excludeSyntheticIds = true,
                )

                for (fallbackVideoId in fallbackCandidates) {
                    if (!isLikelyYouTubeVideoId(fallbackVideoId)) continue
                    val fallbackData = playerResponseForPlayback(
                        videoId = fallbackVideoId,
                        playlistId = null,
                        playedFormat = null,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                        allowFallback = false,
                    ).getOrNull()
                    if (fallbackData != null) {
                        resolvedFallbackIds[videoId] = fallbackVideoId
                        DebugLogManager.logInfo(TAG, "[$videoId] Resolved playable fallback: $fallbackVideoId")
                        return@runCatching fallbackData.copy(
                            fallbackReason = "Direct fallback ($videoId -> $fallbackVideoId)"
                        )
                    }
                }
            }
        }

        if (!isLikelyYouTubeVideoId(effectiveVideoId)) {
            throw IllegalArgumentException("Track ID is not a playable YouTube video ID: $videoId")
        }

        var tubexError: Throwable? = null
        var unreachableFallback: TubeXPlayer.PlaybackData? = null
        var refreshedCipher = false

        for (attempt in 0 until MAX_AUDIO_PROBE_ATTEMPTS) {
            val tubexResult = TubeXPlayer.playerResponseForPlayback(
                videoId = effectiveVideoId,
                playlistId = playlistId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                allowBoundedRange = false,
                preferAvoidClients = activeCoolingAudioClients(),
            )
            val tubexData = tubexResult.getOrNull()
            if (tubexData == null) {
                tubexError = tubexResult.exceptionOrNull()
                break
            }

            val verdict = probeAudioStream(
                url = tubexData.streamUrl,
                explicitHeaders = tubexData.streamHeaders,
                expectedContentLength = tubexData.format.contentLength,
            )
            if (verdict == AudioProbeVerdict.OK) {
                val resolvedYtClient = clientForStreamName(tubexData.streamClient)
                trackUrlClientHint(tubexData.streamUrl, resolvedYtClient)
                lastResolvedAudioClient[videoId] = tubexData.streamClient
                audioUrlOrigin[tubexData.streamUrl] = videoId to tubexData.streamClient
                DebugLogManager.logInfo(
                    TAG,
                    "[$videoId] Resolved verified audio (${tubexData.format.mimeType.substringBefore(';')}, itag=${tubexData.format.itag}) via innertubex/${tubexData.streamClient} (attempt ${attempt + 1})"
                )
                return@runCatching PlaybackData(
                    audioConfig = tubexData.audioConfig,
                    videoDetails = tubexData.videoDetails,
                    playbackTracking = tubexData.playbackTracking,
                    format = tubexData.format,
                    streamUrl = tubexData.streamUrl,
                    streamExpiresInSeconds = tubexData.streamExpiresInSeconds,
                    client = resolvedYtClient,
                    streamHeaders = tubexData.streamHeaders,
                    requireBoundedRange = tubexData.requireBoundedRange,
                    rangeChunkSizeBytes = tubexData.rangeChunkSizeBytes,
                    useRangeChunks = tubexData.useRangeChunks,
                )
            }

            DebugLogManager.logWarn(
                TAG,
                "[$videoId] Probe $verdict for innertubex/${tubexData.streamClient} (attempt ${attempt + 1}/$MAX_AUDIO_PROBE_ATTEMPTS)"
            )
            if (verdict == AudioProbeVerdict.UNREACHABLE && unreachableFallback == null) {
                unreachableFallback = tubexData
            }
            TubeXPlayer.markStreamClientFailed(videoId, tubexData.streamClient)
            if (verdict == AudioProbeVerdict.REFUSED) {
                coolAudioClient(tubexData.streamClient)
            }
            failedAudioClients
                .getOrPut(videoId) { java.util.Collections.synchronizedSet(mutableSetOf()) }
                .add(tubexData.streamClient)
            if (verdict == AudioProbeVerdict.REFUSED && !refreshedCipher) {
                refreshedCipher = true
                TubeXPlayer.refreshAfterStreamRejection()
            }
        }

        unreachableFallback?.let { tubexData ->
            val resolvedYtClient = clientForStreamName(tubexData.streamClient)
            trackUrlClientHint(tubexData.streamUrl, resolvedYtClient)
            lastResolvedAudioClient[videoId] = tubexData.streamClient
            audioUrlOrigin[tubexData.streamUrl] = videoId to tubexData.streamClient
            DebugLogManager.logWarn(
                TAG,
                "[$videoId] Falling back to unverified innertubex/${tubexData.streamClient} stream after probe timeout"
            )
            return@runCatching PlaybackData(
                audioConfig = tubexData.audioConfig,
                videoDetails = tubexData.videoDetails,
                playbackTracking = tubexData.playbackTracking,
                format = tubexData.format,
                streamUrl = tubexData.streamUrl,
                streamExpiresInSeconds = tubexData.streamExpiresInSeconds,
                client = resolvedYtClient,
                streamHeaders = tubexData.streamHeaders,
                requireBoundedRange = tubexData.requireBoundedRange,
                rangeChunkSizeBytes = tubexData.rangeChunkSizeBytes,
                useRangeChunks = tubexData.useRangeChunks,
            )
        }

        DebugLogManager.logWarn(
            TAG,
            "[$videoId] innertubex audio extraction failed (${tubexError?.message ?: "all probed clients refused"})"
        )

        if (allowFallback && !isFallbackSearchRecentlyFailed(videoId)) {
            val nextMeta = runCatching {
                YouTube.next(WatchEndpoint(videoId = videoId)).getOrNull()?.items?.firstOrNull()
            }.getOrNull()
            val queryTitle = fallbackTitle?.takeIf { it.isNotBlank() } ?: nextMeta?.title
            val queryAuthor = fallbackAuthor?.takeIf { it.isNotBlank() } ?: nextMeta?.artists?.firstOrNull()?.name

            if (!queryTitle.isNullOrBlank()) {
                val searchQuery = if (!queryAuthor.isNullOrBlank()) "$queryTitle $queryAuthor" else queryTitle
                DebugLogManager.logInfo(TAG, "[$videoId] Unplayable track, attempting fallback search via innertubex: $searchQuery")
                val songHits = runCatching {
                    YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                }.getOrNull().orEmpty()
                val videoHits = if (songHits.none { it is SongItem && it.id != videoId }) {
                    runCatching {
                        YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.items
                    }.getOrNull().orEmpty()
                } else emptyList()

                val fallbackCandidates = selectFallbackCandidates(
                    hits = songHits + videoHits,
                    excludedVideoId = videoId,
                    targetTitle = queryTitle,
                    targetAuthor = queryAuthor,
                    targetDurationSec = nextMeta?.duration,
                    excludeSyntheticIds = true,
                )

                for (fallbackVideoId in fallbackCandidates) {
                    if (!isLikelyYouTubeVideoId(fallbackVideoId)) continue
                    val fallbackData = playerResponseForPlayback(
                        videoId = fallbackVideoId,
                        playlistId = null,
                        playedFormat = null,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                        allowFallback = false,
                    ).getOrNull()
                    if (fallbackData != null) {
                        resolvedFallbackIds[videoId] = fallbackVideoId
                        failedFallbackSearches.remove(videoId)
                        DebugLogManager.logInfo(TAG, "[$videoId] Resolved verified playable fallback via innertubex: $fallbackVideoId")
                        return@runCatching fallbackData.copy(
                            fallbackReason = "Verified fallback ($videoId -> $fallbackVideoId)"
                        )
                    }
                }
                failedFallbackSearches[videoId] = System.currentTimeMillis()
            } else {
                failedFallbackSearches[videoId] = System.currentTimeMillis()
            }
        }

        throw tubexError ?: Exception("innertubex returned no playable audio stream for $videoId")
    }

    suspend fun videoStreamForPlayback(
        videoId: String,
    ): Result<VideoStreamData> = runCatching {
        val effectiveVideoId = resolveTargetVideoId(videoId)
        if (!isLikelyYouTubeVideoId(effectiveVideoId)) {
            throw IllegalArgumentException("Video playback requires a valid YouTube ID: $videoId")
        }
        val maxHeight = TubeXPlayer.resolveAdaptiveVideoMaxHeight(App.instance)
        val data = TubeXPlayer.resolveVideoStream(
            videoId = effectiveVideoId,
            maxHeight = maxHeight,
        ).getOrElse { err ->
            DebugLogManager.logWarn(
                TAG,
                "[$videoId] innertubex video resolution failed (${err.message})"
            )
            throw err
        }

        val mappedClient = clientForStreamName(data.streamClient)
        val mappedFormat = PlayerResponse.StreamingData.Format(
            itag = data.format.itag,
            url = data.streamUrl,
            mimeType = data.format.mimeType,
            bitrate = data.format.bitrate,
            width = data.format.width,
            height = data.format.height,
            contentLength = data.format.contentLength,
            quality = data.format.quality,
            fps = data.format.fps,
            qualityLabel = data.format.qualityLabel,
            averageBitrate = data.format.averageBitrate,
            audioQuality = data.format.audioQuality,
            approxDurationMs = data.format.approxDurationMs,
            audioSampleRate = data.format.audioSampleRate,
            audioChannels = data.format.audioChannels,
            loudnessDb = data.format.loudnessDb,
            lastModified = data.format.lastModified,
            signatureCipher = data.format.signatureCipher,
            cipher = data.format.cipher,
            audioTrack = data.format.audioTrack?.let {
                PlayerResponse.StreamingData.Format.AudioTrack(
                    displayName = it.displayName,
                    id = it.id,
                    isAutoDubbed = it.isAutoDubbed,
                )
            },
        )
        trackUrlClientHint(data.streamUrl, mappedClient)
        lastResolvedVideoClient[videoId] = data.streamClient
        DebugLogManager.logInfo(
            TAG,
            "[$videoId] Resolved ${mappedFormat.height}p video (${mappedFormat.mimeType.substringBefore(';')}, itag=${mappedFormat.itag}, max=${maxHeight}p) via innertubex/${data.streamClient}",
        )
        VideoStreamData(
            format = mappedFormat,
            streamUrl = data.streamUrl,
            streamExpiresInSeconds = data.streamExpiresInSeconds,
            client = mappedClient,
            streamHeaders = data.streamHeaders,
        )
    }

    suspend fun playerResponseForMetadata(
        videoId: String,
        playlistId: String? = null,
    ): Result<PlayerResponse> =
        YouTube.player(client = WEB_REMIX, videoId = videoId, playlistId = playlistId)

    private fun findFormat(
        playerResponse: PlayerResponse,
        playedFormat: FormatEntity?,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): PlayerResponse.StreamingData.Format? {
        val adaptiveFormats = playerResponse.streamingData?.adaptiveFormats

        if (adaptiveFormats.isNullOrEmpty()) {
            return null
        }

        return if (playedFormat != null) {
            val matchingFormat = adaptiveFormats.find { it.itag == playedFormat.itag && it.isAudio }
            matchingFormat ?: findBestAudioFormat(adaptiveFormats, audioQuality, connectivityManager)
        } else {
            findBestAudioFormat(adaptiveFormats, audioQuality, connectivityManager)
        }
    }

    private fun findBestAudioFormat(
        adaptiveFormats: List<PlayerResponse.StreamingData.Format>,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager
    ): PlayerResponse.StreamingData.Format? =
        adaptiveFormats
            .filter { it.isAudio }
            .maxByOrNull {
                it.bitrate * when (audioQuality) {
                    AudioQuality.AUTO -> if (connectivityManager.isActiveNetworkMetered) -1 else 1
                    AudioQuality.HIGH -> 1
                    AudioQuality.LOW -> -1
                } + (if (it.mimeType.startsWith("audio/webm")) 10240 else 0)
            }

    private fun findBestAudioFormatForExport(
        adaptiveFormats: List<PlayerResponse.StreamingData.Format>,
        exportQuality: ExportQuality,
    ): PlayerResponse.StreamingData.Format? {
        val audioFormats = adaptiveFormats.filter { it.isAudio }
        if (audioFormats.isEmpty()) return null
        // Android MediaStore.Audio.Media rejects audio/webm on many devices (e.g., Android 11-12+);
        // prefer universally compatible audio/mp4 (.m4a) whenever available.
        val mp4Formats = audioFormats.filter { it.mimeType.startsWith("audio/mp4", ignoreCase = true) }
        val pool = mp4Formats.ifEmpty { audioFormats }
        return when (exportQuality) {
            ExportQuality.ORIGINAL -> pool.maxByOrNull { it.bitrate }
            ExportQuality.HIGH -> pool.maxByOrNull { it.bitrate }
            ExportQuality.MEDIUM -> pool.minByOrNull { kotlin.math.abs(it.bitrate - 128_000) }
            ExportQuality.LOW -> pool.minByOrNull { kotlin.math.abs(it.bitrate - 64_000) }
        }
    }

    private fun resolveExtensionAndMime(format: PlayerResponse.StreamingData.Format): Pair<String, String> {
        val cleanMime = format.mimeType.substringBefore(';').trim().lowercase()
        return when {
            cleanMime.contains("mp4") -> "m4a" to "audio/mp4"
            cleanMime.contains("webm") -> "webm" to "audio/webm"
            cleanMime.contains("ogg") || cleanMime.contains("opus") -> "ogg" to "audio/ogg"
            else -> "m4a" to "audio/mp4"
        }
    }

    suspend fun playerResponseForExport(
        videoId: String,
        exportQuality: ExportQuality,
        allowFallback: Boolean = true,
    ): Result<ExportStreamData> = runCatching {
        val effectiveVideoId = resolveTargetVideoId(videoId)
        if (!isLikelyYouTubeVideoId(effectiveVideoId)) {
            throw IllegalArgumentException("Export requires a valid YouTube video ID ($videoId)")
        }
        val mappedAudioQuality = if (exportQuality == ExportQuality.LOW) AudioQuality.LOW else AudioQuality.HIGH
        val cm = App.instance.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val tubexResult = TubeXPlayer.playerResponseForPlayback(
            videoId = effectiveVideoId,
            audioQuality = mappedAudioQuality,
            connectivityManager = cm,
            allowBoundedRange = false,
        )
        tubexResult.getOrNull()?.let { tubexData ->
            val mappedClient = clientForStreamName(tubexData.streamClient)
            trackUrlClientHint(tubexData.streamUrl, mappedClient)
            val (ext, mime) = resolveExtensionAndMime(tubexData.format)
            return@runCatching ExportStreamData(
                format = tubexData.format,
                streamUrl = tubexData.streamUrl,
                extension = ext,
                mimeType = mime,
                client = mappedClient,
                streamHeaders = tubexData.streamHeaders,
            )
        }

        if (allowFallback) {
            val nextMeta = runCatching {
                YouTube.next(WatchEndpoint(videoId = effectiveVideoId)).getOrNull()?.items?.firstOrNull()
            }.getOrNull()
            val queryTitle = nextMeta?.title
            val queryAuthor = nextMeta?.artists?.firstOrNull()?.name
            if (!queryTitle.isNullOrBlank()) {
                val searchQuery = if (!queryAuthor.isNullOrBlank()) "$queryTitle $queryAuthor" else queryTitle
                val songHits = runCatching {
                    YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                }.getOrNull().orEmpty()
                val videoHits = if (songHits.none { it is SongItem && it.id != videoId }) {
                    runCatching {
                        YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.items
                    }.getOrNull().orEmpty()
                } else emptyList()
                val candidates = selectFallbackCandidates(
                    hits = songHits + videoHits,
                    excludedVideoId = videoId,
                    targetTitle = queryTitle,
                    targetAuthor = queryAuthor,
                    targetDurationSec = nextMeta?.duration,
                    excludeSyntheticIds = true,
                )
                for (candidateId in candidates) {
                    val resolved = playerResponseForExport(
                        videoId = candidateId,
                        exportQuality = exportQuality,
                        allowFallback = false,
                    ).getOrNull()
                    if (resolved != null) {
                        return@runCatching resolved
                    }
                }
            }
        }

        val err = tubexResult.exceptionOrNull()
        throw Exception("Unable to resolve exportable audio stream ($videoId): ${err?.message ?: "unknown"}", err)
    }

    private fun findBestVideoFormat(
        adaptiveFormats: List<PlayerResponse.StreamingData.Format>,
    ): PlayerResponse.StreamingData.Format? {
        val rawVideoFormats = adaptiveFormats.filter {
            val len = it.contentLength
            !it.isAudio &&
                (it.width ?: 0) > 0 &&
                (it.height ?: 0) > 0 &&
                (len == null || len > 0L)
        }
        if (rawVideoFormats.isEmpty()) return null

        val standardFormats = rawVideoFormats.filter {
            val proj = it.projectionType
            proj == null || proj.equals("RECTANGULAR", ignoreCase = true)
        }
        val videoFormats = standardFormats.ifEmpty { rawVideoFormats }

        val nonAv1Pool = videoFormats.filter { !it.mimeType.lowercase().contains("av01") }
        val pool = nonAv1Pool.ifEmpty { videoFormats }

        return pool.maxByOrNull { format ->
            val height = format.height ?: 0
            val mime = format.mimeType.lowercase()
            // Strongly prefer hardware-accelerated H.264/VP9 over AV1 to avoid frozen/dropped video frames.
            val codecScore = when {
                mime.contains("avc1") -> 3_000_000L
                mime.contains("vp9") -> 2_400_000L
                !mime.contains("av01") && mime.contains("mp4") -> 1_600_000L
                else -> 400_000L
            }
            val heightScore = when {
                height == 1080 -> 1_200_000L
                height in 1081..1440 -> 1_100_000L
                height in 720..1079 -> 950_000L + (height - 720) * 400L
                height > 1440 -> 900_000L
                else -> height * 800L
            }
            val fpsScore = (format.fps ?: 30) * 1_000L
            codecScore + heightScore + fpsScore + (format.bitrate / 1000L)
        }
    }

    private fun probeAudioStream(
        url: String,
        explicitHeaders: Map<String, String> = emptyMap(),
        expectedContentLength: Long? = null,
    ): AudioProbeVerdict {
        val parsed = url.toHttpUrlOrNull() ?: return AudioProbeVerdict.REFUSED
        val length = parsed.queryParameter("clen")?.toLongOrNull() ?: expectedContentLength?.takeIf { it > 0L }
        val start = if (length != null && length > AUTH_BOUNDARY_BYTES + PROBE_READ_BYTES) {
            AUTH_BOUNDARY_BYTES
        } else {
            0L
        }
        val probeEnd = if (length != null) {
            minOf(start + PROBE_READ_BYTES - 1L, length - 1L)
        } else {
            start + PROBE_READ_BYTES - 1L
        }
        val range = "bytes=$start-$probeEnd"
        val headers = explicitHeaders.ifEmpty { headersForStreamUrl(url) }
        val builder = okhttp3.Request.Builder()
            .url(url)
            .header("Range", range)
        headers.forEach { (name, value) ->
            if (!name.equals("Range", ignoreCase = true)) {
                builder.header(name, value)
            }
        }
        if (headers.keys.none { it.equals("Accept-Encoding", ignoreCase = true) }) {
            builder.header("Accept-Encoding", "identity")
        }
        return try {
            audioProberClient.newCall(builder.build()).execute().use { response ->
                val contentType = response.header("Content-Type")?.lowercase(java.util.Locale.ROOT)
                when {
                    response.code in REFUSAL_CODES -> AudioProbeVerdict.REFUSED
                    response.code !in 200..299 && response.code != 416 -> AudioProbeVerdict.UNREACHABLE
                    contentType?.startsWith("audio/") != true -> AudioProbeVerdict.REFUSED
                    else -> {
                        val bytes = response.body?.bytes()
                        if (bytes == null || bytes.isEmpty()) AudioProbeVerdict.UNREACHABLE
                        else AudioProbeVerdict.OK
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio probe failed: ${e.message}")
            AudioProbeVerdict.UNREACHABLE
        }
    }

    fun validateStatus(
        url: String,
        client: YouTubeClient? = null,
        expectedMimeType: String? = null,
        expectedContentLength: Long? = null,
    ): Boolean {
        try {
            val httpUrl = url.toHttpUrlOrNull()
            val clientParam = httpUrl?.queryParameter("c")?.uppercase()
            val clientVersion = httpUrl?.queryParameter("cver")
            val userAgent = client?.userAgent ?: userAgentForClientParam(clientParam, clientVersion)
            val isNative = client?.isNativeClient() ?: isNativeAppClientParam(clientParam)

            fun buildRangeRequest(rangeHeader: String): okhttp3.Request {
                val requestBuilder = okhttp3.Request.Builder()
                    .get()
                    .url(url)
                    .addHeader("Range", rangeHeader)
                    .addHeader("Accept-Encoding", "identity")
                    .addHeader("User-Agent", userAgent)
                if (!isNative) {
                    val origin = client?.requestOrigin()
                        ?: if (clientParam == "WEB_REMIX") YouTubeClient.ORIGIN_YOUTUBE_MUSIC else YouTubeClient.ORIGIN_YOUTUBE
                    val referer = client?.requestReferer()
                        ?: if (clientParam == "WEB_REMIX") YouTubeClient.REFERER_YOUTUBE_MUSIC else YouTubeClient.REFERER_YOUTUBE
                    requestBuilder
                        .addHeader("Referer", referer)
                        .addHeader("Origin", origin)
                }
                return requestBuilder.build()
            }

            httpClient.newCall(buildRangeRequest("bytes=0-1024")).execute().use { response ->
                val isSuccess = response.isSuccessful || response.code == 206
                if (!isSuccess) {
                    Log.d(TAG, "URL validation result (${client?.profileKey() ?: clientParam}): false (${response.code})")
                    return false
                }
                val respContentType = response.header("Content-Type")?.lowercase().orEmpty()
                if (respContentType.contains("text/html") || respContentType.contains("application/json")) {
                    Log.w(TAG, "URL validation rejected unexpected Content-Type '$respContentType' (${client?.profileKey() ?: clientParam})")
                    return false
                }
                if (expectedMimeType != null) {
                    val header = ByteArray(16)
                    val bytesRead = response.body?.byteStream()?.use { stream ->
                        var total = 0
                        while (total < header.size) {
                            val n = stream.read(header, total, header.size - total)
                            if (n <= 0) break
                            total += n
                        }
                        total
                    } ?: 0
                    if (bytesRead < 8) {
                        Log.w(TAG, "URL validation got too few bytes ($bytesRead) for ${client?.profileKey() ?: clientParam}")
                        return false
                    }
                    val firstByte = header[0].toInt() and 0xFF
                    if (firstByte == '<'.code || firstByte == '{'.code) {
                        Log.w(TAG, "URL validation rejected HTML/JSON payload for ${client?.profileKey() ?: clientParam}")
                        return false
                    }
                    val mimeLower = expectedMimeType.lowercase()
                    if (mimeLower.contains("mp4")) {
                        val boxType = String(header, 4, 4, Charsets.US_ASCII)
                        val validBoxes = setOf("ftyp", "moov", "styp", "sidx", "mdat", "free", "skip", "wide")
                        if (boxType !in validBoxes) {
                            Log.w(TAG, "URL validation rejected invalid MP4 box '$boxType' for ${client?.profileKey() ?: clientParam}")
                            return false
                        }
                    } else if (mimeLower.contains("webm")) {
                        val isEbml = (header[0].toInt() and 0xFF) == 0x1A &&
                            (header[1].toInt() and 0xFF) == 0x45 &&
                            (header[2].toInt() and 0xFF) == 0xDF &&
                            (header[3].toInt() and 0xFF) == 0xA3
                        if (!isEbml) {
                            Log.w(TAG, "URL validation rejected invalid WebM header for ${client?.profileKey() ?: clientParam}")
                            return false
                        }
                    }
                }
            }

            // Probe a mid-stream range to verify seeking/chunked transfers won't fail with HTTP 403
            if (expectedContentLength != null && expectedContentLength > 65_536L) {
                val midStart = expectedContentLength / 2L
                val midEnd = (midStart + 15L).coerceAtMost(expectedContentLength - 1L)
                var seekCode = 0
                var seekOk = httpClient.newCall(buildRangeRequest("bytes=$midStart-$midEnd")).execute().use { seekResponse ->
                    seekCode = seekResponse.code
                    if (!seekResponse.isSuccessful && seekResponse.code != 206) {
                        false
                    } else {
                        val probeByte = seekResponse.body?.byteStream()?.use { it.read() } ?: -1
                        probeByte != -1
                    }
                }
                if (!seekOk && seekCode == 416) {
                    seekOk = httpClient.newCall(buildRangeRequest("bytes=1025-1040")).execute().use { seekResponse ->
                        seekCode = seekResponse.code
                        (seekResponse.isSuccessful || seekResponse.code == 206) &&
                            (seekResponse.body?.byteStream()?.use { it.read() } ?: -1) != -1
                    }
                }
                if (!seekOk) {
                    Log.w(TAG, "URL seek validation failed (${client?.profileKey() ?: clientParam}): $seekCode")
                    return false
                }
            }

            Log.d(TAG, "URL validation result (${client?.profileKey() ?: clientParam}): true")
            return true
        } catch (e: Exception) {
            Log.w(TAG, "URL validation error for ${client?.clientName ?: "unknown"}: ${e.message}")
        }
        return false
    }

    private fun getSignatureTimestampOrNull(videoId: String): Int? {
        return NewPipeExtractor.getSignatureTimestamp(videoId)
            .onFailure { Log.w(TAG, "[$videoId] Signature timestamp fetch failed: ${it.message}") }
            .getOrNull()
    }

    private fun findUrlOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String
    ): String? {
        if (!format.url.isNullOrEmpty()) return format.url
        return NewPipeExtractor.getStreamUrl(format, videoId)
    }

    private val fallbackNoiseRegex = Regex(
        """\([^)]*(official|audio|video|lyric|visualizer|remaster|remastered|hd|4k|explicit|clean|version)[^)]*\)|\[[^\]]*(official|audio|video|lyric|visualizer|remaster|remastered|hd|4k|explicit|clean|version)[^\]]*]""",
        RegexOption.IGNORE_CASE,
    )
    private val fallbackNonWordRegex = Regex("""[^\p{L}\p{N}]+""")
    private val fallbackVersionTags = listOf(
        "live", "remix", "cover", "karaoke", "instrumental", "acoustic",
        "slowed", "reverb", "sped up", "nightcore", "8d", "parody", "tribute",
    )

    private fun normalizeTrackText(raw: String): String =
        raw.lowercase(java.util.Locale.ROOT)
            .replace(fallbackNoiseRegex, " ")
            .replace(fallbackNonWordRegex, " ")
            .trim()

    private fun selectFallbackCandidates(
        hits: List<com.music.innertube.models.YTItem>,
        excludedVideoId: String,
        targetTitle: String,
        targetAuthor: String?,
        targetDurationSec: Int?,
        excludeSyntheticIds: Boolean,
    ): List<String> {
        val normTargetTitle = normalizeTrackText(targetTitle)
        if (normTargetTitle.isBlank()) return emptyList()
        val targetTitleTokens = normTargetTitle.split(' ').filter { it.length > 1 }.toSet()
            .ifEmpty { normTargetTitle.split(' ').filter { it.isNotBlank() }.toSet() }

        val targetRawLower = targetTitle.lowercase(java.util.Locale.ROOT)
        val requiredVersionTags = fallbackVersionTags.filter { targetRawLower.contains(it) }.toSet()

        val normTargetAuthors = targetAuthor.orEmpty()
            .split(Regex("""\s*(?:,|&|/|;|\bfeat\.?\b|\bft\.?\b|\band\b|\bx\b)\s*""", RegexOption.IGNORE_CASE))
            .map { normalizeTrackText(it).replace(Regex("""\s*-\s*topic$"""), "").trim() }
            .filter { it.isNotBlank() }

        return hits
            .filterIsInstance<SongItem>()
            .filter { it.id != excludedVideoId && (!excludeSyntheticIds || !it.id.startsWith("ytp_")) }
            .distinctBy { it.id }
            .mapNotNull { candidate ->
                val candRawLower = candidate.title.lowercase(java.util.Locale.ROOT)
                // Reject covers/remixes/live/slowed versions unless the original track has that tag
                val unexpectedTag = fallbackVersionTags.any { tag ->
                    tag !in requiredVersionTags && candRawLower.contains(tag)
                }
                if (unexpectedTag) return@mapNotNull null

                val normCandTitle = normalizeTrackText(candidate.title)
                if (normCandTitle.isBlank()) return@mapNotNull null
                val candTitleTokens = normCandTitle.split(' ').filter { it.length > 1 }.toSet()
                    .ifEmpty { normCandTitle.split(' ').filter { it.isNotBlank() }.toSet() }

                val titleOverlap = if (targetTitleTokens.isNotEmpty()) {
                    targetTitleTokens.intersect(candTitleTokens).size.toDouble() / targetTitleTokens.size.toDouble()
                } else 0.0
                val exactTitleMatch = normCandTitle == normTargetTitle
                val containsTitleMatch = normCandTitle.contains(normTargetTitle) || normTargetTitle.contains(normCandTitle)

                if (!exactTitleMatch && !containsTitleMatch && titleOverlap < 0.65) {
                    return@mapNotNull null
                }

                var score = when {
                    exactTitleMatch -> 100
                    containsTitleMatch -> 70
                    else -> (titleOverlap * 65).toInt()
                }

                if (normTargetAuthors.isNotEmpty()) {
                    val candAuthorsNorm = candidate.artists.map { normalizeTrackText(it.name) }
                    val candArtistBlob = candAuthorsNorm.joinToString(" ")
                    val exactArtist = normTargetAuthors.any { ta -> candAuthorsNorm.any { ca -> ca == ta } }
                    val partialArtist = normTargetAuthors.any { ta ->
                        candArtistBlob.contains(ta) || candAuthorsNorm.any { ca -> ca.isNotBlank() && ta.contains(ca) }
                    }
                    when {
                        exactArtist -> score += 60
                        partialArtist -> score += 35
                        else -> return@mapNotNull null // Never substitute a different artist
                    }
                }

                val candDurationSec = candidate.duration
                if (targetDurationSec != null && targetDurationSec > 0 && candDurationSec != null && candDurationSec > 0) {
                    val diff = kotlin.math.abs(candDurationSec - targetDurationSec)
                    val maxAllowedDiff = maxOf(20, (targetDurationSec * 0.15f).toInt())
                    if (diff > maxAllowedDiff) return@mapNotNull null
                    score += (20 - minOf(diff, 20))
                }

                candidate.id to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(3)
    }

    private suspend fun getWebClientPoTokenOrNull(videoId: String, sessionId: String?): PoTokenResult? {
        if (sessionId == null) {
            Log.d(TAG, "[$videoId] Session identifier is null")
            return null
        }
        try {
            return poTokenGenerator.getWebClientPoToken(videoId, sessionId)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "[$videoId] PO token generation failed: ${e.message}")
        }
        return null
    }
}