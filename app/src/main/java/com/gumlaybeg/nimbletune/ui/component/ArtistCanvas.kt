package com.gumlaybeg.nimbletune.ui.component

import android.content.Context
import android.util.Base64
import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.gumlaybeg.nimbletune.constants.ArtistCanvasProviderOrderKey
import com.gumlaybeg.nimbletune.constants.EnableAppleMusicCanvasKey
import com.gumlaybeg.nimbletune.constants.EnableArtistCanvasKey
import com.gumlaybeg.nimbletune.constants.EnableAvidCanvasKey
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import com.gumlaybeg.nimbletune.utils.dataStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

interface ArtistCanvasProvider {
    val name: String
    suspend fun isEnabled(context: Context): Boolean
    suspend fun getCanvas(
        artistName: String,
        storefront: String = "us",
        preferSquare: Boolean = true,
    ): String?
}

object AvidCanvasProvider : ArtistCanvasProvider {
    override val name = "AvidCanvas"

    override suspend fun isEnabled(context: Context): Boolean =
        context.dataStore.data.first()[EnableAvidCanvasKey] ?: true

    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 5_000
                connectTimeoutMillis = 5_000
            }
            expectSuccess = false
        }
    }

    override suspend fun getCanvas(
        artistName: String,
        storefront: String,
        preferSquare: Boolean,
    ): String? {
        return try {
            val formattedName = artistName.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]"), "_")
                .trim('_')
            if (formattedName.isBlank()) return null

            val baseUrl = "https://raw.githubusercontent.com/cgens67/avidtune-canvas/main/canvas/$formattedName"

            val mp4Url = "$baseUrl.mp4"
            val mp4Response = client.head(mp4Url)
            if (mp4Response.status == HttpStatusCode.OK) return mp4Url

            val m3u8Url = "$baseUrl.m3u8"
            val m3u8Response = client.head(m3u8Url)
            if (m3u8Response.status == HttpStatusCode.OK) return m3u8Url

            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}

object AppleMusicCanvasProvider : ArtistCanvasProvider {
    override val name = "Apple Music"

    override suspend fun isEnabled(context: Context): Boolean =
        context.dataStore.data.first()[EnableAppleMusicCanvasKey] ?: true

    private const val APPLE_MUSIC_TOKEN =
        "eyJ0eXAiOiJKV1QiLCJhbGciOiJFUzI1NiIsImtpZCI6IldlYlBsYXlLaWQifQ" +
            ".eyJpc3MiOiJBTVBXZWJQbGF5IiwiaWF0IjoxNzgxMDMyODU1LCJleHAiOjE3ODQw" +
            "NTY4NTUsInJvb3RfaHR0cHNfb3JpZ2luIjpbImFwcGxlLmNvbSJdfQ" +
            ".fiMFcJWkfSlxKP9NVA0UW9CbItD1Rge0SISuepz203XcpU762OqdCpU9M-YkmtKkjRmaIWtjsfGgqZPrlMonpA"

