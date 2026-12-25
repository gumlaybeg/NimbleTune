package com.gumlaybeg.nimbletune.ui.component

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.PixelCopy
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.delay

val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }
val LocalGlassPerformance = staticCompositionLocalOf { false }
val LocalReduceAnimation = staticCompositionLocalOf { false }
val LocalReduceDynamicBlur = staticCompositionLocalOf { false }
val LocalClassicItemsDesign = staticCompositionLocalOf { false }

val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { error("No AppBackdrop provided") }
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

internal val GlassSpring: AnimationSpec<Float> = spring(
    dampingRatio = 0.65f,
    stiffness = 400f,
)

fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 8f
private const val LENS_HEIGHT = 0.5f
private const val LENS_AMOUNT = 0.5f
private const val LENS_MAX_DP = 48f
private const val SURFACE_OPACITY = 0.4f

private const val FROST_BLUR_RADIUS_DP = 16f

internal val GLASS_EDGE_WIDTH = 0.5.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)
private const val DARK_INDICATOR_OPACITY = 0.14f

/**
 * Tracks whether the currently visible screen behind the floating Liquid Glass nav bar /
 * miniplayer uses a dark adaptive backdrop (for example, a dark album page when the user's
 * app theme is Light), so glass tint and text contrast flip cleanly to light-on-dark.
 */
object AmbientGlassBackdrop {
    private val darkBackdropStack = mutableListOf<Any>()
    var isDarkOverride by mutableStateOf<Boolean?>(null)
        private set

    fun setDark(owner: Any, isDark: Boolean) {
        darkBackdropStack.remove(owner)
        if (isDark) {
            darkBackdropStack.add(owner)
        }
        isDarkOverride = if (darkBackdropStack.isNotEmpty()) true else null
    }

    fun clear(owner: Any) {
        darkBackdropStack.remove(owner)
        isDarkOverride = if (darkBackdropStack.isNotEmpty()) true else null
    }
}

@Composable
fun isGlassOverDarkBackdrop(): Boolean =
    AmbientGlassBackdrop.isDarkOverride ?: (MaterialTheme.colorScheme.surface.luminance() <= 0.5f)

fun isLowEndDevice(context: Context): Boolean {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    return (am?.isLowRamDevice == true) || Runtime.getRuntime().availableProcessors() <= 4
}

@Composable
fun glassContentColor(): Color =
    if (isGlassOverDarkBackdrop()) Color.White else Color.Black

internal fun findHostActivity(context: Context): Activity? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

data class AdaptiveMiniPlayerGlassStyle(
    val contentColor: Color,
    val surfaceTint: Color?,
    val isDarkGlass: Boolean,
)

/**
 * Samples the actual pixels immediately behind/above a floating Liquid Glass miniplayer pill
 * and smoothly crossfades its tint and foreground content between light and dark.
 * Active only when Liquid Glass is enabled.
 */
