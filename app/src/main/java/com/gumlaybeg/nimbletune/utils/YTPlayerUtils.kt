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
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient

object YTPlayerUtils {

    private const val TAG = "YTPlayerUtils"

    private val httpClient = OkHttpClient.Builder()
        .proxy(YouTube.proxy)
        .build()

    private val poTokenGenerator = PoTokenGenerator()

    private fun userAgentForClientParam(clientParam: String?): String = when (clientParam) {
        "IOS" -> IOS.userAgent
        "IOS_MUSIC" -> IOS_MUSIC.userAgent
        "VISIONOS" -> VISIONOS.userAgent
        "ANDROID_VR" -> ANDROID_VR_NO_AUTH.userAgent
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
        else -> YouTubeClient.USER_AGENT_WEB
    }

    private fun isNativeAppClientParam(clientParam: String?): Boolean = clientParam in setOf(
        "IOS", "IOS_MUSIC", "VISIONOS", "ANDROID", "ANDROID_VR",
        "ANDROID_MUSIC", "ANDROID_CREATOR", "ANDROID_TESTSUITE", "ANDROID_UNPLUGGED"
    )

    fun createPlaybackOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .proxy(YouTube.proxy)
            .addInterceptor { chain ->
                val request = chain.request()
                val url = request.url
                val host = url.host
                if (host.contains("googlevideo.com") || host.contains("youtube.com")) {
                    val clientParam = url.queryParameter("c")
                    val userAgent = userAgentForClientParam(clientParam)
                    val newRequestBuilder = request.newBuilder()
                        .header("User-Agent", userAgent)
                    if (!isNativeAppClientParam(clientParam)) {
                        newRequestBuilder
                            .header("Referer", "https://www.youtube.com/")
                            .header("Origin", "https://www.youtube.com")
                    }
                    chain.proceed(newRequestBuilder.build())
                } else {
                    chain.proceed(request)
                }
            }
            .build()
    }

    val MAIN_CLIENT: YouTubeClient = VISIONOS

    val STREAM_FALLBACK_CLIENTS: Array<YouTubeClient> = arrayOf(
        ANDROID_MUSIC,
        IOS_MUSIC,
        ANDROID_NO_SDK,
        IOS,
        IPADOS,
        MOBILE,
        ANDROID_VR_NO_AUTH,
        ANDROID_VR_1_65_10,
        ANDROID_VR_1_61_48,
        ANDROID_VR_1_43_32,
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
        PlaybackClient.ANDROID_VR_NO_AUTH -> "Android VR (1.37 · No Auth)"
        PlaybackClient.ANDROID_VR_1_65_10 -> "Android VR 1.65 (1.65.10)"
        PlaybackClient.ANDROID_VR_1_61_48 -> "Android VR 1.61 (1.61.48)"
        PlaybackClient.ANDROID_VR_1_43_32 -> "Android VR 1.43 (1.43.32)"
        PlaybackClient.ANDROID_MUSIC -> "Android Music (7.27.52)"
        PlaybackClient.IOS_MUSIC -> "iOS Music (7.27.0)"
        PlaybackClient.IOS -> "iOS (19.29.1)"
        PlaybackClient.IPADOS -> "iPadOS (19.22.3)"
        PlaybackClient.MOBILE -> "Android Mobile (21.10.38)"
        PlaybackClient.ANDROID_NO_SDK -> "Android No SDK (21.10.38)"
        PlaybackClient.ANDROID_CREATOR -> "Android Studio (23.47.101)"
        PlaybackClient.ANDROID_UNPLUGGED -> "Android TV (8.49.0)"
        PlaybackClient.ANDROID_TESTSUITE -> "Android TestSuite (1.9)"
        PlaybackClient.MWEB -> "Mobile Web (MWEB)"
        PlaybackClient.WEB_MUSIC -> "Web Music (WEB_REMIX)"
        PlaybackClient.WEB_REMIX -> "YouTube Music Web (1.20260114)"
        PlaybackClient.WEB_SAFARI -> "Web Safari (macOS)"
        PlaybackClient.WEB -> "Web (Desktop Chrome)"
        PlaybackClient.WEB_EMBEDDED -> "Web Embedded Player"
        PlaybackClient.WEB_CREATOR -> "Web Creator (Login)"
        PlaybackClient.TVHTML5 -> "TV HTML5 (Login)"
        PlaybackClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER -> "TV HTML5 Embedded (Login)"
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
    )

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        playedFormat: FormatEntity?,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
        preferredClient: PlaybackClient = PlaybackClient.AUTO,
    ): Result<PlaybackData> = runCatching {
        Log.d(TAG, "Playback info requested: $videoId (preferredClient=$preferredClient)")

        val signatureTimestamp = getSignatureTimestampOrNull(videoId)

        val isLoggedIn = YouTube.cookie != null
        val sessionId = if (isLoggedIn) {
            YouTube.dataSyncId
        } else {
            YouTube.visitorData
        }

        Log.d(TAG, "[$videoId] signatureTimestamp: $signatureTimestamp, isLoggedIn: $isLoggedIn")

        val (webPlayerPot, webStreamingPot) = getWebClientPoTokenOrNull(videoId, sessionId)?.let {
            Pair(it.playerRequestPoToken, it.streamingDataPoToken)
        } ?: Pair(null, null).also {
            Log.w(TAG, "[$videoId] No po token")
        }

        val preferredYtClient = preferredClient.toYouTubeClient()
        val defaultClients = listOf(MAIN_CLIENT) + STREAM_FALLBACK_CLIENTS.toList()
        val candidateClients = if (preferredYtClient != null) {
            buildList {
                add(preferredYtClient)
                defaultClients.filterTo(this) { it !== preferredYtClient }
            }
        } else {
            defaultClients
        }

        var format: PlayerResponse.StreamingData.Format? = null
        var streamUrl: String? = null
        var streamExpiresInSeconds: Int? = null
        var streamPlayerResponse: PlayerResponse? = null
        var firstPlayerResponse: PlayerResponse? = null
        var resolvedClient: YouTubeClient? = null

        for ((index, client) in candidateClients.withIndex()) {
            format = null
            streamUrl = null
            streamExpiresInSeconds = null

            if (index > 0 && client.loginRequired && !isLoggedIn) {
                continue
            }

            Log.d(TAG, "Trying client: ${client.friendlyName ?: client.clientName} (${client.clientName})")

            val response = YouTube.player(
                client = client,
                videoId = videoId,
                playlistId = playlistId,
                signatureTimestamp = signatureTimestamp,
                poToken = webPlayerPot
            ).getOrNull()

            if (firstPlayerResponse == null && response != null) {
                firstPlayerResponse = response
            }
            streamPlayerResponse = response

            Log.d(TAG, "[$videoId] stream client: ${client.clientName}, playabilityStatus: ${streamPlayerResponse?.playabilityStatus?.status}")

            if (streamPlayerResponse?.playabilityStatus?.status == "OK") {
                format = findFormat(
                    streamPlayerResponse,
                    playedFormat,
                    audioQuality,
                    connectivityManager,
                ) ?: continue
                streamUrl = findUrlOrNull(format, videoId) ?: continue
                streamExpiresInSeconds = streamPlayerResponse.streamingData?.expiresInSeconds ?: 14400

                if (client.useWebPoTokens && webStreamingPot != null) {
                    streamUrl += "&pot=$webStreamingPot"
                }

                if (index == candidateClients.lastIndex || validateStatus(streamUrl)) {
                    Log.i(TAG, "[$videoId] [${client.clientName}] found working stream")
                    resolvedClient = client
                    break
                } else {
                    Log.w(TAG, "[$videoId] [${client.clientName}] got bad http status code")
                }
            }
        }

        if (streamPlayerResponse == null) {
            throw Exception("Bad stream player response")
        }
        if (streamPlayerResponse.playabilityStatus.status != "OK") {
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
        Log.d(TAG, "[$videoId] resolved via ${finalClient.clientName}, stream url: $streamUrl")

        val audioConfig = streamPlayerResponse.playerConfig?.audioConfig
            ?: firstPlayerResponse?.playerConfig?.audioConfig
        val videoDetails = streamPlayerResponse.videoDetails
            ?: firstPlayerResponse?.videoDetails
        val playbackTracking = streamPlayerResponse.playbackTracking
            ?: firstPlayerResponse?.playbackTracking

        PlaybackData(
            audioConfig,
            videoDetails,
            playbackTracking,
            format,
            streamUrl,
            streamExpiresInSeconds,
            finalClient,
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
            val matchingFormat = adaptiveFormats.find { it.itag == playedFormat.itag }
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

    fun validateStatus(url: String): Boolean {
        try {
            val httpUrl = url.toHttpUrlOrNull()
            val clientParam = httpUrl?.queryParameter("c")
            val userAgent = userAgentForClientParam(clientParam)
            val requestBuilder = okhttp3.Request.Builder()
                .get()
                .url(url)
                .addHeader("Range", "bytes=0-1024")
                .addHeader("User-Agent", userAgent)
            if (!isNativeAppClientParam(clientParam)) {
                requestBuilder
                    .addHeader("Referer", "https://www.youtube.com/")
                    .addHeader("Origin", "https://www.youtube.com")
            }

            val response = httpClient.newCall(requestBuilder.build()).execute()
            val isSuccess = response.isSuccessful || response.code == 206
            response.close()
            Log.d(TAG, "URL validation result: $isSuccess (${response.code})")
            return isSuccess
        } catch (e: Exception) {
            reportException(e)
        }
        return false
    }

    private fun getSignatureTimestampOrNull(videoId: String): Int? {
        return NewPipeExtractor.getSignatureTimestamp(videoId)
            .onFailure { reportException(it) }
            .getOrNull()
    }

    private fun findUrlOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String
    ): String? {
        return NewPipeExtractor.getStreamUrl(format, videoId)
    }

    private fun getWebClientPoTokenOrNull(videoId: String, sessionId: String?): PoTokenResult? {
        if (sessionId == null) {
            Log.d(TAG, "[$videoId] Session identifier is null")
            return null
        }
        try {
            return poTokenGenerator.getWebClientPoToken(videoId, sessionId)
        } catch (e: Exception) {
            reportException(e)
        }
        return null
    }
}