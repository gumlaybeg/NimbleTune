package com.gumlaybeg.nimbletune.ui.component

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.annotation.OptIn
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.cache.HttpCache
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class MotionArtwork(
    val staticUrl: String? = null,
    val animated: String? = null,
    val animatedTall: String? = null,
    val animatedRaw: String? = null,
)

private fun normalizeForComparison(value: String): String =
    value.lowercase(Locale.ROOT)
        .replace(
            Regex(
                """\([^)]*(deluxe|remaster|edition|expanded|bonus|version|explicit|clean|single|ep|mono|stereo)[^)]*\)|\[[^\]]*(deluxe|remaster|edition|expanded|bonus|version|explicit|clean|single|ep|mono|stereo)[^\]]*\]""",
            ),
            "",
        )
        .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
        .trim()

/**
 * Resolves Apple Music editorial motion artwork (.m3u8 HLS streams) via Apple Music's
 * public AMP web player API, following Vivi Music's working implementation.
 */
object AppleMusicAnimatedArtworkResolver {
    private const val AMP_API_BASE = "https://amp-api.music.apple.com"
    private const val MUSIC_WEB_BASE = "https://music.apple.com"
    private const val ORIGIN = "https://music.apple.com"
    private const val REFERER = "https://music.apple.com/"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private const val FALLBACK_JWT =
        "eyJ0eXAiOiJKV1QiLCJhbGciOiJFUzI1NiIsImtpZCI6IldlYlBsYXlLaWQifQ." +
            "eyJpc3MiOiJBTVBXZWJQbGF5IiwiaWF0IjoxNzgxMDMyODU1LCJleHAiOjE3ODQwNTY4NTUsInJvb3RfaHR0cHNfb3JpZ2luIjpbImFwcGxlLmNvbSJdfQ." +
            "fiMFcJWkfSlxKP9NVA0UW9CbItD1Rge0SISuepz203XcpU762OqdCpU9M-YkmtKkjRmaIWtjsfGgqZPrlMonpA"

    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L // 24 hours
    private const val MAX_CACHE_ENTRIES = 160

    private val blacklistKeywords = listOf(
        "essentials",
        "set list",
        "setlist",
        "playlist",
        "dj mix",
        "next up",
        "deep cuts",
        "inspired",
        "influences",
        "pure ",
        "best of",
    )

    private val jsAssetRegex = Regex("""/assets/index(?:-legacy)?[~-][a-zA-Z0-9_-]+\.js""")
    private val jwtRegex = Regex("""eyJhbGciOiJFUzI1NiIsInR5cCI6IkpXVCIsImtpZCI6IldlYlBsYXlLaWQifQ\.[a-zA-Z0-9_-]+\.[a-zA-Z0-9_-]+""")
    private val jwtAltRegex = Regex("""eyJ0eXAiOiJKV1QiLCJhbGciOiJFUzI1NiIsImtpZCI6IldlYlBsYXlLaWQifQ\.[a-zA-Z0-9_-]+\.[a-zA-Z0-9_-]+""")

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient by lazy {
        HttpClient(OkHttp) {
            expectSuccess = false
            install(HttpCache)
            install(ContentEncoding) {
                gzip()
                deflate()
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 12_000L
                connectTimeoutMillis = 8_000L
                socketTimeoutMillis = 12_000L
            }
            install(ContentNegotiation) {
                json(jsonParser, contentType = ContentType.Application.Json)
                json(jsonParser, contentType = ContentType("text", "javascript"))
            }
        }
    }