@Composable
fun rememberAdaptiveMiniPlayerGlassStyle(
    pillBoundsInWindow: Rect?,
    enabled: Boolean = true,
): AdaptiveMiniPlayerGlassStyle {
    val useGlass = enabled && LocalLiquidGlassEnabled.current && isGlassSupported() && !LocalReduceDynamicBlur.current
    val fallbackIsDark = isGlassOverDarkBackdrop()
    if (!useGlass) {
        return AdaptiveMiniPlayerGlassStyle(
            contentColor = if (fallbackIsDark) Color.White else Color.Black,
            surfaceTint = null,
            isDarkGlass = fallbackIsDark,
        )
    }

    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lowEndDevice = remember(context) { isLowEndDevice(context) }
    val glassPerformance = LocalGlassPerformance.current || lowEndDevice

    var sampledIsDark by remember { mutableStateOf<Boolean?>(null) }
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val canSamplePixels = !glassPerformance && isResumed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    LaunchedEffect(canSamplePixels, pillBoundsInWindow != null, view) {
        if (!canSamplePixels) {
            sampledIsDark = null
            return@LaunchedEffect
        }
        val window = findHostActivity(context)?.window ?: return@LaunchedEffect
        val sampleWidth = 24
        val sampleHeight = 4
        val bitmap = Bitmap.createBitmap(sampleWidth, sampleHeight, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(sampleWidth * sampleHeight)
        val lumaSamples = DoubleArray(sampleWidth * sampleHeight)
        val thread = HandlerThread("GlassLumaSampler").apply { start() }
        val handler = Handler(thread.looper)
        var alive = true

        try {
            while (alive) {
                val bounds = pillBoundsInWindow
                if (bounds != null && !bounds.isEmpty && view.isAttachedToWindow && view.width > 0 && view.height > 0) {
                    val left = bounds.left.toInt().coerceIn(0, (view.width - 2).coerceAtLeast(0))
                    val right = bounds.right.toInt().coerceIn(left + 1, view.width)
                    // Sample a strip just above the pill (and fallback slightly lower near bottom edges)
                    // and use median luminance so dark text glyphs on a light page never flip the pill dark.
                    val stripBottom = (bounds.top.toInt() - 4).coerceIn(4, view.height)
                    val stripTop = (stripBottom - 20).coerceIn(0, stripBottom - 1)
                    val sampleRect = AndroidRect(left, stripTop, right, stripBottom)

                    runCatching {
                        PixelCopy.request(
                            window,
                            sampleRect,
                            bitmap,
                            { result ->
                                if (alive && result == PixelCopy.SUCCESS && !bitmap.isRecycled) {
                                    bitmap.getPixels(pixels, 0, sampleWidth, 0, 0, sampleWidth, sampleHeight)
                                    var count = 0
                                    for (px in pixels) {
                                        val a = (px ushr 24) and 0xFF
                                        if (a < 16) continue
                                        val r = ((px ushr 16) and 0xFF) / 255.0
                                        val g = ((px ushr 8) and 0xFF) / 255.0
                                        val b = (px and 0xFF) / 255.0
                                        lumaSamples[count++] = 0.2126 * r + 0.7152 * g + 0.0722 * b
                                    }
                                    if (count > 0) {
                                        java.util.Arrays.sort(lumaSamples, 0, count)
                                        // 70th-percentile luminance reflects the true page background instead of dark glyphs.
                                        val bgLum = lumaSamples[((count - 1) * 0.70).toInt().coerceIn(0, count - 1)]
                                        view.post {
                                            if (!alive) return@post
                                            val currentDark = sampledIsDark ?: fallbackIsDark
                                            // Hysteresis prevents rapid flipping near mid-gray surfaces.
                                            val nextDark = when {
                                                currentDark && bgLum > 0.52 -> false
                                                !currentDark && bgLum < 0.36 -> true
                                                else -> currentDark
                                            }
                                            if (sampledIsDark != nextDark) {
                                                sampledIsDark = nextDark
                                            }
                                        }
                                    }
                                }
                            },
                            handler,
                        )
                    }
                }
                delay(320L)
            }
        } finally {
            alive = false
            thread.quitSafely()
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    val targetIsDark = when {
        AmbientGlassBackdrop.isDarkOverride == true -> true
        sampledIsDark != null -> sampledIsDark == true
        else -> fallbackIsDark
    }

    val darkFraction by animateFloatAsState(
        targetValue = if (targetIsDark) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "adaptiveMiniPlayerGlassFade",
    )

    // Higher opacity ensures the frosted pill never collapses into unreadable mid-gray.
    val lightTint = Color(0xFFFAFAFC).copy(alpha = 0.78f)
    val darkTint = Color(0xFF141418).copy(alpha = 0.74f)
    val resolvedTint = lerp(lightTint, darkTint, darkFraction)
    val resolvedContent = lerp(Color.Black, Color.White, darkFraction)
    return AdaptiveMiniPlayerGlassStyle(
        contentColor = resolvedContent,
        surfaceTint = resolvedTint,
        isDarkGlass = targetIsDark,
    )
}

@Composable
fun glassIndicatorColor(): Color {
    val isDark = isGlassOverDarkBackdrop()
    return if (!LocalLiquidGlassEnabled.current) {
        if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    } else if (isDark) {
        Color.White.copy(alpha = DARK_INDICATOR_OPACITY)
    } else {
        Color.White.copy(alpha = 0.55f)
    }
}

/**
 * Applies the Liquid Glass interactive lift & asymmetric X/Y squash-and-stretch physics
 * (matching the GlassSelectionPill spring feel): lifts & expands on touch-down, squashes briskly on release.
 */
fun Modifier.glassLiftSquash(
    interactionSource: InteractionSource,
    selected: Boolean = false,
    enabled: Boolean = true,
    liftScale: Float = 1.055f,
    pressScale: Float = 0.945f,
    squashStrength: Float = 0.055f,
): Modifier = composed {
    if (!enabled || LocalReduceAnimation.current) return@composed this

    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val density = LocalDensity.current

    var wasPressed by remember { mutableStateOf(false) }
    var releasePulse by remember { mutableIntStateOf(0) }
    var initializedSelection by remember { mutableIntStateOf(if (selected) 1 else 0) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            wasPressed = true
            releasePulse = 0
        } else if (wasPressed) {
            wasPressed = false
            releasePulse = 1
            delay(105L)
            releasePulse = 0
        }
    }

    LaunchedEffect(selected) {
        val targetState = if (selected) 1 else 0
        if (initializedSelection != targetState) {
            initializedSelection = targetState
            if (!isPressed) {
                releasePulse = 2
                delay(120L)
                releasePulse = 0
            }
        }
    }

    val effectiveLift = liftScale.coerceAtLeast(1.022f)
    val squashDip = pressScale.coerceIn(0.88f, 0.975f)
    val restLift = (1f + effectiveLift) * 0.5f

    val targetScaleX = when {
        isPressed -> (effectiveLift + squashStrength * 0.25f).coerceAtMost(1.12f)
        releasePulse == 1 -> (1f + squashStrength * 0.9f).coerceAtMost(1.10f)
        releasePulse == 2 -> effectiveLift
        isHovered -> restLift
        else -> 1f
    }
    val targetScaleY = when {
        isPressed -> effectiveLift
        releasePulse == 1 -> (squashDip - squashStrength * 0.35f).coerceAtLeast(0.86f)
        releasePulse == 2 -> (1f - squashStrength * 0.45f).coerceAtLeast(0.90f)
        isHovered -> restLift
        else -> 1f
    }
    val targetLiftYPx = with(density) {
        when {
            isPressed -> (-2.5).dp.toPx()
            isHovered -> (-1.0).dp.toPx()
            releasePulse == 1 -> 0.5.dp.toPx()
            else -> 0f
        }
    }

    val scaleX by animateFloatAsState(
        targetValue = targetScaleX,
        animationSpec = spring(
            dampingRatio = 0.52f,
            stiffness = 280f,
        ),
        label = "glassLiftSquashX",
    )
    val scaleY by animateFloatAsState(
        targetValue = targetScaleY,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = 320f,
        ),
        label = "glassLiftSquashY",
    )
    val translationY by animateFloatAsState(
        targetValue = targetLiftYPx,
        animationSpec = spring(
            dampingRatio = 0.60f,
            stiffness = 300f,
        ),
        label = "glassLiftTranslateY",
    )

    graphicsLayer {
        this.scaleX = scaleX
        this.scaleY = scaleY
        this.translationY = translationY
    }
}

/**
 * Passive-pass pointer observer applying the same Liquid Glass lift & asymmetric X/Y squash physics
 * when click handling is supplied externally on a caller's Modifier.
 */
fun Modifier.pointerGlassLiftSquash(
    selected: Boolean = false,
    enabled: Boolean = true,
    liftScale: Float = 1.048f,
    pressScale: Float = 0.955f,
    squashStrength: Float = 0.048f,
): Modifier = composed {
    // keep lift & squash physics even when liquid glass is off unless the user reduced animations
    if (!enabled || LocalReduceAnimation.current) {
        return@composed this
    }

    val density = LocalDensity.current
    var isPressed by remember { mutableStateOf(false) }
    var releasePulse by remember { mutableIntStateOf(0) }
    var initializedSelection by remember { mutableIntStateOf(if (selected) 1 else 0) }
    LaunchedEffect(selected) {
        val target = if (selected) 1 else 0
        if (initializedSelection != target) {
            initializedSelection = target
            if (!isPressed) {
                releasePulse = 1
                delay(115L)
                releasePulse = 0
            }
        }
    }
    LaunchedEffect(isPressed) {
        if (!isPressed && releasePulse == 2) {
            delay(100L)
            releasePulse = 0
        }
    }

    val effectiveLift = liftScale.coerceAtLeast(1.018f)
    val squashDip = pressScale.coerceIn(0.89f, 0.98f)

    val targetScaleX = when {
        isPressed -> (effectiveLift + squashStrength * 0.22f).coerceAtMost(1.10f)
        releasePulse == 2 -> (1f + squashStrength * 0.85f).coerceAtMost(1.09f)
        releasePulse == 1 -> effectiveLift
        else -> 1f
    }
    val targetScaleY = when {
        isPressed -> effectiveLift
        releasePulse == 2 -> (squashDip - squashStrength * 0.30f).coerceAtLeast(0.87f)
        releasePulse == 1 -> (1f - squashStrength * 0.45f).coerceAtLeast(0.91f)
        else -> 1f
    }
    val targetLiftYPx = with(density) {
        when {
            isPressed -> (-2.0).dp.toPx()
            releasePulse == 2 -> 0.5.dp.toPx()
            else -> 0f
        }
    }

    val scaleX by animateFloatAsState(
        targetValue = targetScaleX,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 280f),
        label = "pointerLiftSquashX",
    )
    val scaleY by animateFloatAsState(
        targetValue = targetScaleY,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 320f),
        label = "pointerLiftSquashY",
    )
    val translationY by animateFloatAsState(
        targetValue = targetLiftYPx,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 300f),
        label = "pointerLiftTranslateY",
    )

    pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            isPressed = true
            releasePulse = 0
            var cancelledByMove = false
            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val activeChange = event.changes.firstOrNull { it.id == down.id }
                if (activeChange == null || !activeChange.pressed) {
                    break
                }
                if ((activeChange.position - down.position).getDistance() > touchSlop) {
                    cancelledByMove = true
                    break
                }
            }
            if (!cancelledByMove) {
                releasePulse = 2
            }
            isPressed = false
        }
    }.graphicsLayer {
        this.scaleX = scaleX
        this.scaleY = scaleY
        this.translationY = translationY
    }
}

