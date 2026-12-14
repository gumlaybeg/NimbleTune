@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)

package com.gumlaybeg.nimbletune.ui.player

import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.os.PowerManager
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.gumlaybeg.nimbletune.ui.component.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_BUFFERING
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_READY
import androidx.media3.common.VideoSize
import androidx.navigation.NavController
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.DarkModeKey
import com.gumlaybeg.nimbletune.constants.PlayerBackgroundStyleKey
import com.gumlaybeg.nimbletune.constants.StudioPlayerDesignKey
import com.gumlaybeg.nimbletune.constants.ThumbnailCornerRadius
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.extensions.toggleRepeatMode
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.isShuffleEnabled
import com.gumlaybeg.nimbletune.ui.component.AsyncImageLocal
import com.gumlaybeg.nimbletune.ui.component.BottomSheet
import com.gumlaybeg.nimbletune.ui.component.BottomSheetState
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.Lyrics
import com.gumlaybeg.nimbletune.ui.component.PlayerSliderTrack
import com.gumlaybeg.nimbletune.ui.component.glassLiftSquash
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.menu.LyricsMenu
import com.gumlaybeg.nimbletune.ui.menu.PlayerMenu
import com.gumlaybeg.nimbletune.ui.screens.settings.DarkMode
import com.gumlaybeg.nimbletune.ui.screens.settings.PlayerBackgroundStyle
import com.gumlaybeg.nimbletune.ui.theme.extractGradientColors
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

enum class PlayerInternalState { COVER, LYRICS, QUEUE }
enum class SliderStyle { EXPANDING, DEFAULT, SLIM }
enum class CoverResolution(val size: Int) { RES_500(500), RES_800(800), RES_1080(1080) }

private fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

fun Modifier.customSoftShadow(
    elevation: Dp,
    cornerRadius: Dp = 12.dp,
    enabled: Boolean = true
): Modifier = if (enabled && elevation > 0.dp) {
    this.shadow(
        elevation = elevation,
        shape = RoundedCornerShape(cornerRadius),
        clip = false,
        ambientColor = Color.Black.copy(alpha = 0.25f),
        spotColor = Color.Black.copy(alpha = 0.35f)
    )
} else this

fun Modifier.SwipeGesture(
    enabled: Boolean = true,
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {}
): Modifier = if (!enabled) this else this.pointerInput(Unit) {
    var totalDrag = 0f
    detectHorizontalDragGestures(
        onDragStart = { totalDrag = 0f },
        onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
        onDragEnd = {
            if (totalDrag > 80f) onSwipeRight()
            else if (totalDrag < -80f) onSwipeLeft()
        },
        onDragCancel = { totalDrag = 0f }
    )
}

object PlayerSliderColors {
    @Composable
    fun getSliderColors(
        activeColor: Color,
        playerBackground: PlayerBackgroundStyle,
        useDarkTheme: Boolean
    ): SliderColors = SliderDefaults.colors(
        activeTrackColor = activeColor,
        inactiveTrackColor = activeColor.copy(alpha = 0.25f),
        thumbColor = activeColor
    )
}

@Composable
fun LiveMeshBackground(
    colors: List<Color>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColors = if (colors.size >= 2) colors else listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
    val infiniteTransition = rememberInfiniteTransition(label = "LiveMeshTransition")

    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying) 18000 else 32000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meshProgress"
    )

    fun colorAt(index: Int): Color {
        val count = activeColors.size
        val idx = (index.toFloat() + progress * count) % count
        val a = idx.toInt()
        val b = (a + 1) % count
        return lerp(activeColors[a], activeColors[b], idx - a)
    }

    fun osc(min: Float, max: Float, phase: Float, speed: Float = 1f): Float {
        val v = sin(2f * PI.toFloat() * (progress * speed + phase))
        return min + (max - min) * ((v + 1f) * 0.5f)
    }

    val c1 = colorAt(0)
    val c2 = colorAt(1)
    val c3 = colorAt(2 % activeColors.size)
    val c4 = colorAt(3 % activeColors.size)

    val o1x = osc(0.05f, 0.95f, 0.00f, 1.0f)
    val o1y = osc(0.05f, 0.55f, 0.12f, 1.0f)
    val r1 = osc(0.7f, 1.4f, 0.15f, 1.0f)

    val o2x = osc(0.95f, 0.10f, 0.25f, 0.8f)
    val o2y = osc(0.40f, 0.95f, 0.30f, 0.8f)
    val r2 = osc(0.6f, 1.3f, 0.22f, 1.0f)

    val o3x = osc(0.15f, 0.85f, 0.45f, 1.2f)
    val o3y = osc(0.75f, 0.25f, 0.50f, 1.2f)
    val r3 = osc(0.65f, 1.35f, 0.40f, 1.0f)

    val o4x = osc(0.35f, 0.65f, 0.65f, 0.9f)
    val o4y = osc(0.10f, 0.90f, 0.70f, 0.9f)
    val r4 = osc(0.8f, 1.5f, 0.60f, 1.0f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val base = Color(0xFF0A0A0E)

                val b1 = Brush.radialGradient(listOf(c1.copy(alpha = 0.85f), c1.copy(alpha = 0.35f), Color.Transparent), Offset(w * o1x, h * o1y), w * r1)
                val b2 = Brush.radialGradient(listOf(c2.copy(alpha = 0.80f), c2.copy(alpha = 0.30f), Color.Transparent), Offset(w * o2x, h * o2y), w * r2)
                val b3 = Brush.radialGradient(listOf(c3.copy(alpha = 0.75f), c3.copy(alpha = 0.25f), Color.Transparent), Offset(w * o3x, h * o3y), w * r3)
                val b4 = Brush.radialGradient(listOf(c4.copy(alpha = 0.70f), c4.copy(alpha = 0.20f), Color.Transparent), Offset(w * o4x, h * o4y), w * r4)

                onDrawBehind {
                    drawRect(base)
                    drawRect(b1)
                    drawRect(b2)
                    drawRect(b3)
                    drawRect(b4)
                }
            }
    )
}

