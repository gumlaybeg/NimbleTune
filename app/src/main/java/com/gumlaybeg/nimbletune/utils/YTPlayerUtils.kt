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
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_NO_AUTH
import com.music.innertube.models.YouTubeClient.Companion.IOS
import com.music.innertube.models.YouTubeClient.Companion.IOS_MUSIC
import com.music.innertube.models.YouTubeClient.Companion.IPADOS
import com.music.innertube.models.YouTubeClient.Companion.MOBILE
import com.music.innertube.models.YouTubeClient.Companion.MWEB
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5_SIMPLY_EMBEDDED_PLAYER
import com.music.innertube.models.YouTubeClient.Companion.VISIONOS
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
        ANDROID_VR_1_61_48,
        ANDROID_VR_1_43_32,
        ANDROID_CREATOR,
        ANDROID_UNPLUGGED,
        ANDROID_TESTSUITE,
        MWEB,
        WEB_MUSIC,
        WEB_REMIX,
        WEB_SAFARI,
        WEB_EMBEDDED,
        TVHTML5,
        TVHTML5_SIMPLY_EMBEDDED_PLAYER,
        WEB_CREATOR,
    )

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val playbackTracking: PlayerResponse.PlaybackTracking?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
    )

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        playedFormat: FormatEntity?,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): Result<PlaybackData> = runCatching {
        Log.d(TAG, "Playback info requested: $videoId")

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

        val mainPlayerResponse =
            YouTube.player(
                client = MAIN_CLIENT,
                videoId = videoId,
                playlistId = playlistId,
                signatureTimestamp = signatureTimestamp,
                poToken = webPlayerPot
            ).getOrNull()

        var format: PlayerResponse.StreamingData.Format? = null
        var streamUrl: String? = null
        var streamExpiresInSeconds: Int? = null

        var streamPlayerResponse: PlayerResponse? = null
        for (clientIndex in (-1 until STREAM_FALLBACK_CLIENTS.size)) {
            format = null
            streamUrl = null
            streamExpiresInSeconds = null

            val client: YouTubeClient
            if (clientIndex == -1) {
                Log.d(TAG, "Trying client: ${MAIN_CLIENT.clientName}")
                client = MAIN_CLIENT
                streamPlayerResponse = mainPlayerResponse
            } else {
                Log.d(TAG, "Trying fallback client: ${STREAM_FALLBACK_CLIENTS[clientIndex].clientName}")
                client = STREAM_FALLBACK_CLIENTS[clientIndex]

                if (client.loginRequired && !isLoggedIn) {
                    continue
                }

                streamPlayerResponse =
                    YouTube.player(
                        client = client,
                        videoId = videoId,
                        playlistId = playlistId,
                        signatureTimestamp = signatureTimestamp,
                        poToken = webPlayerPot
                    ).getOrNull()
            }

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

                if (clientIndex == STREAM_FALLBACK_CLIENTS.size - 1) {
                    break
                }
                if (validateStatus(streamUrl)) {
                    Log.i(TAG, "[$videoId] [${client.clientName}] found working stream")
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

        Log.d(TAG, "[$videoId] stream url: $streamUrl")

        val audioConfig = mainPlayerResponse?.playerConfig?.audioConfig
            ?: streamPlayerResponse.playerConfig?.audioConfig
        val videoDetails = mainPlayerResponse?.videoDetails
            ?: streamPlayerResponse.videoDetails
        val playbackTracking = mainPlayerResponse?.playbackTracking
            ?: streamPlayerResponse.playbackTracking

        PlaybackData(
            audioConfig,
            videoDetails,
            playbackTracking,
            format,
            streamUrl,
            streamExpiresInSeconds,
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