    private const val AMP_BASE_URL = "https://amp-api.music.apple.com"

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(jsonParser)
            }
            install(HttpTimeout) {
                connectTimeoutMillis = 12_000
                requestTimeoutMillis = 20_000
                socketTimeoutMillis = 20_000
            }
            expectSuccess = false
        }
    }

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var tokenExpiryMs: Long = 0L

    private suspend fun getOrFetchToken(): String {
        val now = System.currentTimeMillis()
        cachedToken?.let { token ->
            if (now < tokenExpiryMs - 60_000L) return token
        }

        return try {
            val html = client.get("https://music.apple.com/us/browse") {
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            }.bodyAsText()

            val scriptRegex = Regex("""/assets/index(?:-legacy)?[~-][a-zA-Z0-9_-]+\.js""")
            val scripts = scriptRegex.findAll(html).map { it.value }.distinct().toList()

            var fetchedToken: String? = null
            for (scriptPath in scripts) {
                val scriptUrl = "https://music.apple.com$scriptPath"
                val scriptText = client.get(scriptUrl) {
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                }.bodyAsText()

                val tokenRegex = Regex("""ey[a-zA-Z0-9_-]+\.ey[a-zA-Z0-9_-]+\.[a-zA-Z0-9_-]+""")
                for (token in tokenRegex.findAll(scriptText).map { it.value }) {
                    try {
                        val body = token.split(".").getOrNull(1) ?: continue
                        val decodedBytes = Base64.decode(body, Base64.URL_SAFE)
                        val decoded = String(decodedBytes, Charsets.UTF_8)
                        if (decoded.contains("iss") && decoded.contains("exp")) {
                            val expIndex = decoded.indexOf("\"exp\":")
                            if (expIndex != -1) {
                                val expValStr = decoded.substring(expIndex + 6).takeWhile { it.isDigit() }
                                val expSeconds = expValStr.toLongOrNull() ?: 0L
                                if (expSeconds * 1000L > now) {
                                    fetchedToken = token
                                    tokenExpiryMs = expSeconds * 1000L
                                    break
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // ignore decoding issues
                    }
                }
                if (fetchedToken != null) break
            }

            if (fetchedToken != null) {
                cachedToken = fetchedToken
                fetchedToken
            } else {
                APPLE_MUSIC_TOKEN
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            APPLE_MUSIC_TOKEN
        }
    }

    override suspend fun getCanvas(
        artistName: String,
        storefront: String,
        preferSquare: Boolean,
    ): String? {
        if (artistName.isBlank()) return null
        return try {
            val token = getOrFetchToken()
            val normalizedStorefront = storefront.lowercase(Locale.ROOT).ifBlank { "us" }
            val searchUrl = "$AMP_BASE_URL/v1/catalog/$normalizedStorefront/search"
            val response = client.get(searchUrl) {
                header("Authorization", "Bearer $token")
                header("Origin", "https://music.apple.com")
                header("Referer", "https://music.apple.com/")
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                parameter("term", artistName)
                parameter("types", "artists")
                parameter("limit", "3")
            }
            if (response.status != HttpStatusCode.OK) return null

            val root = jsonParser.parseToJsonElement(response.bodyAsText()) as? JsonObject ?: return null
            val results = (root["results"] as? JsonObject)
                ?.get("artists")?.let { it as? JsonObject }
                ?.get("data")?.let { it as? JsonArray } ?: return null

            val scoredResults = results.mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val attributes = obj["attributes"] as? JsonObject ?: return@mapNotNull null
                val resultName = (attributes["name"] as? JsonPrimitive)?.contentOrNull ?: ""

                if (!resultName.contains(artistName, ignoreCase = true) &&
                    !artistName.contains(resultName, ignoreCase = true)
                ) return@mapNotNull null

                var score = 0
                if (resultName.equals(artistName, ignoreCase = true)) {
                    score += 10
                } else if (resultName.contains(artistName, ignoreCase = true) ||
                    artistName.contains(resultName, ignoreCase = true)
                ) {
                    score += 5
                }

                score to obj
            }.sortedByDescending { it.first }

            for ((score, obj) in scoredResults) {
                if (score < 4) continue
                val artistId = (obj["id"] as? JsonPrimitive)?.contentOrNull ?: continue
                val artistUrl = "$AMP_BASE_URL/v1/catalog/$normalizedStorefront/artists/$artistId"
                val artistRes = client.get(artistUrl) {
                    header("Authorization", "Bearer $token")
                    header("Origin", "https://music.apple.com")
                    header("Referer", "https://music.apple.com/")
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    parameter("extend", "editorialVideo,editorialArtwork")
                }
                if (artistRes.status == HttpStatusCode.OK) {
                    val artistRoot = jsonParser.parseToJsonElement(artistRes.bodyAsText()) as? JsonObject
                    val dataArray = artistRoot?.get("data") as? JsonArray
                    val firstData = dataArray?.firstOrNull() as? JsonObject
                    val attrs = firstData?.get("attributes") as? JsonObject

                    val ev = attrs?.get("editorialVideo") as? JsonObject
                    if (ev != null) {
                        val videoUrl = extractEditorialVideoUrl(ev, preferSquare)
                        if (!videoUrl.isNullOrBlank()) return videoUrl
                    }

                    val ea = attrs?.get("editorialArtwork") as? JsonObject
                    if (ea != null) {
                        val videoUrl = extractEditorialVideoUrl(ea, preferSquare)
                        if (!videoUrl.isNullOrBlank()) return videoUrl
                    }
                }
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DebugLogManager.logWarn("ArtistCanvas", "Apple Music lookup failed for '$artistName': ${e.message}")
            null
        }
    }

    private fun extractEditorialVideoUrl(
        editorialData: JsonObject,
        preferSquare: Boolean = true,
    ): String? {
        val preferredKeys = if (preferSquare) {
            listOf(
                "motionArtistSquare1x1",
                "motionDetailSquare",
                "motionSquareVideo1x1",
                "motionTallVideo3x4",
                "motionDetailTall",
                "motionArtistWide16x9",
                "motionArtistFullscreen16x9",
                "motionDetailRaw",
            )
        } else {
            listOf(
                "motionArtistFullscreen16x9",
                "motionArtistWide16x9",
                "motionDetailRaw",
                "motionArtistSquare1x1",
                "motionDetailSquare",
                "motionSquareVideo1x1",
                "motionTallVideo3x4",
                "motionDetailTall",
            )
        }

        for (key in preferredKeys) {
            val element = editorialData[key] as? JsonObject
            val videoUrl = (element?.get("video") as? JsonPrimitive)?.contentOrNull
            if (!videoUrl.isNullOrBlank()) return videoUrl
        }

        for ((key, value) in editorialData) {
            val matchesPreferredAspect = if (preferSquare) {
                key.contains("square", ignoreCase = true) || key.contains("1x1", ignoreCase = true)
            } else {
                key.contains("16x9", ignoreCase = true) ||
                    key.contains("wide", ignoreCase = true) ||
                    key.contains("fullscreen", ignoreCase = true)
            }
            if (matchesPreferredAspect) {
                val element = value as? JsonObject
                val videoUrl = (element?.get("video") as? JsonPrimitive)?.contentOrNull
                if (!videoUrl.isNullOrBlank()) return videoUrl
            }
        }

        for ((_, value) in editorialData) {
            val element = value as? JsonObject
            val videoUrl = (element?.get("video") as? JsonPrimitive)?.contentOrNull
            if (!videoUrl.isNullOrBlank()) return videoUrl
        }
        return null
    }
}

object ArtistCanvasHelper {
    private val allProviders = listOf(AvidCanvasProvider, AppleMusicCanvasProvider)
    private val cache = ConcurrentHashMap<String, String>()

    fun clearCache() {
        cache.clear()
    }

    suspend fun getArtistCanvas(
        context: Context,
        artistName: String,
        storefront: String = "us",
        preferSquare: Boolean = true,
    ): String? {
        if (artistName.isBlank()) return null
        val prefs = context.dataStore.data.first()
        if (prefs[EnableArtistCanvasKey] == false) return null

        val normalizedStorefront = storefront.lowercase(Locale.ROOT).ifBlank { "us" }
        val cacheKey = "$normalizedStorefront|$preferSquare|$artistName"
        cache[cacheKey]?.let { return it }

        val orderStr = prefs[ArtistCanvasProviderOrderKey]
        val ordered = if (orderStr.isNullOrBlank()) {
            allProviders
        } else {
            val orderNames = orderStr.split(",").map { it.trim() }
            val orderedList = orderNames.mapNotNull { name -> allProviders.find { it.name == name } }
            val missing = allProviders.filter { it !in orderedList }
            orderedList + missing
        }

        for (provider in ordered) {
            if (provider.isEnabled(context)) {
                val canvasUrl = provider.getCanvas(artistName, normalizedStorefront, preferSquare)
                if (!canvasUrl.isNullOrBlank()) {
                    cache[cacheKey] = canvasUrl
                    return canvasUrl
                }
            }
        }

        return null
    }
}

@Composable
fun ArtistCanvasBackdrop(
    artistName: String,
    enabled: Boolean,
    preferSquare: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    if (!enabled || artistName.isBlank()) return
    val context = LocalContext.current
    val storefront = remember {
        Locale.getDefault().country.lowercase(Locale.ROOT).takeIf { it.length == 2 } ?: "us"
    }
    var videoUrl by remember(artistName, storefront, preferSquare) { mutableStateOf<String?>(null) }

    LaunchedEffect(artistName, storefront, preferSquare, enabled) {
        if (!enabled || artistName.isBlank()) {
            videoUrl = null
            return@LaunchedEffect
        }
        videoUrl = withContext(Dispatchers.IO) {
            ArtistCanvasHelper.getArtistCanvas(
                context = context,
                artistName = artistName,
                storefront = storefront,
                preferSquare = preferSquare,
            )
        }
    }

    val resolvedUrl = videoUrl ?: return
    ArtistVideo(
        videoUrl = resolvedUrl,
        modifier = modifier,
        onClick = onClick,
    )
}

@OptIn(UnstableApi::class)
@Composable
fun ArtistVideo(
    videoUrl: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val context = LocalContext.current
    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    var videoAspect by remember(videoUrl) { mutableFloatStateOf(0f) }

    val httpFactory = remember {
        DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(12_000)
    }
    val mediaSourceFactory = remember(context, httpFactory) {
        DefaultMediaSourceFactory(
            DefaultDataSource.Factory(context, httpFactory)
        )
    }
    val trackSelector = remember(context) {
        DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setPreferredVideoMimeTypes(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_H265)
                .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(true)
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(false)
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
        }
    }

    val exoPlayer = remember(context, mediaSourceFactory, trackSelector) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    false,
                )
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
            }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> exoPlayer.playWhenReady = true
                Lifecycle.Event.ON_STOP -> exoPlayer.playWhenReady = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                val vs = exoPlayer.videoSize
                val w = vs.width * vs.pixelWidthHeightRatio
                if (w > 0f && vs.height > 0) {
                    videoAspect = w / vs.height
                }
                isVideoReady = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val width = videoSize.width * videoSize.pixelWidthHeightRatio
                if (width > 0f && videoSize.height > 0) {
                    videoAspect = width / videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                DebugLogManager.logWarn(
                    "ArtistCanvas",
                    "Failed playing canvas ($videoUrl): ${error.errorCodeName}"
                )
                isVideoReady = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(videoUrl) {
        try {
            val normalized = videoUrl.trim()
            val mimeType = when {
                normalized.lowercase(Locale.ROOT).contains("m3u8") -> MimeTypes.APPLICATION_M3U8
                normalized.lowercase(Locale.ROOT).contains("mp4") -> MimeTypes.VIDEO_MP4
                else -> MimeTypes.APPLICATION_M3U8
            }

            val mediaItem = MediaItem.Builder()
                .setUri(normalized)
                .setMimeType(mimeType)
                .build()

            exoPlayer.stop()
            isVideoReady = false
            videoAspect = 0f
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DebugLogManager.logWarn("ArtistCanvas", "Error preparing canvas: ${e.message}")
        }
    }

    val showVideo = isVideoReady && videoAspect > 0f
    val effectiveAspect = if (videoAspect > 0f) videoAspect else 1f
    val videoAlpha by animateFloatAsState(
        targetValue = if (showVideo) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "artistVideoAlpha",
    )

    Box(
        modifier = modifier
            .clipToBounds()
            .then(
                if (showVideo) Modifier.background(Color.Black.copy(alpha = 0.2f))
                else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { viewContext ->
                TextureView(viewContext).apply {
                    layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    isOpaque = false
                    alpha = 0f
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { textureView ->
                textureView.alpha = videoAlpha
            },
            onRelease = { textureView ->
                exoPlayer.clearVideoTextureView(textureView)
            },
            modifier = Modifier.layout { measurable, constraints ->
                val width = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else if (constraints.hasBoundedHeight) {
                    (constraints.maxHeight * effectiveAspect).roundToInt()
                } else {
                    1
                }
                val height = if (constraints.hasBoundedHeight) {
                    constraints.maxHeight
                } else {
                    (width / effectiveAspect).roundToInt()
                }
                val boundsAspect = width.toFloat() / height.coerceAtLeast(1)
                val (w, h) = if (boundsAspect > effectiveAspect) {
                    width to (width / effectiveAspect).roundToInt()
                } else {
                    (height * effectiveAspect).roundToInt() to height
                }
                val placeable = measurable.measure(
                    Constraints.fixed(w.coerceAtLeast(1), h.coerceAtLeast(1))
                )
                layout(width.coerceAtLeast(1), height.coerceAtLeast(1)) {
                    placeable.place((width - w) / 2, (height - h) / 2)
                }
            },
        )
    }
}
