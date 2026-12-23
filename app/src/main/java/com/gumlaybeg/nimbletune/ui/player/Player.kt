@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)

package com.gumlaybeg.nimbletune.ui.player

import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.os.PowerManager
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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_BUFFERING
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_READY
import androidx.media3.common.VideoSize
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.DarkModeKey
import com.gumlaybeg.nimbletune.constants.PlayerBackgroundStyleKey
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
import com.gumlaybeg.nimbletune.ui.fresnel.ContinuousRoundedRectangle
import com.gumlaybeg.nimbletune.ui.fresnel.IosTypography
import com.gumlaybeg.nimbletune.ui.fresnel.fresnelInteractiveSurface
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
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    glowBoost: Boolean = false,
) {
    val activeColors = if (colors.size >= 2) colors else listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        Color(0xFF1A1A2E),
    )

    val progress = if (animate) {
        val infiniteTransition = rememberInfiniteTransition(label = "LiveMeshTransition")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        glowBoost && isPlaying -> 12000
                        isPlaying -> 18000
                        else -> 32000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "meshProgress"
        )
        animated
    } else {
        0.18f
    }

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
    val r1 = osc(0.75f, if (glowBoost) 1.55f else 1.40f, 0.15f, 1.0f)

    val o2x = osc(0.95f, 0.10f, 0.25f, 0.8f)
    val o2y = osc(0.40f, 0.95f, 0.30f, 0.8f)
    val r2 = osc(0.65f, if (glowBoost) 1.45f else 1.30f, 0.22f, 1.0f)

    val o3x = osc(0.15f, 0.85f, 0.45f, 1.2f)
    val o3y = osc(0.75f, 0.25f, 0.50f, 1.2f)
    val r3 = osc(0.70f, if (glowBoost) 1.50f else 1.35f, 0.40f, 1.0f)

    val o4x = osc(0.35f, 0.65f, 0.65f, 0.9f)
    val o4y = osc(0.10f, 0.90f, 0.70f, 0.9f)
    val r4 = osc(0.85f, 1.55f, 0.60f, 1.0f)

    val baseTone = lerp(Color(0xFF0A0A0E), activeColors.last(), if (glowBoost) 0.34f else 0.26f)
    val a1 = if (glowBoost) 0.95f else 0.88f
    val a2 = if (glowBoost) 0.90f else 0.82f
    val a3 = if (glowBoost) 0.84f else 0.78f
    val a4 = if (glowBoost) 0.78f else 0.72f

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height

                val b1 = Brush.radialGradient(
                    listOf(c1.copy(alpha = a1), c1.copy(alpha = a1 * 0.45f), Color.Transparent),
                    Offset(w * o1x, h * o1y),
                    (w * r1).coerceAtLeast(1f)
                )
                val b2 = Brush.radialGradient(
                    listOf(c2.copy(alpha = a2), c2.copy(alpha = a2 * 0.42f), Color.Transparent),
                    Offset(w * o2x, h * o2y),
                    (w * r2).coerceAtLeast(1f)
                )
                val b3 = Brush.radialGradient(
                    listOf(c3.copy(alpha = a3), c3.copy(alpha = a3 * 0.38f), Color.Transparent),
                    Offset(w * o3x, h * o3y),
                    (w * r3).coerceAtLeast(1f)
                )
                val b4 = Brush.radialGradient(
                    listOf(c4.copy(alpha = a4), c4.copy(alpha = a4 * 0.32f), Color.Transparent),
                    Offset(w * o4x, h * o4y),
                    (w * r4).coerceAtLeast(1f)
                )

                onDrawBehind {
                    drawRect(baseTone)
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
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    showCollapsedContent: Boolean = true,
    isFullscreenVideo: Boolean = false,
    onEnterFullscreenVideo: () -> Unit = {},
) {
    val context = LocalContext.current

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

    var playerState by rememberSaveable { mutableStateOf(PlayerInternalState.COVER) }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }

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
    val coverResolution = CoverResolution.RES_1080

    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    var gradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    val currentMediaMetadata = mediaMetadata
    LaunchedEffect(currentMediaMetadata?.id, currentMediaMetadata?.thumbnailUrl, currentMediaMetadata?.localPath) {
        withContext(Dispatchers.IO) {
            runCatching {
                if (currentMediaMetadata?.isLocal == true) {
                    imageCache.getLocalThumbnail(currentMediaMetadata.localPath)?.extractGradientColors()?.let {
                        gradientColors = it
                    }
                } else {
                    val url = currentMediaMetadata?.thumbnailUrl?.resize(544, 544) ?: currentMediaMetadata?.thumbnailUrl
                    if (!url.isNullOrBlank()) {
                        val result = (context.imageLoader.execute(
                            ImageRequest.Builder(context)
                                .data(url)
                                .size(256)
                                .allowHardware(false)
                                .build()
                        ).drawable as? BitmapDrawable)?.bitmap?.extractGradientColors()
                        result?.let { gradientColors = it }
                    }
                }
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
                    duration = duration,
                    onExpand = { state.expandSoft() },
                    onDismiss = {
                        playerConnection.player.stop()
                        playerConnection.player.clearMediaItems()
                        playerConnection.service.deInitQueue()
                        state.dismiss()
                    },
                    onPullDelta = { dy -> state.dispatchRawDelta(dy) },
                    onPullEnd = { velocity -> state.performFling(velocity, null) },
                )
            }
        }
    ) {
        AnimatedVisibility(
            visible = state.value > state.collapsedBound,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200))
        ) {
            when (playerBackground) {
                PlayerBackgroundStyle.IMMERSIVE_ARTWORK -> {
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
                }
                PlayerBackgroundStyle.LIVE_MESH -> {
                    LiveMeshBackground(
                        colors = gradientColors,
                        isPlaying = isPlaying,
                        animate = !powerManager.isPowerSaveMode,
                        glowBoost = false,
                    )
                }
                PlayerBackgroundStyle.GLOW_ANIMATED -> {
                    LiveMeshBackground(
                        colors = gradientColors,
                        isPlaying = isPlaying,
                        animate = !powerManager.isPowerSaveMode,
                        glowBoost = true,
                    )
                }
                PlayerBackgroundStyle.BLUR -> {
                    val blurMeta = mediaMetadata
                    val blurModel = remember(blurMeta?.thumbnailUrl) {
                        blurMeta?.thumbnailUrl?.resize(544, 544) ?: blurMeta?.thumbnailUrl
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (blurMeta?.isLocal == true) {
                            AsyncImageLocal(
                                image = { imageCache.getLocalThumbnail(blurMeta.localPath) },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.25f
                                        scaleY = 1.25f
                                    }
                                    .blur(90.dp)
                            )
                        } else {
                            AsyncImage(
                                model = blurModel,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.25f
                                        scaleY = 1.25f
                                    }
                                    .blur(90.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.22f),
                                        0.55f to Color.Black.copy(alpha = 0.28f),
                                        1f to Color.Black.copy(alpha = 0.42f),
                                    )
                                )
                        )
                    }
                }
                PlayerBackgroundStyle.GRADIENT -> {
                    val fallbackGradient = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.tertiary,
                    )
                    val stops = if (gradientColors.size >= 2) gradientColors else fallbackGradient
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(stops))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.16f))
                    )
                }
                PlayerBackgroundStyle.DEFAULT -> Unit
            }
        }

        val resolvedMetadata = currentSong?.toMediaMetadata()?.copy(
            isVideo = mediaMetadata?.isVideo == true
        ) ?: mediaMetadata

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
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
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
    val playbackClient by playerConnection.currentPlaybackClient.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val videoIsBuffering by playerConnection.videoIsBuffering.collectAsState()
    val engineQuality by com.gumlaybeg.nimbletune.playback.MusicVideoEngine.quality.collectAsState()
    var overlayVisible by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showDelayedSpinner by remember { mutableStateOf(false) }
    var localSurfaceHasFrame by remember(mediaMetadata?.id, mediaMetadata?.isVideo) { mutableStateOf(false) }
    val effectiveHasVideoFrame = hasRenderedVideoFrame || localSurfaceHasFrame
    val videoId = mediaMetadata?.id

    LaunchedEffect(overlayVisible, isPlaying) {
        if (overlayVisible && isPlaying) {
            delay(2800L)
            overlayVisible = false
        }
    }

    // Avoid flashing a blocking spinner during sub-300ms startup/seek transitions
    val rawBuffering = (playbackState == STATE_BUFFERING || videoIsBuffering) &&
        !effectiveHasVideoFrame &&
        playbackClient?.videoQualityLabel != "Audio fallback"
    LaunchedEffect(rawBuffering, videoId) {
        if (rawBuffering) {
            delay(280L)
            showDelayedSpinner = true
        } else {
            showDelayedSpinner = false
        }
    }

    val iosDarkGlass = Color(0xFF1C1C1E).copy(alpha = 0.72f)
    val iosBorder = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f))

    Box(
        modifier = modifier
            .background(Color(0xFF0A0A0C))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { overlayVisible = !overlayVisible }
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = !effectiveHasVideoFrame || mediaMetadata?.isVideo != true,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.fillMaxSize(),
        ) {
            AsyncImage(
                model = mediaMetadata?.thumbnailUrl?.resize(coverResolution.size, coverResolution.size),
                contentDescription = mediaMetadata?.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        if (isSheetExpandedOrVisible && mediaMetadata?.isVideo == true && !videoId.isNullOrBlank()) {
            MusicVideoSurface(
                videoId = videoId,
                fit = false,
                priority = 1,
                onRenderedChanged = { localSurfaceHasFrame = it },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle iOS frosted loading badge (only shown if buffering takes >280ms)
        AnimatedVisibility(
            visible = showDelayedSpinner && !overlayVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = CircleShape,
                color = iosDarkGlass,
                border = iosBorder,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Auto-hiding Apple Music / iOS in-card video HUD
        AnimatedVisibility(
            visible = overlayVisible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.48f),
                            0.4f to Color.Black.copy(alpha = 0.14f),
                            1f to Color.Black.copy(alpha = 0.42f),
                        )
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Apple Music Song / Video segmented glass pill
                    Surface(
                        color = iosDarkGlass,
                        border = iosBorder,
                        shape = CircleShape,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { playerConnection.setVideoEnabled(false) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("video_stage_audio_only_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.video_mode_song),
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = IosTypography.caption1.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.video_mode_video),
                                    color = Color.White,
                                    style = IosTypography.caption1.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }

                    // Crisp quality badge button
                    val badgeLabel = playbackClient?.videoQualityLabel
                        ?.substringBefore(" · ")
                        ?.takeIf { it.isNotBlank() && it != "Audio fallback" }
                        ?: engineQuality.activeHeight?.let { "${it}p" }
                        ?: stringResource(R.string.video_quality_auto)

                    Surface(
                        onClick = {
                            if (playbackClient?.videoQualityLabel != "Audio fallback") {
                                showQualitySheet = true
                            }
                        },
                        color = iosDarkGlass,
                        border = iosBorder,
                        shape = ContinuousRoundedRectangle(9.dp),
                    ) {
                        Text(
                            text = badgeLabel,
                            color = Color.White,
                            style = IosTypography.caption2.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }

                // Centered Apple Music play/pause frosted pill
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
                    color = iosDarkGlass,
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .fresnelInteractiveSurface(
                            shape = CircleShape,
                            interactionSource = stagePlayInteraction,
                            surfaceTint = iosDarkGlass,
                            fallbackColor = iosDarkGlass,
                        )
                        .testTag("video_stage_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (rawBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Icon(
                                painter = painterResource(
                                    when {
                                        playbackState == STATE_ENDED -> R.drawable.solar_replay
                                        isPlaying -> R.drawable.solar_pause
                                        else -> R.drawable.solar_play
                                    }
                                ),
                                contentDescription = if (isPlaying) stringResource(R.string.video_pause) else stringResource(R.string.play),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
        }

        // Subtle fullscreen trigger at bottom-end (fades gently when HUD is hidden)
        val stageFsInteraction = remember { MutableInteractionSource() }
        val fsAlpha by animateFloatAsState(
            targetValue = if (overlayVisible) 1f else 0.72f,
            animationSpec = tween(220),
            label = "stageFullscreenAlpha",
        )
        Surface(
            onClick = onEnterFullscreenVideo,
            interactionSource = stageFsInteraction,
            shape = CircleShape,
            color = iosDarkGlass,
            border = iosBorder,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .graphicsLayer { alpha = fsAlpha }
                .size(34.dp)
                .testTag("video_fullscreen_button"),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(R.drawable.solar_fullscreen),
                    contentDescription = stringResource(R.string.video_fullscreen),
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }

    if (showQualitySheet) {
        MusicVideoQualitySheet(onDismiss = { showQualitySheet = false })
    }
}