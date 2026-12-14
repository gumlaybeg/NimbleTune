package com.gumlaybeg.nimbletune.ui.glasmio

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max

@Stable
class GlasmioSheetController internal constructor(
    private val scope: CoroutineScope,
    private val onDismissFinished: () -> Unit,
) {
    internal val revealProgress = Animatable(0f)
    internal var dragOffsetPx by mutableFloatStateOf(0f)
    internal var isDismissing by mutableStateOf(false)

    fun dismiss() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            runCatching {
                revealProgress.animateTo(0f, GlasmioSprings.SheetDismiss)
            }
            onDismissFinished()
        }
    }
}

/**
 * Self-contained Glasmio Modal Bottom Sheet rendered inside an unconstrained full-screen edge-to-edge Dialog.
 * Eliminates Material3 1.5.0-rc01 ModalBottomSheet surface clipping/cut-off defects across API 26–36.
 */
@Composable
fun GlasmioModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape: CornerBasedShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    showDragHandle: Boolean = true,
    dragHandle: (@Composable () -> Unit)? = null,
    maxHeightFraction: Float = 0.92f,
    fillMaxHeight: Boolean = false,
    dismissOnClickOutside: Boolean = true,
    enableDragToDismiss: Boolean = true,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val controller = remember(onDismissRequest) {
        GlasmioSheetController(scope = scope, onDismissFinished = onDismissRequest)
    }

    LaunchedEffect(controller) {
        controller.revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = if (appearance.reduceMotion) androidx.compose.animation.core.snap() else GlasmioSprings.SheetReveal,
        )
    }

    Dialog(
        onDismissRequest = { controller.dismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        val view = LocalView.current
        val isLight = containerColor.luminance() > 0.5f

        DisposableEffect(view, isLight) {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.let { w ->
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                WindowCompat.setDecorFitsSystemWindows(w, false)
                WindowCompat.getInsetsController(w, w.decorView).apply {
                    isAppearanceLightNavigationBars = isLight
                }
            }
            onDispose { }
        }

        BackHandler {
            controller.dismiss()
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val density = LocalDensity.current
            val screenHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val maxSheetHeight = maxHeight * maxHeightFraction.coerceIn(0.4f, 0.98f)
            var sheetHeightPx by remember { mutableFloatStateOf(screenHeightPx * 0.5f) }

            val progress = controller.revealProgress.value.coerceIn(0f, 1f)
            val dragFrac = if (sheetHeightPx > 0f) (controller.dragOffsetPx / sheetHeightPx).coerceIn(0f, 1f) else 0f
            val scrimAlpha = (0.44f * progress * (1f - dragFrac)).coerceIn(0f, 0.48f)

            // Scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .then(
                        if (dismissOnClickOutside) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { controller.dismiss() },
                            )
                        } else {
                            Modifier
                        }
                    )
            )

            // Nested scroll bridge so scrolling down while already at top pulls the sheet down smoothly
            val nestedScrollConnection = remember(enableDragToDismiss) {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset {
                        if (!enableDragToDismiss || source != NestedScrollSource.UserInput) return Offset.Zero
                        if (available.y > 0f) {
                            controller.dragOffsetPx = (controller.dragOffsetPx + available.y).coerceAtLeast(0f)
                            return Offset(0f, available.y)
                        }
                        if (controller.dragOffsetPx > 0f && available.y < 0f) {
                            val next = (controller.dragOffsetPx + available.y).coerceAtLeast(0f)
                            val used = next - controller.dragOffsetPx
                            controller.dragOffsetPx = next
                            return Offset(0f, used)
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        if (!enableDragToDismiss || controller.dragOffsetPx <= 0f) return Velocity.Zero
                        val dismissThreshold = minOf(sheetHeightPx * 0.28f, with(density) { 140.dp.toPx() })
                        if (controller.dragOffsetPx > dismissThreshold || available.y > 1400f) {
                            controller.dismiss()
                        } else {
                            scope.launch {
                                val start = controller.dragOffsetPx
                                Animatable(start).animateTo(0f, GlasmioSprings.SheetReveal) {
                                    controller.dragOffsetPx = value
                                }
                            }
                        }
                        return available
                    }
                }
            }

            val handleDragModifier = if (enableDragToDismiss) {
                Modifier.pointerInput(controller) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            controller.dragOffsetPx = (controller.dragOffsetPx + dragAmount).coerceAtLeast(0f)
                        },
                        onDragCancel = {
                            scope.launch {
                                Animatable(controller.dragOffsetPx).animateTo(0f, GlasmioSprings.SheetReveal) {
                                    controller.dragOffsetPx = value
                                }
                            }
                        },
                        onDragEnd = {
                            val dismissThreshold = minOf(sheetHeightPx * 0.28f, with(density) { 140.dp.toPx() })
                            if (controller.dragOffsetPx > dismissThreshold) {
                                controller.dismiss()
                            } else {
                                scope.launch {
                                    Animatable(controller.dragOffsetPx).animateTo(0f, GlasmioSprings.SheetReveal) {
                                        controller.dragOffsetPx = value
                                    }
                                }
                            }
                        },
                    )
                }
            } else {
                Modifier
            }

            // Use opaque/near-opaque tinted Glasmio platter backing so sheet content NEVER bleeds or truncates
            val platterColor = if (appearance.liquidGlassEnabled && !appearance.reduceTransparency) {
                containerColor.copy(alpha = 0.975f)
            } else {
                containerColor.copy(alpha = 1f)
            }
            val topRimBrush = Brush.verticalGradient(
                listOf(
                    if (isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.20f),
                    Color.Transparent,
                )
            )

            Box(
                modifier = modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .then(
                        if (fillMaxHeight) {
                            Modifier.height(maxSheetHeight)
                        } else {
                            Modifier.heightIn(max = maxSheetHeight)
                        }
                    )
                    .onSizeChanged { sheetHeightPx = max(1f, it.height.toFloat()) }
                    .graphicsLayer {
                        val enterOffset = (1f - progress) * (sheetHeightPx + with(density) { 32.dp.toPx() })
                        translationY = enterOffset + controller.dragOffsetPx
                    }
                    .clip(shape)
                    .background(platterColor, shape)
                    .border(0.75.dp, colors.subtleStroke.copy(alpha = if (isLight) 0.7f else 0.25f), shape)
                    .nestedScroll(nestedScrollConnection)
                    // Consume background taps on platter itself so clicking empty sheet area doesn't dismiss
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                if (appearance.liquidGlassEnabled && !appearance.reduceTransparency) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(topRimBrush)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    if (showDragHandle) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(handleDragModifier)
                                .padding(top = 10.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (dragHandle != null) {
                                dragHandle()
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 60.dp, height = 4.dp)
                                        .clip(CircleShape)
                                        .background(colors.tertiaryContent.copy(alpha = 0.55f), CircleShape)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides colors.content) {
                            content { controller.dismiss() }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Centered Glasmio modal dialog with spring pop-in & translucent/frosted Glasmio material.
 */
@Composable
fun GlasmioAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GlasmioTheme.colors
    val appearance = GlasmioTheme.appearance
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = if (appearance.reduceMotion) androidx.compose.animation.core.snap() else GlasmioSprings.SheetReveal,
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val shape = RoundedCornerShape(28.dp)
        Surface(
            modifier = modifier
                .widthIn(min = 280.dp, max = 440.dp)
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1.08f)
                    val s = 0.90f + 0.10f * p
                    scaleX = s
                    scaleY = s
                    alpha = p.coerceIn(0f, 1f)
                },
            shape = shape,
            color = colors.elevatedBackground.copy(alpha = 0.97f),
            tonalElevation = 0.dp,
            border = androidx.compose.foundation.BorderStroke(
                width = 0.75.dp,
                color = colors.subtleStroke.copy(alpha = 0.6f),
            ),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                if (icon != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.accent) {
                        icon()
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (title != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.content) {
                        ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                            Box(Modifier.align(if (icon == null) Alignment.Start else Alignment.CenterHorizontally)) {
                                title()
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                content()
                if (buttons != null) {
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        buttons()
                    }
                }
            }
        }
    }
}