@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val glassTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }

    return clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = SURFACE_OPACITY) else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                Modifier.drawBackdrop(
                    backdrop = NoOpBackdrop,
                    shape = { shape },
                    effects = {},
                    highlight = { Highlight.Default },
                    shadow = { null },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

/**
 * Safe Liquid Glass surface for elements living *inside* the Scaffold (avoiding LocalAppBackdrop
 * self-capture loops). Uses real refraction when an explicit underneath [backdropOverride] is passed,
 * or translucent glass + specular top sheen + Kyant highlight rim otherwise.
 */
@Composable
fun Modifier.interactiveGlassSurface(
    shape: CornerBasedShape,
    interactionSource: InteractionSource? = null,
    selected: Boolean = false,
    surfaceTint: Color? = null,
    fallbackColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    backdropOverride: Backdrop? = null,
    liftScale: Float = 1.035f,
    pressScale: Float = 0.945f,
    squashStrength: Float = 0.055f,
): Modifier {
    val liftModifier = if (interactionSource != null) {
        Modifier.glassLiftSquash(
            interactionSource = interactionSource,
            selected = selected,
            enabled = true,
            liftScale = liftScale,
            pressScale = pressScale,
            squashStrength = squashStrength,
        )
    } else {
        Modifier
    }

    if (surfaceTint == Color.Transparent) {
        return then(liftModifier)
    }

    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    if (!useGlass || (surfaceTint != null && surfaceTint.alpha >= 0.85f)) {
        return then(liftModifier)
            .clip(shape)
            .background(surfaceTint ?: fallbackColor, shape)
    }

    if (backdropOverride != null && !LocalReduceDynamicBlur.current) {
        return then(liftModifier).liquidGlass(
            shape = shape,
            surfaceTint = surfaceTint,
            backdropOverride = backdropOverride,
        )
    }

    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val baseTint = surfaceTint ?: if (isLight) {
        Color(0xFFFAFAFA).copy(alpha = if (selected) 0.76f else 0.56f)
    } else {
        Color(0xFF1A1A1E).copy(alpha = if (selected) 0.72f else 0.48f)
    }
    val sheenBrush = Brush.verticalGradient(
        colors = if (isLight) {
            listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
        }
    )
    val rimColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    } else if (isLight) {
        Color.White.copy(alpha = 0.45f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }

    return then(liftModifier)
        .clip(shape)
        .background(baseTint, shape)
        .background(sheenBrush, shape)
        .drawBackdrop(
            backdrop = NoOpBackdrop,
            shape = { shape },
            effects = {},
            highlight = { Highlight.Default },
            shadow = { null },
        )
        .border(GLASS_EDGE_WIDTH, rimColor, shape)
}

@Composable
fun glassContainerColor(
    fallbackColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
): Color = if (LocalLiquidGlassEnabled.current && isGlassSupported()) {
    Color.Transparent
} else {
    fallbackColor
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassTopAppBarColors(
    fallbackColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    scrolledFallbackColor: Color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
): TopAppBarColors {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    return TopAppBarDefaults.topAppBarColors(
        containerColor = if (useGlass) Color.Transparent else fallbackColor,
        scrolledContainerColor = if (useGlass) Color.Transparent else scrolledFallbackColor,
    )
}

@Composable
fun Modifier.glassTopBarSurface(backdrop: Backdrop?): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    return interactiveGlassSurface(
        shape = RoundedCornerShape(0.dp),
        backdropOverride = backdrop,
    )
}

@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    return then(
        Modifier.drawBackdrop(
            backdrop = NoOpBackdrop,
            shape = { shape },
            effects = {},
            highlight = { Highlight.Default },
            shadow = { null },
        ),
    )
}