    private data class CacheEntry(
        val artwork: MotionArtwork?,
        val timestampMs: Long,
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val tokenMutex = Mutex()

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var tokenExpiresAtMs: Long = 0L

    private fun currentStorefront(): String {
        val country = Locale.getDefault().country.lowercase(Locale.ROOT)
        return if (country.length == 2 && country.all { it in 'a'..'z' }) country else "us"
    }

    private fun parseJwtExpiryMs(jwt: String): Long {
        return runCatching {
            val parts = jwt.split('.')
            if (parts.size < 2) return@runCatching 0L
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payload = jsonParser.parseToJsonElement(String(payloadBytes, Charsets.UTF_8)).jsonObject
            val expSec = payload["exp"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: return@runCatching 0L
            expSec * 1000L
        }.getOrDefault(0L)
    }

    private suspend fun getDeveloperToken(forceRefresh: Boolean = false): String = tokenMutex.withLock {
        val now = System.currentTimeMillis()
        val existing = cachedToken
        if (!forceRefresh && existing != null && (tokenExpiresAtMs == 0L || now < tokenExpiresAtMs - 60_000L)) {
            return existing
        }

        val fetched = runCatching {
            val browseHtml = httpClient.get("$MUSIC_WEB_BASE/us/browse") {
                header("User-Agent", USER_AGENT)
                header("Accept-Language", "en-US,en;q=0.9")
            }.body<String>()

            val scriptPaths = jsAssetRegex.findAll(browseHtml)
                .map { it.value }
                .distinct()
                .take(4)
                .toList()

            for (path in scriptPaths) {
                val jsBody = runCatching {
                    httpClient.get("$MUSIC_WEB_BASE$path") {
                        header("User-Agent", USER_AGENT)
                    }.body<String>()
                }.getOrNull() ?: continue

                val token = jwtRegex.find(jsBody)?.value ?: jwtAltRegex.find(jsBody)?.value
                if (!token.isNullOrBlank()) {
                    val exp = parseJwtExpiryMs(token)
                    if (exp == 0L || exp > now + 60_000L) {
                        return@runCatching token
                    }
                }
            }
            null
        }.getOrNull()

        val resolved = fetched ?: FALLBACK_JWT
        cachedToken = resolved
        tokenExpiresAtMs = parseJwtExpiryMs(resolved).let { if (it > now) it else now + TimeUnit.HOURS.toMillis(6) }
        resolved
    }

    suspend fun resolveMotionArtwork(albumTitle: String, artistName: String?): MotionArtwork? {
        val cleanTitle = albumTitle.trim()
        if (cleanTitle.isEmpty()) return null
        val cleanArtist = artistName?.trim().orEmpty()
        val storefront = currentStorefront()
        val cacheKey = "${storefront}|${normalizeForComparison(cleanTitle)}|${normalizeForComparison(cleanArtist)}"

        val now = System.currentTimeMillis()
        cache[cacheKey]?.let { entry ->
            if (now - entry.timestampMs < CACHE_TTL_MS) {
                return entry.artwork
            }
        }

        val resolved = withContext(Dispatchers.IO) {
            try {
                fetchMotionArtwork(cleanTitle, cleanArtist, storefront)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                null
            }
        }

        if (cache.size >= MAX_CACHE_ENTRIES) {
            val oldestKey = cache.entries.minByOrNull { it.value.timestampMs }?.key
            if (oldestKey != null) cache.remove(oldestKey)
        }
        cache[cacheKey] = CacheEntry(resolved, System.currentTimeMillis())
        return resolved
    }

    suspend fun resolveMp4Url(albumTitle: String, artistName: String?): String? {
        val motion = resolveMotionArtwork(albumTitle, artistName) ?: return null
        return motion.animatedTall ?: motion.animated ?: motion.animatedRaw
    }

    /**
     * Parses an HLS master playlist (.m3u8) and selects the highest-resolution variant,
     * preferring streams at least 1080p so animated album covers never stay on low-res ABR tiers.
     */
    suspend fun selectHighestResHlsVariant(masterUrl: String): String = withContext(Dispatchers.IO) {
        if (!masterUrl.contains(".m3u8", ignoreCase = true)) return@withContext masterUrl
        runCatching {
            val playlistText = httpClient.get(masterUrl) {
                header("Origin", ORIGIN)
                header("Referer", REFERER)
                header("User-Agent", USER_AGENT)
            }.body<String>()

            if (!playlistText.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
                return@runCatching masterUrl
            }

            data class HlsVariant(val url: String, val width: Int, val height: Int, val bandwidth: Long)
            val resRegex = Regex("""RESOLUTION=(\d+)x(\d+)""", RegexOption.IGNORE_CASE)
            val bwRegex = Regex("""AVERAGE-BANDWIDTH=(\d+)|BANDWIDTH=(\d+)""", RegexOption.IGNORE_CASE)
            val lines = playlistText.lineSequence().map { it.trim() }.toList()
            val variants = mutableListOf<HlsVariant>()
            val baseUri = URI(masterUrl)

            var i = 0
            while (i < lines.size) {
                val line = lines[i]
                if (line.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) {
                    val resMatch = resRegex.find(line)
                    val w = resMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    val h = resMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
                    val bwMatch = bwRegex.find(line)
                    val bw = bwMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
                        ?: bwMatch?.groupValues?.getOrNull(2)?.toLongOrNull()
                        ?: 0L
                    var j = i + 1
                    while (j < lines.size && (lines[j].isEmpty() || lines[j].startsWith("#"))) {
                        j++
                    }
                    if (j < lines.size) {
                        val resolvedUrl = runCatching { baseUri.resolve(lines[j]).toString() }.getOrDefault(lines[j])
                        variants += HlsVariant(resolvedUrl, w, h, bw)
                    }
                    i = j
                }
                i++
            }

            if (variants.isEmpty()) return@runCatching masterUrl

            val fullHdOrAbove = variants.filter { maxOf(it.width, it.height) >= 1080 }
            val chosen = (if (fullHdOrAbove.isNotEmpty()) fullHdOrAbove else variants)
                .maxWithOrNull(compareBy<HlsVariant> { it.width.toLong() * it.height.toLong() }.thenBy { it.bandwidth })
            chosen?.url ?: masterUrl
        }.getOrDefault(masterUrl)
    }

    private suspend fun fetchMotionArtwork(
        albumTitle: String,
        artistName: String,
        storefront: String,
    ): MotionArtwork? {
        val term = if (artistName.isNotEmpty()) "$albumTitle $artistName" else albumTitle
        val storefronts = if (storefront == "us") listOf("us") else listOf(storefront, "us")

        for (sf in storefronts) {
            val searchObj = ampGetJson(
                url = "$AMP_API_BASE/v1/catalog/$sf/search",
                params = mapOf(
                    "term" to term,
                    "types" to "albums",
                    "limit" to "10",
                ),
            ) ?: continue

            val albums = searchObj["results"]
                ?.jsonObject
                ?.get("albums")
                ?.jsonObject
                ?.get("data")
                ?.jsonArray
                ?: continue

            val bestAlbumId = pickBestAlbumId(albums, albumTitle, artistName) ?: continue

            val albumDetail = ampGetJson(
                url = "$AMP_API_BASE/v1/catalog/$sf/albums/$bestAlbumId",
                params = mapOf(
                    "extend" to "editorialVideo",
                    "include" to "tracks",
                ),
            ) ?: continue

            val dataObj = albumDetail["data"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?: continue

            val motion = extractMotionArtwork(dataObj)
            if (motion?.animatedTall != null || motion?.animated != null || motion?.animatedRaw != null) {
                return motion
            }
        }
        return null
    }

    private suspend fun ampGetJson(url: String, params: Map<String, String>): JsonObject? {
        var token = getDeveloperToken(forceRefresh = false)
        repeat(2) { attempt ->
            val response = try {
                httpClient.get(url) {
                    header("Authorization", "Bearer $token")
                    header("Origin", ORIGIN)
                    header("Referer", REFERER)
                    header("User-Agent", USER_AGENT)
                    header("Accept-Language", "en-US,en;q=0.9")
                    params.forEach { (k, v) -> parameter(k, v) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                return null
            }

            if (response.status == HttpStatusCode.Unauthorized && attempt == 0) {
                token = getDeveloperToken(forceRefresh = true)
                return@repeat
            }
            if (response.status != HttpStatusCode.OK) return null
            return runCatching {
                val bodyText = response.body<String>()
                jsonParser.parseToJsonElement(bodyText).jsonObject
            }.getOrNull()
        }
        return null
    }

    private fun pickBestAlbumId(
        albums: JsonArray,
        targetTitle: String,
        targetArtist: String,
    ): String? {
        val normTargetTitle = normalizeForComparison(targetTitle)
        val targetArtists = splitArtists(targetArtist)
        val targetTokens = normTargetTitle.split(' ').filter { it.isNotBlank() }.toSet()

        var bestId: String? = null
        var bestScore = Int.MIN_VALUE

        for (elem in albums) {
            val obj = elem as? JsonObject ?: continue
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: continue
            val attrs = obj["attributes"]?.jsonObject ?: continue
            val rawName = attrs["name"]?.jsonPrimitive?.contentOrNull ?: continue
            val rawArtist = attrs["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty()

            val lowerName = rawName.lowercase(Locale.ROOT)
            if (blacklistKeywords.any { lowerName.contains(it) }) continue

            val normName = normalizeForComparison(rawName)
            val candidateArtists = splitArtists(rawArtist)

            var score = 0
            if (normName == normTargetTitle) {
                score += 120
            } else if (normName.contains(normTargetTitle) || normTargetTitle.contains(normName)) {
                score += 75
            } else {
                val candTokens = normName.split(' ').filter { it.isNotBlank() }.toSet()
                val overlap = targetTokens.intersect(candTokens).size
                if (overlap == 0) continue
                score += overlap * 18
            }

            if (targetArtists.isNotEmpty()) {
                val exactArtist = targetArtists.any { ta -> candidateArtists.any { ca -> ca == ta } }
                val partialArtist = targetArtists.any { ta -> candidateArtists.any { ca -> ca.contains(ta) || ta.contains(ca) } }
                val rawArtistNorm = normalizeForComparison(rawArtist)
                val fullContains = targetArtists.any { ta -> rawArtistNorm.contains(ta) }
                when {
                    exactArtist -> score += 90
                    partialArtist || fullContains -> score += 50
                    else -> score -= 80
                }
            }

            val isSingle = attrs["isSingle"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() == true
            if (isSingle && !normTargetTitle.contains("single")) {
                score -= 10
            }

            if (score > bestScore) {
                bestScore = score
                bestId = id
            }
        }

        return if (bestScore >= 40) bestId else null
    }

    private fun splitArtists(raw: String): List<String> =
        raw.split(Regex("""\s*(?:,|&|/|;|\bfeat\.?\b|\bft\.?\b|\band\b|\bx\b)\s*""", RegexOption.IGNORE_CASE))
            .map { normalizeForComparison(it) }
            .filter { it.isNotBlank() }

    private fun extractMotionArtwork(albumObj: JsonObject): MotionArtwork? {
        val attrs = albumObj["attributes"]?.jsonObject ?: return null
        val editorialVideo = attrs["editorialVideo"]?.jsonObject

        val motionSquare = editorialVideo?.get("motionDetailSquare")?.jsonObject
        val motionTall = editorialVideo?.get("motionDetailTall")?.jsonObject
        val motionRaw = editorialVideo?.get("motionDetailRaw")?.jsonObject
        val motionStatic = editorialVideo?.get("motionDetailStatic")?.jsonObject

        val animatedSquareUrl = motionSquare?.get("video")?.jsonPrimitive?.contentOrNull
        val animatedTallUrl = motionTall?.get("video")?.jsonPrimitive?.contentOrNull
        val animatedRawUrl = motionRaw?.get("video")?.jsonPrimitive?.contentOrNull
        val staticUrl = motionStatic?.get("previewFrame")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: motionTall?.get("previewFrame")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: motionSquare?.get("previewFrame")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull

        if (animatedSquareUrl == null && animatedTallUrl == null && animatedRawUrl == null && staticUrl == null) {
            return null
        }

        return MotionArtwork(
            staticUrl = staticUrl,
            animated = animatedSquareUrl,
            animatedTall = animatedTallUrl,
            animatedRaw = animatedRawUrl,
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun AnimatedAlbumArtwork(
    albumTitle: String,
    artistName: String?,
    enabled: Boolean,
    isVisible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (!enabled || albumTitle.isBlank()) return

    var candidateUrls by remember(albumTitle, artistName) { mutableStateOf<List<String>>(emptyList()) }
    var candidateIndex by remember(albumTitle, artistName) { mutableIntStateOf(0) }

    LaunchedEffect(albumTitle, artistName, enabled) {
        val motion = AppleMusicAnimatedArtworkResolver.resolveMotionArtwork(albumTitle, artistName)
        candidateUrls = listOfNotNull(
            motion?.animatedTall,
            motion?.animated,
            motion?.animatedRaw,
        ).distinct()
        candidateIndex = 0
    }

    val url = candidateUrls.getOrNull(candidateIndex) ?: return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasRenderedFirstFrame by remember(url) { mutableStateOf(false) }
    var videoWidth by remember(url) { mutableIntStateOf(0) }
    var videoHeight by remember(url) { mutableIntStateOf(0) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    val exoPlayer = remember(url) {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
            )
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(
                mapOf(
                    "Origin" to "https://music.apple.com",
                    "Referer" to "https://music.apple.com/",
                ),
            )

        // Keep the master HLS playlist so ExoPlayer skips unsupported HDR/Dolby Vision codecs
        // while selecting the highest decodable H.264/HEVC bitrate (1080p+ when available).
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setPreferredVideoMimeTypes("video/avc", "video/hevc")
                .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(true)
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(false)
                .build()
        }

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
            .apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ALL
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                if (url.contains(".m3u8", ignoreCase = true)) {
                    val hlsSource = HlsMediaSource.Factory(httpDataSourceFactory)
                        .setAllowChunklessPreparation(true)
                        .createMediaSource(MediaItem.fromUri(url))
                    setMediaSource(hlsSource)
                } else {
                    setMediaItem(MediaItem.fromUri(url))
                }
                prepare()
                playWhenReady = isVisible && isLifecycleResumed
            }
    }

    LaunchedEffect(exoPlayer, isVisible, isLifecycleResumed) {
        exoPlayer.playWhenReady = isVisible && isLifecycleResumed
    }

    val videoAlpha by animateFloatAsState(
        targetValue = if (hasRenderedFirstFrame) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "animatedAlbumArtworkAlpha",
    )

    DisposableEffect(exoPlayer, url) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onPlayerError(error: PlaybackException) {
                DebugLogManager.logWarn(
                    "MotionArtwork",
                    "Failed playing animated cover [$albumTitle] (${error.errorCodeName}): ${error.cause?.message ?: error.message}",
                )
                if (candidateIndex + 1 < candidateUrls.size) {
                    candidateIndex += 1
                }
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

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE -> isLifecycleResumed = false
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
                clipToOutline = true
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
        modifier = modifier
            .clipToBounds()
            .graphicsLayer { alpha = videoAlpha },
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
