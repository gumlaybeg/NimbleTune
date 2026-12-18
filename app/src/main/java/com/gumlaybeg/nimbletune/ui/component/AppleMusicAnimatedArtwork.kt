package com.gumlaybeg.nimbletune.ui.component

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Collections
import java.util.concurrent.TimeUnit

object AppleMusicAnimatedArtworkResolver {
    private const val USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.6 Safari/605.1.15"

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Caches resolved MP4 URL (or empty string as a negative cache marker)
    private val cache: MutableMap<String, String> = Collections.synchronizedMap(
        object : LinkedHashMap<String, String>(96, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 96
        }
    )

    private val directMp4Regex = Regex(
        """https://mvod\.itunes\.apple\.com/[^"'\\\s<>]+?\.mp4""",
        RegexOption.IGNORE_CASE,
    )

    suspend fun resolveMp4Url(albumTitle: String, artistName: String?): String? {
        val cleanTitle = albumTitle.trim()
        if (cleanTitle.isEmpty()) return null
        val cleanArtist = artistName?.trim().orEmpty()
        val cacheKey = "${cleanTitle.lowercase()}|${cleanArtist.lowercase()}"

        cache[cacheKey]?.let { cached ->
            return cached.ifEmpty { null }
        }

        val resolved = withContext(Dispatchers.IO) {
            runCatching {
                val query = buildString {
                    append(cleanTitle)
                    if (cleanArtist.isNotEmpty()) {
                        append(' ')
                        append(cleanArtist)
                    }
                }
                val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
                val searchUrl = "https://itunes.apple.com/search?term=$encoded&entity=album&limit=5"

                val searchJson = executeGet(searchUrl) ?: return@runCatching null
                val results = JSONObject(searchJson).optJSONArray("results") ?: return@runCatching null

                val targetTitleNorm = normalize(cleanTitle)
                val targetArtistNorm = normalize(cleanArtist)
                var bestCollectionUrl: String? = null

                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val collUrl = obj.optString("collectionViewUrl").takeIf { it.startsWith("https://music.apple.com") }
                        ?: continue
                    val collNameNorm = normalize(obj.optString("collectionName"))
                    val artNameNorm = normalize(obj.optString("artistName"))

                    val titleMatches = collNameNorm == targetTitleNorm ||
                        collNameNorm.contains(targetTitleNorm) ||
                        targetTitleNorm.contains(collNameNorm)
                    val artistMatches = targetArtistNorm.isEmpty() ||
                        artNameNorm == targetArtistNorm ||
                        artNameNorm.contains(targetArtistNorm) ||
                        targetArtistNorm.contains(artNameNorm)

                    if (titleMatches && artistMatches) {
                        bestCollectionUrl = collUrl
                        break
                    }
                }

                val pageUrl = bestCollectionUrl ?: return@runCatching null
                val html = executeGet(pageUrl) ?: return@runCatching null

                val candidates = directMp4Regex.findAll(html)
                    .map { it.value }
                    .distinct()
                    .toList()

                if (candidates.isEmpty()) return@runCatching null

                // Prefer 1080x1080 square or high-res sdr motion artwork when multiple renditions exist
                candidates.firstOrNull { it.contains("1080x1080", ignoreCase = true) }
                    ?: candidates.firstOrNull { it.contains("sdr", ignoreCase = true) }
                    ?: candidates.first()
            }.getOrNull()
        }

        cache[cacheKey] = resolved.orEmpty()
        return resolved
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string()
        }
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace(Regex("""\([^)]*deluxe[^)]*\)|\([^)]*remaster[^)]*\)|\([^)]*edition[^)]*\)|\([^)]*expanded[^)]*\)"""), "")
            .replace(Regex("""[^a-z0-9]+"""), " ")
            .trim()
}

@Composable
fun AnimatedAlbumArtwork(
    albumTitle: String,
    artistName: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled || albumTitle.isBlank()) return

    var mp4Url by remember(albumTitle, artistName) { mutableStateOf<String?>(null) }
    LaunchedEffect(albumTitle, artistName, enabled) {
        mp4Url = AppleMusicAnimatedArtworkResolver.resolveMp4Url(albumTitle, artistName)
    }

    val url = mp4Url ?: return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasRenderedFirstFrame by remember(url) { mutableStateOf(false) }
    var videoWidth by remember(url) { mutableIntStateOf(0) }
    var videoHeight by remember(url) { mutableIntStateOf(0) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val exoPlayer = remember(url) {
        ExoPlayer.Builder(context)
            .build()
            .apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ALL
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                playWhenReady = true
            }
    }

    val videoAlpha by animateFloatAsState(
        targetValue = if (hasRenderedFirstFrame) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "animatedAlbumArtworkAlpha",
    )

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                    textureViewRef?.let { tv ->
                        applyCenterCropTransform(tv, videoSize.width, videoSize.height)
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.clearVideoSurface()
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> exoPlayer.playWhenReady = true
                Lifecycle.Event.ON_PAUSE -> exoPlayer.playWhenReady = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                textureViewRef = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var boundSurface: Surface? = null

                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        boundSurface?.release()
                        val s = Surface(surface)
                        boundSurface = s
                        exoPlayer.setVideoSurface(s)
                        if (videoWidth > 0 && videoHeight > 0) {
                            applyCenterCropTransform(this@apply, videoWidth, videoHeight)
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        if (videoWidth > 0 && videoHeight > 0) {
                            applyCenterCropTransform(this@apply, videoWidth, videoHeight)
                        }
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        exoPlayer.clearVideoSurface()
                        boundSurface?.release()
                        boundSurface = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        update = { tv ->
            textureViewRef = tv
            if (videoWidth > 0 && videoHeight > 0) {
                applyCenterCropTransform(tv, videoWidth, videoHeight)
            }
        },
        modifier = modifier.graphicsLayer { alpha = videoAlpha },
    )
}

private fun applyCenterCropTransform(view: TextureView, videoWidth: Int, videoHeight: Int) {
    val viewWidth = view.width.toFloat()
    val viewHeight = view.height.toFloat()
    if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
    val viewAspect = viewWidth / viewHeight

    val scaleX: Float
    val scaleY: Float
    if (videoAspect > viewAspect) {
        scaleX = videoAspect / viewAspect
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewAspect / videoAspect
    }

    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewWidth * 0.5f, viewHeight * 0.5f)
    view.setTransform(matrix)
}