@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    backdropOverride: Backdrop? = null,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val isDarkGlass = isGlassOverDarkBackdrop()
    val themeTint = if (isDarkGlass) {
        Color(0xFF121216)
    } else {
        Color(0xFFFAFAFA)
    }
    if (!useGlass) {
        return clip(shape)
            .background(
                surfaceTint ?: if (isDarkGlass) Color(0xFF1C1C22).copy(alpha = 0.94f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape
            )
            .border(
                GLASS_EDGE_WIDTH,
                if (isDarkGlass) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                shape
            )
    }
    val reduceDynamicBlur = LocalReduceDynamicBlur.current
    if (reduceDynamicBlur) {
        return clip(shape)
            .background(
                surfaceTint ?: if (isDarkGlass) Color(0xFF16161B).copy(alpha = 0.92f) else MaterialTheme.colorScheme.surface,
                shape
            )
            .border(GLASS_EDGE_WIDTH, if (isDarkGlass) Color.White.copy(alpha = 0.14f) else GLASS_EDGE_COLOR, shape)
    }
    val context = LocalContext.current
    val lowEndDevice = remember(context) { isLowEndDevice(context) }
    val glassPerformance = LocalGlassPerformance.current || lowEndDevice
    val backdrop = backdropOverride ?: LocalAppBackdrop.current
    val exportedBackdrop = if (backdropOverride == null) LocalGlassExport.current else null
    val density = LocalDensity.current
    val blurRadiusDp = if (glassPerformance) FROST_BLUR_RADIUS_DP else BLUR_RADIUS_DP
    val blurPx = with(density) { blurRadiusDp.dp.toPx() }
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() }
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() }
    val effectiveAlpha = if (isDarkGlass) 0.56f else 0.62f
    val surfaceTintColor = surfaceTint ?: themeTint.copy(alpha = effectiveAlpha)
    val currentSurfaceTint by rememberUpdatedState(surfaceTintColor)

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1f + 0.5f * VIBRANCY)
            blur(blurPx)
            if (!glassPerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = true,
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = {
            drawRect(color = currentSurfaceTint, size = size)
        },
        exportedBackdrop = exportedBackdrop,
    )
}

internal object NoOpBackdrop : Backdrop {
    override val isCoordinatesDependent: Boolean = false

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) = Unit
}