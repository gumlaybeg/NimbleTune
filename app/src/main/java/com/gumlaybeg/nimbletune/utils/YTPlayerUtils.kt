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
import com.gumlaybeg.nimbletune.constants.PlaybackClient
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

    fun markLastVideoClientFailed(videoId: String) {
        val clientName = lastResolvedVideoClient.remove(videoId) ?: return
        TubeXPlayer.markStreamClientFailed(videoId, clientName)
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
        else -> MAIN_CLIENT.copy(clientName = name, friendlyName = "$name (tubex)")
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
                val tubexHeaders = TubeXPlayer.getHeadersForUrl(urlString)
                if (!tubexHeaders.isNullOrEmpty()) {
                    val builder = request.newBuilder()
                    tubexHeaders.forEach { (k, v) -> builder.header(k, v) }
                    if (!tubexHeaders.containsKey("Accept-Encoding")) {
                        builder.header("Accept-Encoding", "identity")
                    }
                    chain.proceed(builder.build())
                } else if (host.contains("googlevideo.com") || host.contains("youtube.com")) {
                    val hintedClient = urlClientHints[urlString]
                    val clientParam = url.queryParameter("c")?.uppercase()
                    val clientVersion = url.queryParameter("cver")
                    val userAgent = hintedClient?.userAgent ?: userAgentForClientParam(clientParam, clientVersion)
                    val isNative = hintedClient?.isNativeClient() ?: isNativeAppClientParam(clientParam)
                    val newRequestBuilder = request.newBuilder()
                        .header("User-Agent", userAgent)
                        .header("Accept-Encoding", "identity")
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
                        newRequestBuilder
                            .header("Referer", referer)
                            .header("Origin", origin)
                    }
                    chain.proceed(newRequestBuilder.build())
                } else {
                    chain.proceed(request)
                }
            }
            .build()
    }

    fun createPlaybackOkHttpClient(): OkHttpClient = sharedPlaybackHttpClient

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

    fun PlaybackClient.toYouTubeClient(): YouTubeClient? = when (this) {
        PlaybackClient.AUTO -> null
        PlaybackClient.VISIONOS -> VISIONOS
        PlaybackClient.ANDROID_VR_NO_AUTH -> ANDROID_VR_NO_AUTH
        PlaybackClient.ANDROID_VR_1_65_10 -> ANDROID_VR_1_65_10
        PlaybackClient.ANDROID_VR_1_61_48 -> ANDROID_VR_1_61_48
        PlaybackClient.ANDROID_VR_1_43_32 -> ANDROID_VR_1_43_32
        PlaybackClient.ANDROID_MUSIC -> ANDROID_MUSIC
        PlaybackClient.IOS_MUSIC -> IOS_MUSIC
        PlaybackClient.IOS -> IOS
        PlaybackClient.IPADOS -> IPADOS
        PlaybackClient.MOBILE -> MOBILE
        PlaybackClient.ANDROID_NO_SDK -> ANDROID_NO_SDK
        PlaybackClient.ANDROID_CREATOR -> ANDROID_CREATOR
        PlaybackClient.ANDROID_UNPLUGGED -> ANDROID_UNPLUGGED
        PlaybackClient.ANDROID_TESTSUITE -> ANDROID_TESTSUITE
        PlaybackClient.MWEB -> MWEB
        PlaybackClient.WEB_MUSIC -> WEB_MUSIC
        PlaybackClient.WEB_REMIX -> WEB_REMIX
        PlaybackClient.WEB_SAFARI -> WEB_SAFARI
        PlaybackClient.WEB -> WEB
        PlaybackClient.WEB_EMBEDDED -> WEB_EMBEDDED
        PlaybackClient.WEB_CREATOR -> WEB_CREATOR
        PlaybackClient.TVHTML5 -> TVHTML5
        PlaybackClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER -> TVHTML5_SIMPLY_EMBEDDED_PLAYER
        PlaybackClient.TVHTML5_SIMPLY -> TVHTML5_SIMPLY
    }

    fun PlaybackClient.displayName(): String = when (this) {
        PlaybackClient.AUTO -> "Auto (Recommended)"
        PlaybackClient.VISIONOS -> "visionOS (0.1)"
        PlaybackClient.ANDROID_VR_NO_AUTH -> "Android VR (1.61 · No Auth)"
        PlaybackClient.ANDROID_VR_1_65_10 -> "Android VR 1.65 (1.65.10)"
        PlaybackClient.ANDROID_VR_1_61_48 -> "Android VR 1.61 (1.61.48)"
        PlaybackClient.ANDROID_VR_1_43_32 -> "Android VR 1.43 (1.43.32)"
        PlaybackClient.ANDROID_MUSIC -> "Android Music (7.27.52)"
        PlaybackClient.IOS_MUSIC -> "iOS Music (7.27.0)"
        PlaybackClient.IOS -> "iOS (21.03.1)"
        PlaybackClient.IPADOS -> "iPadOS (21.03.3)"
        PlaybackClient.MOBILE -> "Android Mobile (21.03.38)"
        PlaybackClient.ANDROID_NO_SDK -> "Android No SDK (21.03.38)"
        PlaybackClient.ANDROID_CREATOR -> "Android Studio (25.03.101)"
        PlaybackClient.ANDROID_UNPLUGGED -> "Android TV (8.49.0)"
        PlaybackClient.ANDROID_TESTSUITE -> "Android TestSuite (1.9)"
        PlaybackClient.MWEB -> "Mobile Web (MWEB)"
        PlaybackClient.WEB_MUSIC -> "Web Music (WEB_REMIX)"
        PlaybackClient.WEB_REMIX -> "YouTube Music Web (1.20261115)"
        PlaybackClient.WEB_SAFARI -> "Web Safari (macOS)"
        PlaybackClient.WEB -> "Web (Desktop Firefox)"
        PlaybackClient.WEB_EMBEDDED -> "Web Embedded Player"
        PlaybackClient.WEB_CREATOR -> "Web Creator (Login)"
        PlaybackClient.TVHTML5 -> "TV HTML5 (Cobalt)"
        PlaybackClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER -> "TV HTML5 Embedded"
        PlaybackClient.TVHTML5_SIMPLY -> "TV HTML5 Simply (1.0)"
    }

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
    )

    data class VideoStreamData(
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val client: YouTubeClient,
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
    )

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        playedFormat: FormatEntity?,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
        preferredClient: PlaybackClient = PlaybackClient.AUTO,
        allowFallback: Boolean = true,
        fallbackTitle: String? = null,
        fallbackAuthor: String? = null,
    ): Result<PlaybackData> = runCatching {
        Log.d(TAG, "Playback info requested: $videoId (preferredClient=$preferredClient)")

        if (videoId.startsWith("ytp_") && allowFallback) {
            val queryTitle = fallbackTitle?.takeIf { it.isNotBlank() }
            val queryAuthor = fallbackAuthor?.takeIf { it.isNotBlank() }
            if (!queryTitle.isNullOrBlank()) {
                val searchQuery = if (!queryAuthor.isNullOrBlank()) "$queryTitle $queryAuthor" else queryTitle
                DebugLogManager.logInfo(TAG, "[$videoId] Synthetic Premium track, executing direct fallback search: $searchQuery")
                val songHits = runCatching {
                    YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                }.getOrNull().orEmpty()
                val videoHits = if (songHits.none { it is SongItem && !it.id.startsWith("ytp_") }) {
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
                    val fallbackData = playerResponseForPlayback(
                        videoId = fallbackVideoId,
                        playlistId = null,
                        playedFormat = null,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                        preferredClient = preferredClient,
                        allowFallback = false,
                    ).getOrNull()
                    if (fallbackData != null) {
                        DebugLogManager.logInfo(TAG, "[$videoId] Resolved playable fallback for synthetic track: $fallbackVideoId")
                        return@runCatching fallbackData.copy(
                            fallbackReason = "Premium playback fallback ($videoId -> $fallbackVideoId)"
                        )
                    }
                }
            }
        }

        val preferredYtClientForTubex = preferredClient.toYouTubeClient()
        if (!videoId.startsWith("ytp_")) {
            val tubexResult = TubeXPlayer.playerResponseForPlayback(
                videoId = videoId,
                playlistId = playlistId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                preferredClientOverrideId = preferredYtClientForTubex?.clientName,
            )
            tubexResult.getOrNull()?.let { tubexData ->
                val resolvedYtClient = clientForStreamName(tubexData.streamClient)
                trackUrlClientHint(tubexData.streamUrl, resolvedYtClient)
                lastResolvedAudioClient[videoId] = tubexData.streamClient
                val fallbackNote = if (
                    preferredYtClientForTubex != null &&
                    !resolvedYtClient.clientName.equals(preferredYtClientForTubex.clientName, ignoreCase = true)
                ) {
                    "Preferred client unavailable; resolved via tubex/${tubexData.streamClient}"
                } else null
                DebugLogManager.logInfo(
                    TAG,
                    "[$videoId] Resolved audio (${tubexData.format.mimeType.substringBefore(';')}, itag=${tubexData.format.itag}) via tubex/${tubexData.streamClient}"
                )
                return@runCatching PlaybackData(
                    audioConfig = tubexData.audioConfig,
                    videoDetails = tubexData.videoDetails,
                    playbackTracking = tubexData.playbackTracking,
                    format = tubexData.format,
                    streamUrl = tubexData.streamUrl,
                    streamExpiresInSeconds = tubexData.streamExpiresInSeconds,
                    client = resolvedYtClient,
                    requestedClient = preferredYtClientForTubex,
                    fallbackReason = fallbackNote,
                )
            }
            tubexResult.exceptionOrNull()?.let { error ->
                DebugLogManager.logWarn(
                    TAG,
                    "[$videoId] tubex audio extraction failed (${error.message}); falling back to legacy clients"
                )
            }
        }

        val isLoggedIn = YouTube.cookie != null
        val sessionId = if (isLoggedIn) {
            YouTube.dataSyncId
        } else {
            YouTube.visitorData?.takeIf { it.isNotBlank() }
                ?: withTimeoutOrNull(4_000L) { YouTube.refreshVisitorData().getOrNull() }
        }

        var signatureTimestampLoaded = false
        var cachedSignatureTimestamp: Int? = null
        fun ensureSignatureTimestamp(): Int? {
            if (!signatureTimestampLoaded) {
                signatureTimestampLoaded = true
                cachedSignatureTimestamp = getSignatureTimestampOrNull(videoId)
                Log.d(TAG, "[$videoId] signatureTimestamp: $cachedSignatureTimestamp, isLoggedIn: $isLoggedIn")
            }
            return cachedSignatureTimestamp
        }

        var poTokensLoaded = false
        var cachedWebPlayerPot: String? = null
        var cachedWebStreamingPot: String? = null
        suspend fun ensureWebPoTokens(): Pair<String?, String?> {
            if (!poTokensLoaded) {
                poTokensLoaded = true
                val pair = getWebClientPoTokenOrNull(videoId, sessionId)?.let {
                    Pair(it.playerRequestPoToken, it.streamingDataPoToken)
                } ?: Pair(null, null).also {
                    Log.w(TAG, "[$videoId] No po token")
                }
                cachedWebPlayerPot = pair.first
                cachedWebStreamingPot = pair.second
            }
            return cachedWebPlayerPot to cachedWebStreamingPot
        }

        val excludedAudioClients = failedAudioClients[videoId]?.toSet().orEmpty()
        val preferredYtClient = preferredClient.toYouTubeClient()
        val defaultClients = listOf(MAIN_CLIENT) + STREAM_FALLBACK_CLIENTS.toList()
        val orderedClients = if (preferredYtClient != null) {
            buildList {
                add(preferredYtClient)
                defaultClients.filterTo(this) { it !== preferredYtClient }
            }
        } else {
            defaultClients
        }
        val candidateClients = orderedClients.filter { it.profileKey() !in excludedAudioClients }
            .ifEmpty { orderedClients }

        var format: PlayerResponse.StreamingData.Format? = null
        var streamUrl: String? = null
        var streamExpiresInSeconds: Int? = null
        var streamPlayerResponse: PlayerResponse? = null
        var firstPlayerResponse: PlayerResponse? = null
        var resolvedClient: YouTubeClient? = null
        var resolvedStreamingPot: String? = null
        var preferredFailureReason: String? = null
        val failureReasons = mutableListOf<String>()

        for ((index, client) in candidateClients.withIndex()) {
            format = null
            streamUrl = null
            streamExpiresInSeconds = null

            if (index > 0 && client.loginRequired && !isLoggedIn) {
                continue
            }

            if (index == 0 && preferredYtClient != null && client.loginRequired && !isLoggedIn) {
                preferredFailureReason = "Login required"
                failureReasons += "${client.clientName}: login required"
                continue
            }

            Log.d(TAG, "Trying client: ${client.friendlyName ?: client.clientName} (${client.clientName})")

            val sts = if (client.useSignatureTimestamp) ensureSignatureTimestamp() else null
            val (webPlayerPot, webStreamingPot) = if (client.useWebPoTokens) ensureWebPoTokens() else (null to null)

            val responseResult = withTimeoutOrNull(PLAYER_REQUEST_TIMEOUT_MS) {
                YouTube.player(
                    client = client,
                    videoId = videoId,
                    playlistId = playlistId,
                    signatureTimestamp = sts,
                    poToken = webPlayerPot
                )
            }
            if (responseResult == null) {
                failureReasons += "${client.clientName}: request timeout"
                if (index == 0 && preferredYtClient != null) {
                    preferredFailureReason = "Request timeout"
                }
                continue
            }
            val response = responseResult.getOrNull()

            if (firstPlayerResponse == null && response != null) {
                firstPlayerResponse = response
            }
            streamPlayerResponse = response

            val status = streamPlayerResponse?.playabilityStatus?.status
            Log.d(TAG, "[$videoId] stream client: ${client.clientName}, playabilityStatus: $status")

            if (status == "OK") {
                val foundFormat = findFormat(
                    streamPlayerResponse!!,
                    playedFormat,
                    audioQuality,
                    connectivityManager,
                )
                if (foundFormat == null) {
                    failureReasons += "${client.clientName}: no audio format"
                    if (index == 0 && preferredYtClient != null) {
                        preferredFailureReason = "No compatible audio format"
                    }
                    continue
                }
                val foundUrl = findUrlOrNull(foundFormat, videoId)
                if (foundUrl == null) {
                    failureReasons += "${client.clientName}: decipher failed"
                    if (index == 0 && preferredYtClient != null) {
                        preferredFailureReason = "Stream URL could not be deciphered"
                    }
                    continue
                }

                var candidateUrl = foundUrl
                val expiresIn = streamPlayerResponse.streamingData?.expiresInSeconds ?: 14400
                if (client.useWebPoTokens && webStreamingPot != null) {
                    candidateUrl += "&pot=$webStreamingPot"
                }

                if (validateStatus(
                        url = candidateUrl,
                        client = client,
                        expectedMimeType = foundFormat.mimeType,
                        expectedContentLength = foundFormat.contentLength,
                    )
                ) {
                    Log.i(TAG, "[$videoId] [${client.profileKey()}] found working stream")
                    trackUrlClientHint(candidateUrl, client)
                    lastResolvedAudioClient[videoId] = client.profileKey()
                    format = foundFormat
                    streamUrl = candidateUrl
                    streamExpiresInSeconds = expiresIn
                    resolvedClient = client
                    resolvedStreamingPot = webStreamingPot
                    cachedOkResponses[videoId] = CachedPlayerResponseEntry(
                        client = client,
                        response = streamPlayerResponse,
                        webStreamingPot = webStreamingPot,
                        cachedAtMs = System.currentTimeMillis(),
                    )
                    break
                } else {
                    Log.w(TAG, "[$videoId] [${client.profileKey()}] got bad http status code")
                    failureReasons += "${client.friendlyName ?: client.clientName}: HTTP check failed"
                    if (index == 0 && preferredYtClient != null) {
                        preferredFailureReason = "HTTP stream validation failed"
                    }
                }
            } else {
                val reason = streamPlayerResponse?.playabilityStatus?.reason
                val shortReason = when {
                    responseResult.isFailure -> responseResult.exceptionOrNull()?.message ?: "request failed"
                    status != null && !reason.isNullOrBlank() -> "$status: $reason"
                    status != null -> "status=$status"
                    else -> "empty response"
                }
                failureReasons += "${client.clientName}: $shortReason"
                if (index == 0 && preferredYtClient != null) {
                    preferredFailureReason = shortReason
                }
            }
        }

        if (allowFallback && (format == null || streamUrl == null)) {
            val songTitle = firstPlayerResponse?.videoDetails?.title ?: streamPlayerResponse?.videoDetails?.title
            val songAuthor = firstPlayerResponse?.videoDetails?.author ?: streamPlayerResponse?.videoDetails?.author
            val nextMeta = if (songTitle.isNullOrBlank() || songAuthor.isNullOrBlank()) {
                runCatching {
                    YouTube.next(WatchEndpoint(videoId = videoId)).getOrNull()?.items?.firstOrNull()
                }.getOrNull()
            } else null
            val queryTitle = songTitle?.takeIf { it.isNotBlank() } ?: fallbackTitle?.takeIf { it.isNotBlank() } ?: nextMeta?.title
            val queryAuthor = songAuthor?.takeIf { it.isNotBlank() } ?: fallbackAuthor?.takeIf { it.isNotBlank() } ?: nextMeta?.artists?.firstOrNull()?.name

            if (!queryTitle.isNullOrBlank()) {
                val searchQuery = if (!queryAuthor.isNullOrBlank()) "$queryTitle $queryAuthor" else queryTitle
                DebugLogManager.logInfo(TAG, "[$videoId] Unplayable or Premium track, attempting fallback search: $searchQuery")
                val songHits = runCatching {
                    YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                }.getOrNull().orEmpty()
                val videoHits = if (songHits.none { it is SongItem && it.id != videoId }) {
                    runCatching {
                        YouTube.search(query = searchQuery, filter = YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.items
                    }.getOrNull().orEmpty()
                } else emptyList()

                val targetDurationSec = firstPlayerResponse?.videoDetails?.lengthSeconds?.toIntOrNull()
                    ?: streamPlayerResponse?.videoDetails?.lengthSeconds?.toIntOrNull()
                    ?: nextMeta?.duration
                val fallbackCandidates = selectFallbackCandidates(
                    hits = songHits + videoHits,
                    excludedVideoId = videoId,
                    targetTitle = queryTitle,
                    targetAuthor = queryAuthor,
                    targetDurationSec = targetDurationSec,
                    excludeSyntheticIds = true,
                )

                for (fallbackVideoId in fallbackCandidates) {
                    val fallbackData = playerResponseForPlayback(
                        videoId = fallbackVideoId,
                        playlistId = null,
                        playedFormat = null,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                        preferredClient = preferredClient,
                        allowFallback = false,
                    ).getOrNull()
                    if (fallbackData != null) {
                        DebugLogManager.logInfo(TAG, "[$videoId] Resolved verified playable fallback: $fallbackVideoId")
                        return@runCatching fallbackData.copy(
                            videoDetails = firstPlayerResponse?.videoDetails ?: fallbackData.videoDetails,
                            audioConfig = firstPlayerResponse?.playerConfig?.audioConfig ?: fallbackData.audioConfig,
                            fallbackReason = "Verified fallback ($videoId -> $fallbackVideoId)"
                        )
                    }
                }
            }
        }

        if (streamPlayerResponse == null) {
            val summary = failureReasons.take(6).joinToString("; ")
            DebugLogManager.logWarn(TAG, "[$videoId] Audio resolution failed ($summary)")
            throw Exception("Bad stream player response ($summary)")
        }
        if (streamPlayerResponse.playabilityStatus.status != "OK") {
            val summary = failureReasons.take(6).joinToString("; ")
            DebugLogManager.logWarn(TAG, "[$videoId] Audio unplayable ($summary)")
            throw PlaybackException(
                streamPlayerResponse.playabilityStatus.reason ?: "Unknown playback error",
                null,
                PlaybackException.ERROR_CODE_REMOTE_ERROR
            )
        }
        if (streamExpiresInSeconds == null) {
            Log.w(TAG, "[$videoId] Missing stream expire time, using default")
            streamExpiresInSeconds = 14400
        }
        if (format == null) {
            throw Exception("Could not find format")
        }
        if (streamUrl == null) {
            throw Exception("Could not find stream url")
        }

        val finalClient = resolvedClient ?: candidateClients.last()
        val fallbackNote = if (preferredYtClient != null && finalClient !== preferredYtClient) {
            preferredFailureReason ?: "Client unavailable"
        } else null

        val skipped = if (failureReasons.isNotEmpty()) " [skipped: ${failureReasons.take(4).joinToString("; ")}]" else ""
        Log.d(TAG, "[$videoId] resolved via ${finalClient.clientName}, stream url: $streamUrl")
        DebugLogManager.logInfo(
            TAG,
            "[$videoId] Resolved audio (${format.mimeType.substringBefore(';')}, itag=${format.itag}) via ${finalClient.clientName}$skipped"
        )

        val audioConfig = streamPlayerResponse.playerConfig?.audioConfig
            ?: firstPlayerResponse?.playerConfig?.audioConfig
        val videoDetails = streamPlayerResponse.videoDetails
            ?: firstPlayerResponse?.videoDetails
        val playbackTracking = streamPlayerResponse.playbackTracking
            ?: firstPlayerResponse?.playbackTracking

        PlaybackData(
            audioConfig = audioConfig,
            videoDetails = videoDetails,
            playbackTracking = playbackTracking,
            format = format,
            streamUrl = streamUrl,
            streamExpiresInSeconds = streamExpiresInSeconds,
            client = finalClient,
            requestedClient = preferredYtClient,
            fallbackReason = fallbackNote,
        )
    }

    suspend fun videoStreamForPlayback(
        videoId: String,
        preferredClient: PlaybackClient = PlaybackClient.AUTO,
    ): Result<VideoStreamData> = runCatching {
        val excludedClientNames = failedVideoClients[videoId]?.toSet().orEmpty()
        val now = System.currentTimeMillis()
        val preferredYtClient = preferredClient.toYouTubeClient()
        cachedOkResponses[videoId]?.takeIf {
            now - it.cachedAtMs < 120_000L &&
                it.client.profileKey() !in excludedClientNames &&
                (preferredYtClient == null || it.client === preferredYtClient)
        }?.let { cached ->
            val adaptive = cached.response.streamingData?.adaptiveFormats
            val videoFmt = if (!adaptive.isNullOrEmpty()) findBestVideoFormat(adaptive) else null
            val isPreferredVideoCodec = videoFmt?.mimeType?.contains("avc1", ignoreCase = true) == true
            if (videoFmt != null && (videoFmt.height ?: 0) >= 1080 && (isPreferredVideoCodec || cached.client !== VISIONOS)) {
                var url = findUrlOrNull(videoFmt, videoId)
                if (url != null) {
                    if (cached.client.useWebPoTokens && cached.webStreamingPot != null) {
                        url += "&pot=${cached.webStreamingPot}"
                    }
                    if (validateStatus(
                            url = url,
                            client = cached.client,
                            expectedMimeType = videoFmt.mimeType,
                            expectedContentLength = videoFmt.contentLength,
                        )
                    ) {
                        trackUrlClientHint(url, cached.client)
                        lastResolvedVideoClient[videoId] = cached.client.profileKey()
                        DebugLogManager.logInfo(
                            TAG,
                            "[$videoId] Resolved ${videoFmt.height}p video (${videoFmt.mimeType.substringBefore(';')}, itag=${videoFmt.itag}) from shared ${cached.client.clientName} response",
                        )
                        return@runCatching VideoStreamData(
                            format = videoFmt,
                            streamUrl = url,
                            streamExpiresInSeconds = cached.response.streamingData?.expiresInSeconds ?: 14400,
                            client = cached.client,
                        )
                    }
                }
            }
        }

        // Try tubex video stream resolution first when no specific legacy client is forced
        if (preferredYtClient == null) {
            val tubexVideo = TubeXPlayer.resolveVideoStream(videoId = videoId, maxHeight = 1080)
            tubexVideo.getOrNull()?.let { data ->
                if (data.streamClient !in excludedClientNames &&
                    validateStatus(
                        url = data.streamUrl,
                        client = clientForStreamName(data.streamClient),
                        expectedMimeType = data.format.mimeType,
                        expectedContentLength = data.format.contentLength,
                    )
                ) {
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
                        "[$videoId] Resolved ${mappedFormat.height}p video (${mappedFormat.mimeType.substringBefore(';')}, itag=${mappedFormat.itag}) via tubex/${data.streamClient}",
                    )
                    return@runCatching VideoStreamData(
                        format = mappedFormat,
                        streamUrl = data.streamUrl,
                        streamExpiresInSeconds = data.streamExpiresInSeconds,
                        client = mappedClient,
                    )
                }
            }
            tubexVideo.exceptionOrNull()?.let { err ->
                DebugLogManager.logWarn(
                    TAG,
                    "[$videoId] tubex video resolution failed (${err.message}); falling back to legacy clients",
                )
            }
        }

        val isLoggedIn = YouTube.cookie != null
        val sessionId = if (isLoggedIn) {
            YouTube.dataSyncId
        } else {
            YouTube.visitorData?.takeIf { it.isNotBlank() }
                ?: withTimeoutOrNull(4_000L) { YouTube.refreshVisitorData().getOrNull() }
        }

        var signatureTimestampLoaded = false
        var cachedSignatureTimestamp: Int? = null
        fun ensureSignatureTimestamp(): Int? {
            if (!signatureTimestampLoaded) {
                signatureTimestampLoaded = true
                cachedSignatureTimestamp = getSignatureTimestampOrNull(videoId)
            }
            return cachedSignatureTimestamp
        }

        var poTokensLoaded = false
        var cachedWebPlayerPot: String? = null
        var cachedWebStreamingPot: String? = null
        suspend fun ensureWebPoTokens(): Pair<String?, String?> {
            if (!poTokensLoaded) {
                poTokensLoaded = true
                val pair = getWebClientPoTokenOrNull(videoId, sessionId)?.let {
                    it.playerRequestPoToken to it.streamingDataPoToken
                } ?: (null to null)
                cachedWebPlayerPot = pair.first
                cachedWebStreamingPot = pair.second
            }
            return cachedWebPlayerPot to cachedWebStreamingPot
        }

        val allOrderedClients = buildList {
            preferredYtClient?.let { add(it) }
            listOf(
                ANDROID_VR_1_61_48,
                ANDROID_VR_1_65_10,
                ANDROID_VR_NO_AUTH,
                ANDROID_VR_1_43_32,
                IPADOS,
                IOS,
                VISIONOS,
                WEB_REMIX,
                TVHTML5_SIMPLY,
                ANDROID_CREATOR,
                MOBILE,
                WEB,
                MWEB,
                ANDROID_TESTSUITE,
            ).filterTo(this) { c -> none { it === c } }
        }
        val videoClients = allOrderedClients.filter { it.profileKey() !in excludedClientNames }
            .ifEmpty { allOrderedClients }

        var fallbackCandidate: VideoStreamData? = null
        val failureReasons = mutableListOf<String>()

        for (client in videoClients) {
            if (client.loginRequired && !isLoggedIn) continue
            val sts = if (client.useSignatureTimestamp) ensureSignatureTimestamp() else null
            val (webPlayerPot, webStreamingPot) = if (client.useWebPoTokens) ensureWebPoTokens() else (null to null)

            val responseResult = withTimeoutOrNull(PLAYER_REQUEST_TIMEOUT_MS) {
                YouTube.player(
                    client = client,
                    videoId = videoId,
                    playlistId = null,
                    signatureTimestamp = sts,
                    poToken = webPlayerPot,
                )
            }
            if (responseResult == null) {
                failureReasons += "${client.clientName}: request timeout"
                continue
            }
            val response = responseResult.getOrNull()
            if (response == null) {
                failureReasons += "${client.clientName}: ${responseResult.exceptionOrNull()?.message ?: "null response"}"
                continue
            }

            if (response.playabilityStatus.status != "OK") {
                failureReasons += "${client.clientName}: status=${response.playabilityStatus.status}"
                continue
            }
            val adaptiveFormats = response.streamingData?.adaptiveFormats
            if (adaptiveFormats.isNullOrEmpty()) {
                failureReasons += "${client.clientName}: no adaptiveFormats"
                continue
            }
            val videoFormat = findBestVideoFormat(adaptiveFormats)
            if (videoFormat == null) {
                failureReasons += "${client.clientName}: no video format"
                continue
            }
            var url = findUrlOrNull(videoFormat, videoId)
            if (url == null) {
                failureReasons += "${client.clientName}: decipher failed"
                continue
            }
            if (client.useWebPoTokens && webStreamingPot != null) {
                url += "&pot=$webStreamingPot"
            }
            if (!validateStatus(
                    url = url,
                    client = client,
                    expectedMimeType = videoFormat.mimeType,
                    expectedContentLength = videoFormat.contentLength,
                )
            ) {
                failureReasons += "${client.clientName}: HTTP/seek check failed (${videoFormat.height}p)"
                continue
            }

            trackUrlClientHint(url, client)
            val expiresIn = response.streamingData?.expiresInSeconds ?: 14400
            val data = VideoStreamData(
                format = videoFormat,
                streamUrl = url,
                streamExpiresInSeconds = expiresIn,
                client = client,
            )
            if ((videoFormat.height ?: 0) >= 1080) {
                lastResolvedVideoClient[videoId] = client.profileKey()
                val skipped = if (failureReasons.isNotEmpty()) " [skipped: ${failureReasons.take(4).joinToString("; ")}]" else ""
                DebugLogManager.logInfo(
                    TAG,
                    "[$videoId] Resolved ${videoFormat.height}p video (${videoFormat.mimeType.substringBefore(';')}, itag=${videoFormat.itag}) via ${client.clientName}$skipped",
                )
                return@runCatching data
            }
            if (fallbackCandidate == null || (videoFormat.height ?: 0) > (fallbackCandidate.format.height ?: 0)) {
                fallbackCandidate = data
            }
        }

        if (fallbackCandidate != null) {
            lastResolvedVideoClient[videoId] = fallbackCandidate.client.profileKey()
            val skipped = if (failureReasons.isNotEmpty()) " [skipped: ${failureReasons.take(4).joinToString("; ")}]" else ""
            DebugLogManager.logInfo(
                TAG,
                "[$videoId] Resolved fallback ${fallbackCandidate.format.height}p video (${fallbackCandidate.format.mimeType.substringBefore(';')}, itag=${fallbackCandidate.format.itag}) via ${fallbackCandidate.client.clientName}$skipped",
            )
            return@runCatching fallbackCandidate
        }

        val summary = failureReasons.take(6).joinToString("; ")
        DebugLogManager.logWarn(TAG, "[$videoId] No playable video stream found ($summary)")
        throw Exception("No playable video stream available for $videoId ($summary)")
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
        preferredClient: PlaybackClient = PlaybackClient.AUTO,
        allowFallback: Boolean = true,
    ): Result<ExportStreamData> = runCatching {
        val now = System.currentTimeMillis()
        val preferredYtClient = preferredClient.toYouTubeClient()
        cachedOkResponses[videoId]?.takeIf {
            now - it.cachedAtMs < 120_000L && (preferredYtClient == null || it.client === preferredYtClient)
        }?.let { cached ->
            val formats = cached.response.streamingData?.adaptiveFormats
            val fmt = if (!formats.isNullOrEmpty()) findBestAudioFormatForExport(formats, exportQuality) else null
            if (fmt != null) {
                var url = findUrlOrNull(fmt, videoId)
                if (url != null) {
                    if (cached.client.useWebPoTokens && cached.webStreamingPot != null) {
                        url += "&pot=${cached.webStreamingPot}"
                    }
                    if (validateStatus(url = url, client = cached.client, expectedContentLength = fmt.contentLength)) {
                        trackUrlClientHint(url, cached.client)
                        val (ext, mime) = resolveExtensionAndMime(fmt)
                        return@runCatching ExportStreamData(
                            format = fmt,
                            streamUrl = url,
                            extension = ext,
                            mimeType = mime,
                            client = cached.client,
                        )
                    }
                }
            }
        }

        val isLoggedIn = YouTube.cookie != null
        val sessionId = if (isLoggedIn) YouTube.dataSyncId else YouTube.visitorData
        var cachedSignatureTimestamp: Int? = null
        var stsLoaded = false
        var cachedWebPlayerPot: String? = null
        var cachedWebStreamingPot: String? = null
        var potLoaded = false

        val defaultClients = listOf(MAIN_CLIENT) + STREAM_FALLBACK_CLIENTS.toList()
        val clients = if (preferredYtClient != null) {
            listOf(preferredYtClient) + defaultClients.filter { it !== preferredYtClient }
        } else {
            defaultClients
        }

        var firstResponse: PlayerResponse? = null
        val failureReasons = mutableListOf<String>()
        for ((index, client) in clients.withIndex()) {
            if (client.loginRequired && !isLoggedIn) continue
            val sts = if (client.useSignatureTimestamp) {
                if (!stsLoaded) {
                    stsLoaded = true
                    cachedSignatureTimestamp = getSignatureTimestampOrNull(videoId)
                }
                cachedSignatureTimestamp
            } else null
            val (webPlayerPot, webStreamingPot) = if (client.useWebPoTokens) {
                if (!potLoaded) {
                    potLoaded = true
                    val pair = getWebClientPoTokenOrNull(videoId, sessionId)?.let {
                        it.playerRequestPoToken to it.streamingDataPoToken
                    } ?: (null to null)
                    cachedWebPlayerPot = pair.first
                    cachedWebStreamingPot = pair.second
                }
                cachedWebPlayerPot to cachedWebStreamingPot
            } else (null to null)

            val response = withTimeoutOrNull(PLAYER_REQUEST_TIMEOUT_MS) {
                YouTube.player(
                    client = client,
                    videoId = videoId,
                    playlistId = null,
                    signatureTimestamp = sts,
                    poToken = webPlayerPot,
                )
            }?.getOrNull() ?: continue

            if (firstResponse == null) {
                firstResponse = response
            }

            if (response.playabilityStatus.status != "OK") {
                failureReasons += "${client.clientName}: ${response.playabilityStatus.status}"
                continue
            }
            val adaptiveFormats = response.streamingData?.adaptiveFormats ?: continue
            val fmt = findBestAudioFormatForExport(adaptiveFormats, exportQuality) ?: continue
            var url = findUrlOrNull(fmt, videoId) ?: continue
            if (client.useWebPoTokens && webStreamingPot != null) {
                url += "&pot=$webStreamingPot"
            }
            if (validateStatus(
                    url = url,
                    client = client,
                    expectedMimeType = fmt.mimeType,
                    expectedContentLength = fmt.contentLength,
                )
            ) {
                trackUrlClientHint(url, client)
                cachedOkResponses[videoId] = CachedPlayerResponseEntry(
                    client = client,
                    response = response,
                    webStreamingPot = webStreamingPot,
                    cachedAtMs = System.currentTimeMillis(),
                )
                val (ext, mime) = resolveExtensionAndMime(fmt)
                return@runCatching ExportStreamData(
                    format = fmt,
                    streamUrl = url,
                    extension = ext,
                    mimeType = mime,
                    client = client,
                )
            }
        }

        if (allowFallback) {
            val songTitle = firstResponse?.videoDetails?.title
            val songAuthor = firstResponse?.videoDetails?.author
            val nextMeta = if (songTitle.isNullOrBlank() || songAuthor.isNullOrBlank()) {
                runCatching {
                    YouTube.next(WatchEndpoint(videoId = videoId)).getOrNull()?.items?.firstOrNull()
                }.getOrNull()
            } else null
            val queryTitle = songTitle?.takeIf { it.isNotBlank() } ?: nextMeta?.title
            val queryAuthor = songAuthor?.takeIf { it.isNotBlank() } ?: nextMeta?.artists?.firstOrNull()?.name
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
                val targetDurationSec = firstResponse?.videoDetails?.lengthSeconds?.toIntOrNull()
                    ?: nextMeta?.duration
                val candidates = selectFallbackCandidates(
                    hits = songHits + videoHits,
                    excludedVideoId = videoId,
                    targetTitle = queryTitle,
                    targetAuthor = queryAuthor,
                    targetDurationSec = targetDurationSec,
                    excludeSyntheticIds = true,
                )
                for (candidateId in candidates) {
                    val resolved = playerResponseForExport(
                        videoId = candidateId,
                        exportQuality = exportQuality,
                        preferredClient = preferredClient,
                        allowFallback = false,
                    ).getOrNull()
                    if (resolved != null) {
                        return@runCatching resolved
                    }
                }
            }
        }

        throw Exception("Unable to resolve exportable audio stream ($videoId): ${failureReasons.take(4).joinToString("; ")}")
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