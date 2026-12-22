package com.gumlaybeg.nimbletune.ui.fresnel

import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

@Stable
class FresnelSheetState(
    initialVisible: Boolean = false,
) {
    var isVisible by mutableStateOf(initialVisible)
        internal set

    fun show() {
        isVisible = true
    }

    fun hide() {
        isVisible = false
    }
}

@Composable
fun rememberFresnelSheetState(
    initialVisible: Boolean = false,
): FresnelSheetState = remember { FresnelSheetState(initialVisible) }

@Stable
class FresnelSheetController internal constructor(
    private val scope: CoroutineScope,
    private val onDismissFinished: () -> Unit,
) {
    internal val revealProgress = Animatable(0f)
    internal var isDismissing by mutableStateOf(false)

    fun dismiss() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            runCatching {
                revealProgress.animateTo(0f, FresnelSprings.SheetDismiss)
            }
            onDismissFinished()
        }
    }
}

/**
 * 1:1 Fresnel Modal Bottom Sheet.
 * Runs in an unconstrained full-screen dialog avoiding M3 clipping,
 * with elastic drag-to-dismiss, scrim fade, and continuous corner radius.
 */
@Composable
fun FresnelModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: FresnelSheetState = rememberFresnelSheetState(true),
    backdrop: Backdrop = LocalGlassBackdrop.current,
    containerColor: Color? = null,
    fillMaxHeight: Boolean = false,
    title: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    dragHandle: (@Composable () -> Unit)? = { FresnelSheetDragHandle() },
    content: @Composable ColumnScope.(dismissSheet: () -> Unit) -> Unit,
) {
    if (!sheetState.isVisible) return

    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val controller = remember(scope) {
        FresnelSheetController(scope) {
            sheetState.hide()
            currentOnDismiss()
        }
    }
    val dragOffsetAnim = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(1000f) }

    val nestedScrollConnection = remember(scope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f && dragOffsetAnim.value > 0f) {
                    val consumed = delta.coerceAtLeast(-dragOffsetAnim.value)
                    scope.launch { dragOffsetAnim.snapTo(dragOffsetAnim.value + consumed) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val delta = available.y
                if (delta > 0f && source == NestedScrollSource.UserInput) {
                    scope.launch { dragOffsetAnim.snapTo(dragOffsetAnim.value + delta) }
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetAnim.value > 0f) {
                    if (available.y > 1000f || dragOffsetAnim.value > sheetHeightPx * 0.28f) {
                        controller.dismiss()
                    } else {
                        dragOffsetAnim.animateTo(0f, FresnelSprings.Default)
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(Unit) {
        controller.revealProgress.animateTo(1f, FresnelSprings.SheetReveal)
    }

    val hostDensity = LocalDensity.current
    val hostColors = LocalGlassColors.current
    val hostAppearance = LocalGlassAppearance.current
    val hostDimensions = LocalGlassDimensions.current
    val hostTextStyles = LocalFresnelTextStyles.current
    val hostLetterSpacing = LocalFresnelLetterSpacing.current
    val hostShapes = LocalFresnelShapes.current
    val hostSpacing = LocalFresnelSpacing.current

    Dialog(
        onDismissRequest = { controller.dismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (dialogWindow != null) {
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                dialogWindow.setDimAmount(0f)
                @Suppress("DEPRECATION")
                dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    dialogWindow.isStatusBarContrastEnforced = false
                    dialogWindow.isNavigationBarContrastEnforced = false
                }
                dialogWindow.setBackgroundDrawableResource(android.R.color.transparent)
                dialogWindow.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                val hostActivityWindow = generateSequence(dialogView.context) { (it as? android.content.ContextWrapper)?.baseContext }
                    .filterIsInstance<android.app.Activity>()
                    .firstOrNull()
                    ?.window
                val hostLightStatus = hostActivityWindow?.let {
                    WindowCompat.getInsetsController(it, it.decorView.rootView).isAppearanceLightStatusBars
                } ?: !hostColors.isDark
                WindowCompat.getInsetsController(dialogWindow, dialogView).apply {
                    isAppearanceLightStatusBars = hostLightStatus
                    isAppearanceLightNavigationBars = !hostColors.isDark
                }
            }
        }

        BackHandler { controller.dismiss() }

        CompositionLocalProvider(
            LocalDensity provides hostDensity,
            LocalGlassColors provides hostColors,
            LocalGlassAppearance provides hostAppearance,
            LocalGlassDimensions provides hostDimensions,
            LocalFresnelTextStyles provides hostTextStyles,
            LocalFresnelLetterSpacing provides hostLetterSpacing,
            LocalFresnelShapes provides hostShapes,
            LocalFresnelSpacing provides hostSpacing,
        ) {
        val colors = LocalGlassColors.current
        val progress = controller.revealProgress.value
        val dragOffset = dragOffsetAnim.value
        val shape = ContinuousRoundedRectangle(
            topStart = LocalGlassDimensions.current.sheetCornerRadius,
            topEnd = LocalGlassDimensions.current.sheetCornerRadius,
        )
        val scrimAlpha = (if (colors.isDark) 0.44f else 0.18f) * progress

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    enabled = !controller.isDismissing,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { controller.dismiss() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
                    // once the damn sheet starts sliding away, eat every stray tap so double-taps dont nuke navigation
                    .pointerInput(controller) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (controller.isDismissing) {
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                    .graphicsLayer {
                        val slideOffset = (1f - progress) * sheetHeightPx
                        translationY = slideOffset + max(0f, dragOffset)
                    }
                    .nestedScroll(nestedScrollConnection)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetAnim.value > sheetHeightPx * 0.28f) {
                                    controller.dismiss()
                                } else {
                                    scope.launch {
                                        dragOffsetAnim.animateTo(0f, FresnelSprings.Default)
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragOffsetAnim.animateTo(0f, FresnelSprings.Default)
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    dragOffsetAnim.snapTo(max(0f, dragOffsetAnim.value + dragAmount))
                                }
                            }
                        )
                    }
                    .clip(shape)
                    .background(containerColor ?: colors.elevatedBackground, shape)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) {
                    if (dragHandle != null) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            dragHandle()
                        }
                    }

                    if (title != null || navigationIcon != null || actions != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(modifier = Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
                                navigationIcon?.invoke()
                            }
                            if (title != null) {
                                Text(
                                    text = title,
                                    style = IosTypography.headline,
                                    color = colors.content,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Row(
                                modifier = Modifier.width(44.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                actions?.invoke(this)
                            }
                        }
                    }

                    content { controller.dismiss() }
                }
            }
        }
        }
    }
}

@Composable
fun FresnelSheetDragHandle() {
    Box(
        modifier = Modifier
            .padding(vertical = 10.dp)
            .size(width = 36.dp, height = 5.dp)
            .clip(Capsule())
            .background(LocalGlassColors.current.secondaryContent.copy(alpha = 0.28f)),
    )
}

@Composable
fun FresnelBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        content = { _ -> content() },
    )
}

@Composable
fun FresnelActionSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    FresnelModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        dragHandle = null,
        content = { _ -> content() },
    )
}