@Composable
fun ImmersiveArtworkBackground(
    mediaMetadata: MediaMetadata?,
    disableBlur: Boolean = false,
    animateScale: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val maxCoverScale = 1.035f
    val coverScale = if (animateScale) {
        val immersiveTransition = rememberInfiniteTransition(label = "immersiveArtworkScale")
        val animatedScale by immersiveTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = maxCoverScale,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "coverScale"
        )
        animatedScale
    } else {
        1.0f
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AnimatedContent(
            targetState = if (mediaMetadata?.isLocal == true) mediaMetadata.localPath else mediaMetadata?.thumbnailUrl,
            transitionSpec = {
                fadeIn(tween(800)) togetherWith fadeOut(tween(800))
            },
            label = "immersiveArtworkBackground"
        ) { artworkSource ->
            if (artworkSource != null) {
                val isLocal = mediaMetadata?.isLocal == true
                val highResArtwork = remember(artworkSource, isLocal) {
                    if (isLocal) artworkSource else artworkSource.resize(1200, 1200)
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isLandscape) {
                        val blurredRequest = remember(highResArtwork, isLocal) {
                            if (!isLocal) {
                                ImageRequest.Builder(context)
                                    .data(highResArtwork)
                                    .size(384, 384)
                                    .crossfade(600)
                                    .allowHardware(true)
                                    .build()
                            } else null
                        }

                        // Layer 1a: Base Full-Screen Blurred Backdrop
                        if (isLocal) {
                            AsyncImageLocal(
                                image = { imageCache.getLocalThumbnail(artworkSource, true) },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.15f
                                        scaleY = 1.15f
                                    }
                                    .let { if (!disableBlur) it.blur(56.dp) else it }
                            )
                        } else {
                            AsyncImage(
                                model = blurredRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.15f
                                        scaleY = 1.15f
                                    }
                                    .let { if (!disableBlur) it.blur(56.dp) else it }
                            )
                        }

                        // Layer 1b: Mirrored Top-Center Blurred Layer (faded smoothly over right side)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.85f),
                                                Color.Black.copy(alpha = 0.45f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.78f, size.height * 0.24f),
                                            radius = size.width * 0.62f
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            if (isLocal) {
                                AsyncImageLocal(
                                    image = { imageCache.getLocalThumbnail(artworkSource, true) },
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = -1.25f
                                            scaleY = 1.25f
                                        }
                                        .let { if (!disableBlur) it.blur(56.dp) else it }
                                )
                            } else {
                                AsyncImage(
                                    model = blurredRequest,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = -1.25f
                                            scaleY = 1.25f
                                        }
                                        .let { if (!disableBlur) it.blur(56.dp) else it }
                                )
                            }
                        }

                        // Layer 1c: Inverted Bottom-Center Blurred Layer (faded smoothly over lower-right)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.78f),
                                                Color.Black.copy(alpha = 0.35f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.62f, size.height * 0.85f),
                                            radius = size.width * 0.58f
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            if (isLocal) {
                                AsyncImageLocal(
                                    image = { imageCache.getLocalThumbnail(artworkSource, true) },
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.3f
                                            scaleY = -1.3f
                                        }
                                        .let { if (!disableBlur) it.blur(56.dp) else it }
                                )
                            } else {
                                AsyncImage(
                                    model = blurredRequest,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.BottomCenter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.3f
                                            scaleY = -1.3f
                                        }
                                        .let { if (!disableBlur) it.blur(56.dp) else it }
                                )
                            }
                        }

                        // Layer 1.5: Horizontal Artwork Depth Scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.00f to Color.Black.copy(alpha = 0.22f),
                                        0.45f to Color.Black.copy(alpha = 0.46f),
                                        1.00f to Color.Black.copy(alpha = 0.64f)
                                    )
                                )
                        )

                        // Layer 2: Clear Artwork on Left (Dissolves horizontally along smootherStep into backdrop)
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .fillMaxWidth(0.58f)
                                .graphicsLayer {
                                    clip = true
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    if (size.width <= 0f || size.height <= 0f) return@drawWithContent

                                    val horizontalStops = buildList {
                                        add(0f to Color.Black)
                                        for (i in 0..16) {
                                            val t = i / 16f
                                            val pos = 0.58f + t * 0.42f
                                            add(pos to Color.Black.copy(alpha = 1f - smootherStep(t)))
                                        }
                                    }
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colorStops = horizontalStops.toTypedArray(),
                                            startX = 0f,
                                            endX = size.width,
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            if (isLocal) {
                                AsyncImageLocal(
                                    image = { imageCache.getLocalThumbnail(artworkSource, false) },
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = coverScale
                                            scaleY = coverScale
                                        }
                                )
                            } else {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(highResArtwork)
                                        .crossfade(600)
                                        .allowHardware(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = coverScale
                                            scaleY = coverScale
                                        }
                                )
                            }
                        }
                    } else {
                        // Layer 1: Full-Screen Blurred Backdrop
                        if (isLocal) {
                            AsyncImageLocal(
                                image = { imageCache.getLocalThumbnail(artworkSource, true) },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { if (!disableBlur) it.blur(100.dp) else it }
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(highResArtwork)
                                    .size(384, 384)
                                    .crossfade(600)
                                    .allowHardware(false)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { if (!disableBlur) it.blur(100.dp) else it }
                            )
                        }

                        // Layer 1.5: Artwork Depth Scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.00f to Color.Black.copy(alpha = 0.34f),
                                        0.55f to Color.Black.copy(alpha = 0.48f),
                                        1.00f to Color.Black.copy(alpha = 0.64f)
                                    )
                                )
                        )

                        // Layer 2: Clear Artwork (Dissolves along smootherStep into backdrop)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.65f)
                                .graphicsLayer {
                                    clip = true
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    if (size.width <= 0f || size.height <= 0f) return@drawWithContent

                                    val verticalStops = buildList {
                                        add(0f to Color.Black)
                                        for (i in 0..16) {
                                            val t = i / 16f
                                            val pos = 0.58f + t * 0.42f
                                            add(pos to Color.Black.copy(alpha = 1f - smootherStep(t)))
                                        }
                                    }
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colorStops = verticalStops.toTypedArray(),
                                            startY = 0f,
                                            endY = size.height,
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            if (isLocal) {
                                AsyncImageLocal(
                                    image = { imageCache.getLocalThumbnail(artworkSource, false) },
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = coverScale
                                            scaleY = coverScale
                                        }
                                )
                            } else {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(highResArtwork)
                                        .crossfade(600)
                                        .allowHardware(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = coverScale
                                            scaleY = coverScale
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerV2Slider(
    sliderStyle: SliderStyle,
    currentPos: Long,
    duration: Long,
    isPlaying: Boolean,
    adaptivePrimary: Color,
    playerBackground: PlayerBackgroundStyle,
    useDarkTheme: Boolean,
    onValueChange: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var scrubbedValue by remember { mutableStateOf<Float?>(null) }
    val maxRange = if (duration == C.TIME_UNSET || duration <= 0L) 0f else duration.toFloat()
    val displayValue = (scrubbedValue ?: currentPos.toFloat()).coerceIn(0f, maxRange)

    val sliderState = remember(maxRange) {
        SliderState(
            value = displayValue,
            trackRange = 0f..maxRange
        )
    }
    LaunchedEffect(displayValue, sliderState) {
        if (!sliderState.isDragging && sliderState.value != displayValue) {
            sliderState.value = displayValue
        }
    }

    when (sliderStyle) {
        SliderStyle.EXPANDING -> {
            val trackInteractionSource = remember { MutableInteractionSource() }
            val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
            val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
            val isTrackActive = isTrackDragged || isTrackPressed

            val trackHeight by animateDpAsState(
                targetValue = if (isTrackActive) 12.dp else 6.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                label = "trackScale"
            )

            Slider(
                state = sliderState,
                onValueChange = { value ->
                    sliderState.value = value
                    scrubbedValue = value
                    onValueChange(value.toLong())
                },
                onValueChangeFinished = {
                    scrubbedValue?.toLong()?.let(onSeekTo)
                    scrubbedValue = null
                },
                enabled = maxRange > 0f,
                interactionSource = trackInteractionSource,
                thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                track = { state ->
                    PlayerSliderTrack(
                        sliderState = state,
                        trackHeight = trackHeight,
                        colors = PlayerSliderColors.getSliderColors(
                            activeColor = adaptivePrimary.copy(alpha = 0.8f),
                            playerBackground = playerBackground,
                            useDarkTheme = useDarkTheme
                        )
                    )
                },
                modifier = modifier.fillMaxWidth()
            )
        }
        SliderStyle.SLIM -> {
            Slider(
                state = sliderState,
                onValueChange = { value ->
                    sliderState.value = value
                    scrubbedValue = value
                    onValueChange(value.toLong())
                },
                onValueChangeFinished = {
                    scrubbedValue?.toLong()?.let(onSeekTo)
                    scrubbedValue = null
                },
                enabled = maxRange > 0f,
                thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                track = { state ->
                    PlayerSliderTrack(
                        sliderState = state,
                        colors = PlayerSliderColors.getSliderColors(
                            activeColor = adaptivePrimary,
                            playerBackground = playerBackground,
                            useDarkTheme = useDarkTheme
                        ),
                        trackHeight = 3.dp
                    )
                },
                modifier = modifier.fillMaxWidth()
            )
        }
        else -> {
            Slider(
                state = sliderState,
                onValueChange = { value ->
                    sliderState.value = value
                    scrubbedValue = value
                    onValueChange(value.toLong())
                },
                onValueChangeFinished = {
                    scrubbedValue?.toLong()?.let(onSeekTo)
                    scrubbedValue = null
                },
                enabled = maxRange > 0f,
                colors = SliderDefaults.colors(
                    activeTrackColor = adaptivePrimary,
                    inactiveTrackColor = adaptivePrimary.copy(alpha = 0.25f),
                    thumbColor = adaptivePrimary
                ),
                modifier = modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    showCollapsedContent: Boolean = true,
    isFullscreenVideo: Boolean = false,
    onEnterFullscreenVideo: () -> Unit = {},
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val playerConnection = LocalPlayerConnection.current ?: return
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val shuffleModeEnabled by isShuffleEnabled.collectAsState()
    val playerVolume by playerConnection.service.playerVolume.collectAsState()

    var playerState by remember { mutableStateOf(PlayerInternalState.COVER) }
    var controlsVisible by remember { mutableStateOf(true) }

    BackHandler(enabled = playerState != PlayerInternalState.COVER) {
        playerState = PlayerInternalState.COVER
    }

    LaunchedEffect(playerState) {
        if (playerState != PlayerInternalState.LYRICS) {
            controlsVisible = true
        }
    }

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var sliderPosition by remember { mutableStateOf<Long?>(null) }

    val playerBackground by rememberEnumPreference(PlayerBackgroundStyleKey, defaultValue = PlayerBackgroundStyle.LIVE_MESH)
    val studioPlayerDesign by rememberPreference(StudioPlayerDesignKey, defaultValue = false)
    val thumbnailCornerRadius = ThumbnailCornerRadius.value
    val coverResolution = CoverResolution.RES_1080
    val sliderStyle = SliderStyle.EXPANDING
    val showPlayerThumbnailShadow = true
    val playerThumbnailShadowElevation = 10f

    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    var gradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    LaunchedEffect(mediaMetadata) {
        if (powerManager.isPowerSaveMode) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            if (mediaMetadata?.isLocal == true) {
                imageCache.getLocalThumbnail(mediaMetadata?.localPath)?.extractGradientColors()?.let {
                    gradientColors = it
                }
            } else {
                val result = (ImageLoader(context).execute(
                    ImageRequest.Builder(context)
                        .data(mediaMetadata?.thumbnailUrl)
                        .allowHardware(false)
                        .build()
                ).drawable as? BitmapDrawable)?.bitmap?.extractGradientColors()
                result?.let { gradientColors = it }
            }
        }
    }

    LaunchedEffect(playbackState, mediaMetadata?.id) {
        if (playbackState == STATE_READY || playbackState == STATE_BUFFERING) {
            while (isActive) {
                delay(200)
                val rawDuration = playerConnection.player.duration
                val fallbackDuration = (mediaMetadata?.duration?.takeIf { it > 0 }?.times(1000L)) ?: 0L
                duration = if (rawDuration == C.TIME_UNSET || rawDuration <= 0L) fallbackDuration else rawDuration
                if (sliderPosition == null) {
                    position = playerConnection.player.currentPosition.coerceAtLeast(0L)
                }
            }
        }
    }

    LaunchedEffect(mediaMetadata?.id) {
        sliderPosition = null
        val rawDuration = playerConnection.player.duration
        val fallbackDuration = (mediaMetadata?.duration?.takeIf { it > 0 }?.times(1000L)) ?: 0L
        position = playerConnection.player.currentPosition.coerceAtLeast(0L)
        duration = if (rawDuration == C.TIME_UNSET || rawDuration <= 0L) fallbackDuration else rawDuration
    }

    val isLightGradient = playerBackground == PlayerBackgroundStyle.GRADIENT &&
        gradientColors.size >= 2 &&
        (gradientColors.take(2).map { it.luminance() }.average() > 0.52)
    val useLightInk = when {
        playerBackground == PlayerBackgroundStyle.DEFAULT -> useDarkTheme
        isLightGradient -> false
        else -> true
    }

    val adaptivePrimary by animateColorAsState(
        targetValue = when {
            playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onSurface
            useLightInk -> Color.White
            else -> Color(0xFF16161A)
        },
        label = "adaptivePrimary"
    )
    val adaptiveSecondary by animateColorAsState(
        targetValue = when {
            playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onSurfaceVariant
            useLightInk -> Color.White.copy(alpha = 0.72f)
            else -> Color(0xFF16161A).copy(alpha = 0.70f)
        },
        label = "adaptiveSecondary"
    )
    val adaptiveSurface by animateColorAsState(
        targetValue = when {
            playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surfaceVariant
            useLightInk -> Color.White.copy(alpha = 0.2f)
            else -> Color.Black.copy(alpha = 0.12f)
        },
        label = "adaptiveSurface"
    )

    val immersiveDimAlpha by animateFloatAsState(
        targetValue = if (playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK && playerState != PlayerInternalState.COVER) 0.55f else 0f,
        animationSpec = tween(250),
        label = "immersiveDimAlpha"
    )

    BottomSheet(
        state = state,
        modifier = modifier,
        backgroundColor = if (playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
            Color.Black
        } else if (useDarkTheme || playerBackground == PlayerBackgroundStyle.DEFAULT || isLightGradient) {
            MaterialTheme.colorScheme.surfaceColorAtElevation(NavigationBarDefaults.Elevation)
        } else Color(0xFF0E0E13),
        onDismiss = {
            playerConnection.player.stop()
            playerConnection.player.clearMediaItems()
            playerConnection.service.deInitQueue()
        },
        showCollapsedContent = showCollapsedContent,
        collapsedContent = {
            if (showCollapsedContent) {
                MiniPlayer(
                    position = position,
                    duration = duration
                )
            }
        }
    ) {
        AnimatedVisibility(
            visible = (playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK || !powerManager.isPowerSaveMode) &&
                (state.value > state.collapsedBound),
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200))
        ) {
            if (playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ImmersiveArtworkBackground(
                        mediaMetadata = currentSong?.toMediaMetadata() ?: mediaMetadata,
                        disableBlur = false,
                        animateScale = !powerManager.isPowerSaveMode
                    )
                    if (immersiveDimAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = immersiveDimAlpha))
                        )
                    }
                }
            } else if (playerBackground == PlayerBackgroundStyle.LIVE_MESH || playerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
                LiveMeshBackground(
                    colors = gradientColors,
                    isPlaying = isPlaying
                )
            } else if (playerBackground == PlayerBackgroundStyle.BLUR) {
                if (mediaMetadata?.isLocal == true) {
                    mediaMetadata?.let {
                        AsyncImageLocal(
                            image = { imageCache.getLocalThumbnail(it.localPath) },
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(150.dp)
                        )
                    }
                } else {
                    AsyncImage(
                        model = mediaMetadata?.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(150.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.40f))
                )
            } else if (playerBackground == PlayerBackgroundStyle.GRADIENT && gradientColors.size >= 2) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(gradientColors), alpha = 0.85f)
                )
            }
        }

        val resolvedMetadata = currentSong?.toMediaMetadata()?.copy(
            isVideo = mediaMetadata?.isVideo == true
        ) ?: mediaMetadata

        if (studioPlayerDesign) {
            StudioNowPlayingScreen(
                state = state,
                navController = navController,
                mediaMetadata = resolvedMetadata,
                currentSong = currentSong,
                currentLyrics = currentLyrics,
                isPlaying = isPlaying,
                playbackState = playbackState,
                position = position,
                duration = duration,
                sliderPosition = sliderPosition,
                onSliderPositionChange = { sliderPosition = it },
                onSeekTo = { pos ->
                    playerConnection.player.seekTo(pos)
                    position = pos
                    sliderPosition = null
                },
                playerState = playerState,
                onPlayerStateChange = { playerState = it },
                controlsVisible = controlsVisible,
                onToggleControlsVisible = { controlsVisible = !controlsVisible },
                canSkipPrevious = canSkipPrevious,
                canSkipNext = canSkipNext,
                playerVolume = playerVolume,
                repeatMode = repeatMode,
                shuffleModeEnabled = shuffleModeEnabled,
                playerBackground = playerBackground,
                useDarkTheme = useDarkTheme,
                coverResolution = coverResolution,
                isFullscreenVideo = isFullscreenVideo,
                onEnterFullscreenVideo = onEnterFullscreenVideo,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (isLandscape) {
            PlayerV2Landscape(
                state = state,
                navController = navController,
                mediaMetadata = resolvedMetadata,
                currentSong = currentSong,
                currentLyrics = currentLyrics,
                isPlaying = isPlaying,
                playbackState = playbackState,
                position = position,
                duration = duration,
                sliderPosition = sliderPosition,
                onSliderPositionChange = { sliderPosition = it },
                onSeekTo = { pos ->
                    playerConnection.player.seekTo(pos)
                    position = pos
                    sliderPosition = null
                },
                playerState = playerState,
                onPlayerStateChange = { playerState = it },
                canSkipPrevious = canSkipPrevious,
                canSkipNext = canSkipNext,
                playerVolume = playerVolume,
                repeatMode = repeatMode,
                shuffleModeEnabled = shuffleModeEnabled,
                sliderStyle = sliderStyle,
                playerBackground = playerBackground,
                thumbnailCornerRadius = thumbnailCornerRadius,
                coverResolution = coverResolution,
                showPlayerThumbnailShadow = showPlayerThumbnailShadow,
                playerThumbnailShadowElevation = playerThumbnailShadowElevation,
                adaptivePrimary = adaptivePrimary,
                adaptiveSecondary = adaptiveSecondary,
                adaptiveSurface = adaptiveSurface,
                isFullscreenVideo = isFullscreenVideo,
                onEnterFullscreenVideo = onEnterFullscreenVideo,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PlayerV2Portrait(
                state = state,
                navController = navController,
                mediaMetadata = resolvedMetadata,
                currentSong = currentSong,
                currentLyrics = currentLyrics,
                isPlaying = isPlaying,
                playbackState = playbackState,
                position = position,
                duration = duration,
                sliderPosition = sliderPosition,
                onSliderPositionChange = { sliderPosition = it },
                onSeekTo = { pos ->
                    playerConnection.player.seekTo(pos)
                    position = pos
                    sliderPosition = null
                },
                playerState = playerState,
                onPlayerStateChange = { playerState = it },
                controlsVisible = controlsVisible,
                onToggleControlsVisible = { controlsVisible = !controlsVisible },
                canSkipPrevious = canSkipPrevious,
                canSkipNext = canSkipNext,
                playerVolume = playerVolume,
                repeatMode = repeatMode,
                shuffleModeEnabled = shuffleModeEnabled,
                sliderStyle = sliderStyle,
                playerBackground = playerBackground,
                thumbnailCornerRadius = thumbnailCornerRadius,
                coverResolution = coverResolution,
                showPlayerThumbnailShadow = showPlayerThumbnailShadow,
                playerThumbnailShadowElevation = playerThumbnailShadowElevation,
                adaptivePrimary = adaptivePrimary,
                adaptiveSecondary = adaptiveSecondary,
                adaptiveSurface = adaptiveSurface,
                isFullscreenVideo = isFullscreenVideo,
                onEnterFullscreenVideo = onEnterFullscreenVideo,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun PlayerV2Landscape(
    state: BottomSheetState,
    navController: NavController,
    mediaMetadata: MediaMetadata?,
    currentSong: Song?,
    currentLyrics: LyricsEntity?,
    isPlaying: Boolean,
    playbackState: Int,
    position: Long,
    duration: Long,
    sliderPosition: Long?,
    onSliderPositionChange: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    playerState: PlayerInternalState,
    onPlayerStateChange: (PlayerInternalState) -> Unit,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerVolume: Float,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    sliderStyle: SliderStyle,
    playerBackground: PlayerBackgroundStyle,
    thumbnailCornerRadius: Float,
    coverResolution: CoverResolution,
    showPlayerThumbnailShadow: Boolean,
    playerThumbnailShadowElevation: Float,
    adaptivePrimary: Color,
    adaptiveSecondary: Color,
    adaptiveSurface: Color,
    isFullscreenVideo: Boolean = false,
    onEnterFullscreenVideo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val coverRadius = thumbnailCornerRadius.dp
    val isLiked = currentSong?.song?.liked == true
    val currentPos = sliderPosition ?: position

    var isMuted by remember { mutableStateOf(false) }
    var previousVolume by remember { mutableFloatStateOf(1f) }

    AnimatedContent(
        targetState = playerState,
        transitionSpec = {
            (fadeIn(tween(250, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.96f))
                .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.96f))
        },
        label = "landscapeStateAnimation",
        modifier = modifier.fillMaxSize()
    ) { currentUiState ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentUiState == PlayerInternalState.COVER) {
                val isVideoTrack = mediaMetadata?.isVideo == true && !mediaMetadata.isLocal
                val videoSize by playerConnection.videoSize.collectAsState()
                val hasRenderedVideoFrame by playerConnection.hasRenderedVideoFrame.collectAsState()
                val videoAspect = if (videoSize.width > 0 && videoSize.height > 0) {
                    (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.56f, 2.39f)
                } else {
                    16f / 9f
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isVideoTrack) {
                        val fitModifier = if (maxWidth / videoAspect <= maxHeight * 0.9f) {
                            Modifier.fillMaxWidth().aspectRatio(videoAspect)
                        } else {
                            Modifier.fillMaxHeight(0.9f).aspectRatio(videoAspect)
                        }
                        Box(
                            modifier = fitModifier
                                .customSoftShadow(
                                    elevation = playerThumbnailShadowElevation.dp,
                                    cornerRadius = coverRadius,
                                    enabled = showPlayerThumbnailShadow
                                )
                                .background(Color.Black, RoundedCornerShape(coverRadius))
                                .clip(RoundedCornerShape(coverRadius))
                                .SwipeGesture(
                                    enabled = true,
                                    onSwipeLeft = { if (canSkipNext) playerConnection.player.seekToNext() },
                                    onSwipeRight = { if (canSkipPrevious) playerConnection.player.seekToPrevious() }
                                )
                        ) {
                            PlayerVideoStage(
                                playerConnection = playerConnection,
                                mediaMetadata = mediaMetadata,
                                coverResolution = coverResolution,
                                isSheetExpandedOrVisible = !state.isCollapsed && !state.isDismissed && !isFullscreenVideo,
                                hasRenderedVideoFrame = hasRenderedVideoFrame,
                                onEnterFullscreenVideo = onEnterFullscreenVideo,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else if (playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .SwipeGesture(
                                    enabled = true,
                                    onSwipeLeft = { if (canSkipNext) playerConnection.player.seekToNext() },
                                    onSwipeRight = { if (canSkipPrevious) playerConnection.player.seekToPrevious() }
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.88f)
                                .aspectRatio(1f)
                                .customSoftShadow(
                                    elevation = playerThumbnailShadowElevation.dp,
                                    cornerRadius = coverRadius,
                                    enabled = showPlayerThumbnailShadow
                                )
                                .background(adaptiveSurface, RoundedCornerShape(coverRadius))
                                .clip(RoundedCornerShape(coverRadius))
                                .SwipeGesture(
                                    enabled = true,
                                    onSwipeLeft = { if (canSkipNext) playerConnection.player.seekToNext() },
                                    onSwipeRight = { if (canSkipPrevious) playerConnection.player.seekToPrevious() }
                                )
                        ) {
                            if (mediaMetadata?.isLocal == true) {
                                AsyncImageLocal(
                                    image = { imageCache.getLocalThumbnail(mediaMetadata.localPath, false) },
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                AsyncImage(
                                    model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { state.collapseSoft() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = stringResource(R.string.action_back),
                                tint = adaptivePrimary
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = playerConnection::toggleLike,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isLiked) MaterialTheme.colorScheme.error else adaptivePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    menuState.show {
                                        PlayerMenu(
                                            mediaMetadata = mediaMetadata,
                                            navController = navController,
                                            playerBottomSheetState = state,
                                            onDismiss = menuState::dismiss,
                                            onOpenFullscreenVideo = {
                                                if (mediaMetadata?.isVideo != true) {
                                                    playerConnection.setVideoEnabled(true)
                                                }
                                                onEnterFullscreenVideo()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = null,
                                    tint = adaptivePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = adaptivePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .basicMarquee(iterations = 1, initialDelayMillis = 2000, velocity = 30.dp)
                                .clickable {
                                    state.collapseSoft()
                                    mediaMetadata?.album?.id?.let { navController.navigate("album/$it") }
                                }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = mediaMetadata?.artists?.firstOrNull()?.name ?: stringResource(R.string.unknown),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = adaptiveSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .basicMarquee(iterations = 1, initialDelayMillis = 2000, velocity = 30.dp)
                                .clickable {
                                    state.collapseSoft()
                                    mediaMetadata?.artists?.firstOrNull()?.id?.let { navController.navigate("artist/$it") }
                                }
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        PlayerV2Slider(
                            sliderStyle = sliderStyle,
                            currentPos = currentPos,
                            duration = duration,
                            isPlaying = isPlaying,
                            adaptivePrimary = adaptivePrimary,
                            playerBackground = playerBackground,
                            useDarkTheme = isSystemInDarkTheme(),
                            onValueChange = onSliderPositionChange,
                            onSeekTo = onSeekTo
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = makeTimeString(currentPos),
                                color = adaptiveSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "-" + makeTimeString(maxOf(0L, duration - currentPos)),
                                color = adaptiveSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { playerConnection.triggerShuffle() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.shuffle),
                                tint = if (shuffleModeEnabled) adaptivePrimary else adaptiveSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { if (canSkipPrevious) playerConnection.player.seekToPrevious() },
                            enabled = canSkipPrevious,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = null,
                                tint = if (canSkipPrevious) adaptivePrimary else adaptivePrimary.copy(alpha = 0.35f),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        val landscapePlayInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                if (playbackState == STATE_ENDED) {
                                    playerConnection.player.seekTo(0, 0)
                                    playerConnection.player.playWhenReady = true
                                } else {
                                    playerConnection.player.togglePlayPause()
                                }
                            },
                            interactionSource = landscapePlayInteraction,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(56.dp)
                                .interactiveGlassSurface(
                                    shape = CircleShape,
                                    interactionSource = landscapePlayInteraction,
                                    surfaceTint = adaptivePrimary.copy(alpha = 0.16f),
                                    fallbackColor = adaptivePrimary.copy(alpha = 0.15f),
                                    liftScale = 1.07f,
                                    pressScale = 0.88f,
                                    squashStrength = 0.06f,
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (playbackState == STATE_ENDED) Icons.Rounded.Replay else if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                    tint = adaptivePrimary
                                )
                            }
                        }

                        IconButton(
                            onClick = { if (canSkipNext) playerConnection.player.seekToNext() },
                            enabled = canSkipNext,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = if (canSkipNext) adaptivePrimary else adaptivePrimary.copy(alpha = 0.35f),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        IconButton(
                            onClick = { playerConnection.player.toggleRepeatMode() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = when (repeatMode) {
                                    REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne
                                    else -> Icons.Rounded.Repeat
                                },
                                contentDescription = null,
                                tint = if (repeatMode != REPEAT_MODE_OFF) adaptivePrimary else adaptiveSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeMute,
                            contentDescription = null,
                            tint = adaptiveSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    if (isMuted) {
                                        playerConnection.service.playerVolume.value = previousVolume
                                        isMuted = false
                                    } else {
                                        previousVolume = playerVolume
                                        playerConnection.service.playerVolume.value = 0f
                                        isMuted = true
                                    }
                                }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        val volumeValue = (if (isMuted) 0f else playerVolume).coerceIn(0f, 1f)
                        val volumeSliderState = remember {
                            SliderState(
                                value = volumeValue,
                                trackRange = 0f..1f
                            )
                        }
                        LaunchedEffect(volumeValue) {
                            if (!volumeSliderState.isDragging && volumeSliderState.value != volumeValue) {
                                volumeSliderState.value = volumeValue
                            }
                        }
                        Slider(
                            state = volumeSliderState,
                            onValueChange = { newValue ->
                                volumeSliderState.value = newValue
                                playerConnection.service.playerVolume.value = newValue
                                if (newValue > 0f) isMuted = false
                            },
                            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                            track = { sliderState ->
                                PlayerSliderTrack(
                                    sliderState = sliderState,
                                    trackHeight = 4.dp,
                                    colors = PlayerSliderColors.getSliderColors(
                                        activeColor = adaptivePrimary.copy(alpha = 0.8f),
                                        playerBackground = playerBackground,
                                        useDarkTheme = isSystemInDarkTheme()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).height(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = adaptiveSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    playerConnection.service.playerVolume.value = 1f
                                    isMuted = false
                                }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isQueueActive = playerState == PlayerInternalState.QUEUE
                        IconButton(onClick = { onPlayerStateChange(if (isQueueActive) PlayerInternalState.COVER else PlayerInternalState.QUEUE) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = stringResource(R.string.queue),
                                tint = if (isQueueActive) adaptivePrimary else adaptiveSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        val isLyricsActive = playerState == PlayerInternalState.LYRICS
                        IconButton(onClick = { onPlayerStateChange(if (isLyricsActive) PlayerInternalState.COVER else PlayerInternalState.LYRICS) }) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = stringResource(R.string.lyrics_settings_title),
                                tint = if (isLyricsActive) adaptivePrimary else adaptiveSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        if (mediaMetadata != null && !mediaMetadata.isLocal) {
                            IconButton(
                                onClick = {
                                    if (!mediaMetadata.isVideo) {
                                        playerConnection.setVideoEnabled(true)
                                    }
                                    onEnterFullscreenVideo()
                                },
                                modifier = Modifier.testTag(
                                    if (mediaMetadata.isVideo) "player_landscape_fullscreen_video_button"
                                    else "player_landscape_watch_video_button"
                                )
                            ) {
                                Icon(
                                    imageVector = if (mediaMetadata.isVideo) Icons.Rounded.Fullscreen else Icons.Rounded.OndemandVideo,
                                    contentDescription = stringResource(
                                        if (mediaMetadata.isVideo) R.string.video_fullscreen else R.string.video_watch
                                    ),
                                    tint = if (mediaMetadata.isVideo) adaptivePrimary else adaptiveSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onPlayerStateChange(PlayerInternalState.COVER) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = stringResource(R.string.action_back),
                                tint = adaptivePrimary
                            )
                        }

                        IconButton(
                            onClick = {
                                onPlayerStateChange(
                                    if (currentUiState == PlayerInternalState.LYRICS) PlayerInternalState.QUEUE
                                    else PlayerInternalState.LYRICS
                                )
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (currentUiState == PlayerInternalState.LYRICS) Icons.AutoMirrored.Rounded.QueueMusic else Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint = adaptivePrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(adaptiveSurface)
                                .clickable { onPlayerStateChange(PlayerInternalState.COVER) }
                        ) {
                            if (mediaMetadata?.isLocal == true) {
                                AsyncImageLocal(
                                    image = { imageCache.getLocalThumbnail(mediaMetadata.localPath, true) },
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                AsyncImage(
                                    model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = adaptivePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = mediaMetadata?.artists?.firstOrNull()?.name ?: stringResource(R.string.unknown),
                                style = MaterialTheme.typography.bodySmall,
                                color = adaptiveSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = playerConnection::toggleLike,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isLiked) MaterialTheme.colorScheme.error else adaptivePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        PlayerV2Slider(
                            sliderStyle = sliderStyle,
                            currentPos = currentPos,
                            duration = duration,
                            isPlaying = isPlaying,
                            adaptivePrimary = adaptivePrimary,
                            playerBackground = playerBackground,
                            useDarkTheme = isSystemInDarkTheme(),
                            onValueChange = onSliderPositionChange,
                            onSeekTo = onSeekTo
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = makeTimeString(currentPos),
                                color = adaptiveSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "-" + makeTimeString(maxOf(0L, duration - currentPos)),
                                color = adaptiveSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (canSkipPrevious) playerConnection.player.seekToPrevious() },
                            enabled = canSkipPrevious,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = null,
                                tint = adaptivePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        val landscapeDrawerPlayInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                if (playbackState == STATE_ENDED) {
                                    playerConnection.player.seekTo(0, 0)
                                    playerConnection.player.playWhenReady = true
                                } else {
                                    playerConnection.player.togglePlayPause()
                                }
                            },
                            interactionSource = landscapeDrawerPlayInteraction,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(48.dp)
                                .interactiveGlassSurface(
                                    shape = CircleShape,
                                    interactionSource = landscapeDrawerPlayInteraction,
                                    surfaceTint = adaptivePrimary.copy(alpha = 0.16f),
                                    fallbackColor = adaptivePrimary.copy(alpha = 0.15f),
                                    liftScale = 1.07f,
                                    pressScale = 0.88f,
                                    squashStrength = 0.06f,
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (playbackState == STATE_ENDED) Icons.Rounded.Replay else if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = adaptivePrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { if (canSkipNext) playerConnection.player.seekToNext() },
                            enabled = canSkipNext,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = adaptivePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(adaptiveSurface.copy(alpha = 0.12f))
                ) {
                    if (currentUiState == PlayerInternalState.LYRICS) {
                        Lyrics(
                            sliderPositionProvider = { sliderPosition },
                            onClose = { onPlayerStateChange(PlayerInternalState.COVER) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (currentUiState == PlayerInternalState.QUEUE) {
                        QueueV2(
                            navController = navController,
                            playerBottomSheetState = state,
                            lightInkOverride = adaptivePrimary.luminance() > 0.5f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerV2Portrait(
    state: BottomSheetState,
    navController: NavController,
    mediaMetadata: MediaMetadata?,
    currentSong: Song?,
    currentLyrics: LyricsEntity?,
    isPlaying: Boolean,
    playbackState: Int,
    position: Long,
    duration: Long,
    sliderPosition: Long?,
    onSliderPositionChange: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    playerState: PlayerInternalState,
    onPlayerStateChange: (PlayerInternalState) -> Unit,
    controlsVisible: Boolean,
    onToggleControlsVisible: () -> Unit,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerVolume: Float,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    sliderStyle: SliderStyle,
    playerBackground: PlayerBackgroundStyle,
    thumbnailCornerRadius: Float,
    coverResolution: CoverResolution,
    showPlayerThumbnailShadow: Boolean,
    playerThumbnailShadowElevation: Float,
    adaptivePrimary: Color,
    adaptiveSecondary: Color,
    adaptiveSurface: Color,
    isFullscreenVideo: Boolean = false,
    onEnterFullscreenVideo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val currentPos = sliderPosition ?: position
    val isLiked = currentSong?.song?.liked == true
    val coverRadius = thumbnailCornerRadius.dp

    var isMuted by remember { mutableStateOf(false) }
    var previousVolume by remember { mutableFloatStateOf(1f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = WindowInsets.systemBars.asPaddingValues().calculateTopPadding())
                .padding(bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(adaptivePrimary.copy(alpha = 0.3f))
                        .clickable { state.collapseSoft() }
                )
            }

            Box(
                modifier = Modifier.weight(1f)
            ) {
                AnimatedContent(
                    targetState = playerState,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(250, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "InternalWindow"
                ) { targetState ->
                    if (targetState == PlayerInternalState.COVER) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                        ) {
                            Spacer(modifier = Modifier.weight(1f))

                            val isVideoTrack = mediaMetadata?.isVideo == true && !mediaMetadata.isLocal
                            val videoSize by playerConnection.videoSize.collectAsState()
                            val hasRenderedVideoFrame by playerConnection.hasRenderedVideoFrame.collectAsState()
                            val videoAspect = if (videoSize.width > 0 && videoSize.height > 0) {
                                (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.56f, 2.39f)
                            } else {
                                16f / 9f
                            }

                            if (isVideoTrack) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(videoAspect)
                                        .customSoftShadow(
                                            elevation = playerThumbnailShadowElevation.dp,
                                            cornerRadius = coverRadius,
                                            enabled = showPlayerThumbnailShadow
                                        )
                                        .background(Color.Black, RoundedCornerShape(coverRadius))
                                        .clip(RoundedCornerShape(coverRadius))
                                        .SwipeGesture(
                                            enabled = true,
                                            onSwipeLeft = { if (canSkipNext) playerConnection.player.seekToNext() },
                                            onSwipeRight = { if (canSkipPrevious) playerConnection.player.seekToPrevious() }
                                        )
                                ) {
                                    PlayerVideoStage(
                                        playerConnection = playerConnection,
                                        mediaMetadata = mediaMetadata,
                                        coverResolution = coverResolution,
                                        isSheetExpandedOrVisible = !state.isCollapsed && !state.isDismissed && !isFullscreenVideo,
                                        hasRenderedVideoFrame = hasRenderedVideoFrame,
                                        onEnterFullscreenVideo = onEnterFullscreenVideo,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            } else if (playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .SwipeGesture(
                                            enabled = true,
                                            onSwipeLeft = { if (canSkipNext) playerConnection.player.seekToNext() },
                                            onSwipeRight = { if (canSkipPrevious) playerConnection.player.seekToPrevious() }
                                        )
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .customSoftShadow(
                                            elevation = playerThumbnailShadowElevation.dp,
                                            cornerRadius = coverRadius,
                                            enabled = showPlayerThumbnailShadow
                                        )
                                        .background(adaptiveSurface, RoundedCornerShape(coverRadius))
                                        .clip(RoundedCornerShape(coverRadius))
                                        .SwipeGesture(
                                            enabled = true,
                                            onSwipeLeft = { if (canSkipNext) playerConnection.player.seekToNext() },
                                            onSwipeRight = { if (canSkipPrevious) playerConnection.player.seekToPrevious() }
                                        )
                                ) {
                                    if (mediaMetadata?.isLocal == true) {
                                        AsyncImageLocal(
                                            image = { imageCache.getLocalThumbnail(mediaMetadata.localPath, false) },
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        AsyncImage(
                                            model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = adaptivePrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .basicMarquee(iterations = 1, initialDelayMillis = 2000, velocity = 30.dp)
                                            .clickable {
                                                state.collapseSoft()
                                                mediaMetadata?.album?.id?.let { navController.navigate("album/$it") }
                                            }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = mediaMetadata?.artists?.firstOrNull()?.name ?: stringResource(R.string.unknown),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = adaptiveSecondary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .basicMarquee(iterations = 1, initialDelayMillis = 2000, velocity = 30.dp)
                                            .clickable {
                                                state.collapseSoft()
                                                mediaMetadata?.artists?.firstOrNull()?.id?.let { navController.navigate("artist/$it") }
                                            }
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .interactiveGlassSurface(
                                                shape = CircleShape,
                                                selected = isLiked,
                                                surfaceTint = adaptivePrimary.copy(alpha = if (isLiked) 0.18f else 0.10f),
                                                fallbackColor = adaptivePrimary.copy(alpha = 0.1f),
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        IconButton(onClick = playerConnection::toggleLike) {
                                            Icon(
                                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = null,
                                                tint = if (isLiked) MaterialTheme.colorScheme.error else adaptivePrimary,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .interactiveGlassSurface(
                                                shape = CircleShape,
                                                surfaceTint = adaptivePrimary.copy(alpha = 0.10f),
                                                fallbackColor = adaptivePrimary.copy(alpha = 0.1f),
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = mediaMetadata,
                                                        navController = navController,
                                                        playerBottomSheetState = state,
                                                        onDismiss = menuState::dismiss,
                                                        onOpenFullscreenVideo = {
                                                            if (mediaMetadata?.isVideo != true) {
                                                                playerConnection.setVideoEnabled(true)
                                                            }
                                                            onEnterFullscreenVideo()
                                                        }
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = null,
                                                tint = adaptivePrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (targetState == PlayerInternalState.LYRICS || targetState == PlayerInternalState.QUEUE) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            val miniRadius = (thumbnailCornerRadius / 2f).coerceAtLeast(4f).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .customSoftShadow(
                                            elevation = playerThumbnailShadowElevation.dp / 2f,
                                            cornerRadius = miniRadius,
                                            enabled = showPlayerThumbnailShadow
                                        )
                                        .background(adaptiveSurface, RoundedCornerShape(miniRadius))
                                        .clip(RoundedCornerShape(miniRadius))
                                        .clickable { onPlayerStateChange(PlayerInternalState.COVER) }
                                ) {
                                    if (mediaMetadata?.isLocal == true) {
                                        AsyncImageLocal(
                                            image = { imageCache.getLocalThumbnail(mediaMetadata.localPath, true) },
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        AsyncImage(
                                            model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mediaMetadata?.title ?: stringResource(R.string.unknown),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = adaptivePrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = mediaMetadata?.artists?.firstOrNull()?.name ?: stringResource(R.string.unknown),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = adaptiveSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = playerConnection::toggleLike) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = null,
                                            tint = if (isLiked) MaterialTheme.colorScheme.error else adaptivePrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (targetState == PlayerInternalState.QUEUE) {
                                                menuState.show {
                                                    PlayerMenu(
                                                        mediaMetadata = mediaMetadata,
                                                        navController = navController,
                                                        playerBottomSheetState = state,
                                                        onDismiss = menuState::dismiss,
                                                        onOpenFullscreenVideo = {
                                                            if (mediaMetadata?.isVideo != true) {
                                                                playerConnection.setVideoEnabled(true)
                                                            }
                                                            onEnterFullscreenVideo()
                                                        }
                                                    )
                                                }
                                            } else {
                                                mediaMetadata?.let { meta ->
                                                    menuState.show {
                                                        LyricsMenu(
                                                            lyricsProvider = { currentLyrics },
                                                            mediaMetadataProvider = { meta },
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = null,
                                            tint = adaptivePrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            ) {
                                if (targetState == PlayerInternalState.LYRICS) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Lyrics(
                                            sliderPositionProvider = { sliderPosition },
                                            onClose = { onPlayerStateChange(PlayerInternalState.COVER) },
                                            bottomEndReservedPadding = 56.dp,
                                            modifier = Modifier.fillMaxSize()
                                        )

                                        val v2ToggleInteraction = remember { MutableInteractionSource() }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(16.dp)
                                                .size(40.dp)
                                                .interactiveGlassSurface(
                                                    shape = CircleShape,
                                                    interactionSource = v2ToggleInteraction,
                                                    surfaceTint = adaptivePrimary.copy(alpha = 0.16f),
                                                    fallbackColor = adaptivePrimary.copy(alpha = 0.15f),
                                                )
                                                .clickable(interactionSource = v2ToggleInteraction, indication = null) { onToggleControlsVisible() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (controlsVisible) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                                contentDescription = null,
                                                tint = adaptivePrimary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                } else {
                                    QueueV2(
                                        navController = navController,
                                        playerBottomSheetState = state,
                                        lightInkOverride = adaptivePrimary.luminance() > 0.5f,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing)) +
                    slideInVertically(animationSpec = tween(300, easing = FastOutSlowInEasing)) { it } +
                    expandVertically(animationSpec = tween(300, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                    slideOutVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) { it } +
                    shrinkVertically(animationSpec = tween(200, easing = FastOutSlowInEasing))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    PlayerV2Slider(
                        sliderStyle = sliderStyle,
                        currentPos = currentPos,
                        duration = duration,
                        isPlaying = isPlaying,
                        adaptivePrimary = adaptivePrimary,
                        playerBackground = playerBackground,
                        useDarkTheme = isSystemInDarkTheme(),
                        onValueChange = onSliderPositionChange,
                        onSeekTo = onSeekTo
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = makeTimeString(currentPos),
                            color = adaptiveSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "-" + makeTimeString(maxOf(0L, duration - currentPos)),
                            color = adaptiveSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (canSkipPrevious) {
                                    playerConnection.player.seekToPrevious()
                                }
                            },
                            enabled = canSkipPrevious,
                            modifier = Modifier
                                .size(64.dp)
                                .alpha(if (!canSkipPrevious) 0.4f else 1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = null,
                                tint = adaptivePrimary,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (playbackState == STATE_ENDED) {
                                    playerConnection.player.seekTo(0, 0)
                                    playerConnection.player.playWhenReady = true
                                } else {
                                    playerConnection.player.togglePlayPause()
                                }
                            },
                            modifier = Modifier.size(88.dp)
                        ) {
                            Icon(
                                imageVector = if (playbackState == STATE_ENDED) Icons.Rounded.Replay else if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = adaptivePrimary
                            )
                        }

                        IconButton(
                            onClick = {
                                if (canSkipNext) {
                                    playerConnection.player.seekToNext()
                                }
                            },
                            enabled = canSkipNext,
                            modifier = Modifier
                                .size(64.dp)
                                .alpha(if (!canSkipNext) 0.4f else 1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = adaptivePrimary,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeMute,
                            contentDescription = null,
                            tint = adaptiveSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    if (isMuted) {
                                        playerConnection.service.playerVolume.value = previousVolume
                                        isMuted = false
                                    } else {
                                        previousVolume = playerVolume
                                        playerConnection.service.playerVolume.value = 0f
                                        isMuted = true
                                    }
                                }
                        )
                        Spacer(modifier = Modifier.width(16.dp))

                        val volumeValue = (if (isMuted) 0f else playerVolume).coerceIn(0f, 1f)
                        val volumeSliderState = remember {
                            SliderState(
                                value = volumeValue,
                                trackRange = 0f..1f
                            )
                        }
                        LaunchedEffect(volumeValue) {
                            if (!volumeSliderState.isDragging && volumeSliderState.value != volumeValue) {
                                volumeSliderState.value = volumeValue
                            }
                        }
                        Slider(
                            state = volumeSliderState,
                            onValueChange = { newValue ->
                                volumeSliderState.value = newValue
                                playerConnection.service.playerVolume.value = newValue
                                if (newValue > 0f) isMuted = false
                            },
                            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                            track = { sliderState ->
                                PlayerSliderTrack(
                                    sliderState = sliderState,
                                    trackHeight = 6.dp,
                                    colors = PlayerSliderColors.getSliderColors(
                                        activeColor = adaptivePrimary.copy(alpha = 0.8f),
                                        playerBackground = playerBackground,
                                        useDarkTheme = isSystemInDarkTheme()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).height(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = adaptiveSecondary,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    playerConnection.service.playerVolume.value = 1f
                                    isMuted = false
                                }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { playerConnection.triggerShuffle() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.shuffle),
                                tint = if (shuffleModeEnabled) adaptivePrimary else adaptiveSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        val isQueueActive = playerState == PlayerInternalState.QUEUE
                        IconButton(
                            onClick = {
                                onPlayerStateChange(if (isQueueActive) PlayerInternalState.COVER else PlayerInternalState.QUEUE)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = stringResource(R.string.queue),
                                tint = if (isQueueActive) adaptivePrimary else adaptiveSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        val isLyricsActive = playerState == PlayerInternalState.LYRICS
                        IconButton(
                            onClick = {
                                onPlayerStateChange(if (isLyricsActive) PlayerInternalState.COVER else PlayerInternalState.LYRICS)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = stringResource(R.string.lyrics_settings_title),
                                tint = if (isLyricsActive) adaptivePrimary else adaptiveSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        if (mediaMetadata != null && !mediaMetadata.isLocal) {
                            IconButton(
                                onClick = {
                                    if (!mediaMetadata.isVideo) {
                                        playerConnection.setVideoEnabled(true)
                                    }
                                    onEnterFullscreenVideo()
                                },
                                modifier = Modifier.testTag(
                                    if (mediaMetadata.isVideo) "player_fullscreen_video_button"
                                    else "player_watch_video_button"
                                )
                            ) {
                                Icon(
                                    imageVector = if (mediaMetadata.isVideo) Icons.Rounded.Fullscreen else Icons.Rounded.OndemandVideo,
                                    contentDescription = stringResource(
                                        if (mediaMetadata.isVideo) R.string.video_fullscreen else R.string.video_watch
                                    ),
                                    tint = if (mediaMetadata.isVideo) adaptivePrimary else adaptiveSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { playerConnection.player.toggleRepeatMode() }
                        ) {
                            Icon(
                                imageVector = when (repeatMode) {
                                    REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne
                                    else -> Icons.Rounded.Repeat
                                },
                                contentDescription = null,
                                tint = if (repeatMode != REPEAT_MODE_OFF) adaptivePrimary else adaptiveSecondary.copy(alpha = 0.6f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerVideoStage(
    playerConnection: com.gumlaybeg.nimbletune.playback.PlayerConnection,
    mediaMetadata: MediaMetadata?,
    coverResolution: CoverResolution,
    isSheetExpandedOrVisible: Boolean,
    hasRenderedVideoFrame: Boolean,
    onEnterFullscreenVideo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val textureView = remember { TextureView(context) }
    val playbackClient by playerConnection.currentPlaybackClient.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val videoSize by playerConnection.videoSize.collectAsState()
    var overlayVisible by remember { mutableStateOf(true) }
    var localSurfaceHasFrame by remember(mediaMetadata?.id, mediaMetadata?.isVideo) { mutableStateOf(false) }
    val effectiveHasVideoFrame = hasRenderedVideoFrame || localSurfaceHasFrame

    LaunchedEffect(overlayVisible, isPlaying) {
        if (overlayVisible && isPlaying) {
            delay(3200L)
            overlayVisible = false
        }
    }

    DisposableEffect(
        playerConnection.player,
        textureView,
        isSheetExpandedOrVisible,
        mediaMetadata?.id,
        mediaMetadata?.isVideo,
    ) {
        var attached = textureView.isAttachedToWindow
        fun syncBinding() {
            if (isSheetExpandedOrVisible && attached && mediaMetadata?.isVideo == true) {
                playerConnection.player.setVideoTextureView(textureView)
                if (!playerConnection.isPlaying.value &&
                    playerConnection.playbackState.value == STATE_READY &&
                    videoSize.width > 0 &&
                    !effectiveHasVideoFrame
                ) {
                    playerConnection.player.seekTo(playerConnection.player.currentPosition)
                }
            } else {
                playerConnection.player.clearVideoTextureView(textureView)
            }
        }
        val surfaceListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {
                syncBinding()
            }

            override fun onSurfaceTextureSizeChanged(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {}

            override fun onSurfaceTextureDestroyed(surface: android.graphics.SurfaceTexture): Boolean {
                localSurfaceHasFrame = false
                return true
            }

            override fun onSurfaceTextureUpdated(surface: android.graphics.SurfaceTexture) {
                if (!localSurfaceHasFrame) {
                    localSurfaceHasFrame = true
                }
            }
        }
        val attachListener = object : android.view.View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: android.view.View) {
                attached = true
                syncBinding()
            }

            override fun onViewDetachedFromWindow(v: android.view.View) {
                attached = false
                playerConnection.player.clearVideoTextureView(textureView)
            }
        }
        textureView.surfaceTextureListener = surfaceListener
        textureView.addOnAttachStateChangeListener(attachListener)
        syncBinding()
        onDispose {
            textureView.removeOnAttachStateChangeListener(attachListener)
            if (textureView.surfaceTextureListener === surfaceListener) {
                textureView.surfaceTextureListener = null
            }
            playerConnection.player.clearVideoTextureView(textureView)
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { overlayVisible = !overlayVisible }
            ),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { textureView },
            modifier = Modifier.fillMaxSize(),
        )
        AnimatedVisibility(
            visible = !effectiveHasVideoFrame || mediaMetadata?.isVideo != true,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            AsyncImage(
                model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                contentDescription = mediaMetadata?.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        if (playbackState == STATE_BUFFERING && !effectiveHasVideoFrame) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp),
            )
        }

        AnimatedVisibility(
            visible = overlayVisible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    playbackClient?.videoQualityLabel?.let { quality ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = quality,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    } ?: Spacer(modifier = Modifier.width(1.dp))

                    val audioOnlyInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { playerConnection.setVideoEnabled(false) },
                        interactionSource = audioOnlyInteraction,
                        color = Color.Transparent,
                        shape = CircleShape,
                        modifier = Modifier
                            .interactiveGlassSurface(
                                shape = CircleShape,
                                interactionSource = audioOnlyInteraction,
                                surfaceTint = Color.Black.copy(alpha = 0.45f),
                                fallbackColor = Color.Black.copy(alpha = 0.65f),
                            )
                            .testTag("video_stage_audio_only_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = stringResource(R.string.video_audio_only),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.video_audio_only),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                val stagePlayInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        if (playbackState == STATE_ENDED) {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        } else {
                            playerConnection.player.togglePlayPause()
                        }
                    },
                    interactionSource = stagePlayInteraction,
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(52.dp)
                        .interactiveGlassSurface(
                            shape = CircleShape,
                            interactionSource = stagePlayInteraction,
                            surfaceTint = Color.Black.copy(alpha = 0.45f),
                            fallbackColor = Color.Black.copy(alpha = 0.62f),
                        )
                        .testTag("video_stage_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = when {
                                playbackState == STATE_ENDED -> Icons.Rounded.Replay
                                isPlaying -> Icons.Rounded.Pause
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (isPlaying) stringResource(R.string.video_pause) else stringResource(R.string.play),
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }

        val stageFsInteraction = remember { MutableInteractionSource() }
        Surface(
            onClick = onEnterFullscreenVideo,
            interactionSource = stageFsInteraction,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .minimumInteractiveComponentSize()
                .interactiveGlassSurface(
                    shape = CircleShape,
                    interactionSource = stageFsInteraction,
                    surfaceTint = Color.Black.copy(alpha = 0.45f),
                    fallbackColor = Color.Black.copy(alpha = 0.62f),
                )
                .testTag("video_fullscreen_button"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = stringResource(R.string.video_fullscreen),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}