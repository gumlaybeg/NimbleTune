package com.gumlaybeg.nimbletune.ui.glasmio

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * State object controlling Glasmio's Apple-style text selection host,
 * coordinating the liquid glass magnification loupe, handle dragging, and the floating Edit Menu.
 */
@Stable
class GlasmioTextSelectionState {
    var isSelecting by mutableStateOf(false)
    var isDraggingHandle by mutableStateOf(false)
    var isDraggingCursor by mutableStateOf(false)
    var loupeActive by mutableStateOf(false)
    var loupePosition by mutableStateOf(Offset.Zero)
    var loupeTargetText by mutableStateOf("")

    var menuVisible by mutableStateOf(false)
    var menuAnchorOffset by mutableStateOf(Offset.Zero)
    var isMenuFlippedBelow by mutableStateOf(false)

    var currentSelection by mutableStateOf(TextRange.Zero)
    var currentText by mutableStateOf("")
    var textLayoutResult by mutableStateOf<TextLayoutResult?>(null)

    var onCut: (() -> Unit)? = null
    var onCopy: (() -> Unit)? = null
    var onPaste: (() -> Unit)? = null
    var onSelectAll: (() -> Unit)? = null
    var onShare: (() -> Unit)? = null

    fun showLoupe(position: Offset, previewText: String = "") {
        loupePosition = position
        loupeTargetText = previewText
        loupeActive = true
    }

    fun updateLoupe(position: Offset, previewText: String = "") {
        loupePosition = position
        if (previewText.isNotEmpty()) loupeTargetText = previewText
    }

    fun hideLoupe() {
        loupeActive = false
    }

    fun showMenu(anchor: Offset, flippedBelow: Boolean = false) {
        menuAnchorOffset = anchor
        isMenuFlippedBelow = flippedBelow
        menuVisible = true
    }

    fun hideMenu() {
        menuVisible = false
    }

    fun dismissAll() {
        hideLoupe()
        hideMenu()
        isSelecting = false
        isDraggingHandle = false
        isDraggingCursor = false
    }
}

val LocalGlasmioTextSelectionHost = compositionLocalOf<GlasmioTextSelectionState?> { null }

/**
 * Glasmio Text Selection Host container.
 * Wraps any screen or view hierarchy containing selectable or editable text fields.
 * Manages floating liquid glass Edit Menu and magnification loupe over the content layer.
 */
@Composable
fun GlasmioTextSelectionHost(
    modifier: Modifier = Modifier,
    state: GlasmioTextSelectionState = remember { GlasmioTextSelectionState() },
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    var containerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    CompositionLocalProvider(
        LocalGlasmioTextSelectionHost provides state,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { containerCoordinates = it }
        ) {
            content()

            // Floating Apple-style Magnifier Loupe
            if (state.loupeActive) {
                GlasmioMagnifierLoupe(
                    targetOffset = state.loupePosition,
                    previewText = state.loupeTargetText,
                    modifier = Modifier.align(Alignment.TopStart),
                )
            }

            // Floating Apple iOS Liquid Glass Edit Menu
            AnimatedVisibility(
                visible = state.menuVisible,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                    scaleIn(
                        initialScale = 0.88f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    ),
                exit = fadeOut(animationSpec = tween(120, easing = FastOutSlowInEasing)) +
                    scaleOut(targetScale = 0.90f, animationSpec = tween(120)),
                modifier = Modifier.align(Alignment.TopStart),
            ) {
                GlasmioTextSelectionMenu(
                    anchorOffset = state.menuAnchorOffset,
                    isFlippedBelow = state.isMenuFlippedBelow,
                    hasSelection = !state.currentSelection.collapsed,
                    onCut = state.onCut,
                    onCopy = state.onCopy,
                    onPaste = state.onPaste,
                    onSelectAll = state.onSelectAll,
                    onShare = state.onShare,
                    onDismiss = { state.hideMenu() },
                )
            }
        }
    }
}

/**
 * 1:1 Apple-style Liquid Glass Magnifier Loupe.
 * Displays a floating glass pill/capsule lens with specular border, subtle blur,
 * lens aberration gradient, and magnified characters above the user's touch location.
 */
@Composable
fun GlasmioMagnifierLoupe(
    targetOffset: Offset,
    previewText: String,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val density = LocalDensity.current
    val appearance = GlasmioTheme.appearance

    // Spring-damped tracking of finger touch
    val animX by animateFloatAsState(
        targetValue = targetOffset.x,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 650f),
        label = "loupeX",
    )
    val animY by animateFloatAsState(
        targetValue = targetOffset.y,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 650f),
        label = "loupeY",
    )

    // Loupe dimensions: 88 x 46 dp
    val loupeWidth = 88.dp
    val loupeHeight = 46.dp
    val loupeWidthPx = with(density) { loupeWidth.toPx() }
    val loupeHeightPx = with(density) { loupeHeight.toPx() }
    val elevationY = with(density) { 56.dp.toPx() } // Float 56dp above the finger

    val leftPx = (animX - loupeWidthPx / 2f).coerceAtLeast(8f)
    val topPx = (animY - elevationY).coerceAtLeast(8f)

    Box(
        modifier = modifier
            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
            .size(width = loupeWidth, height = loupeHeight)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(23.dp),
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.6f else 0.28f),
            )
            .clip(RoundedCornerShape(23.dp))
            .background(
                if (colors.isDark) {
                    Color(0xFF222226).copy(alpha = 0.88f)
                } else {
                    Color(0xFFFFFFFF).copy(alpha = 0.94f)
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.35f else 0.80f),
                        colors.accent.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.10f),
                    )
                ),
                shape = RoundedCornerShape(23.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle lens reflection glare overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.28f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.45f, size.height * 0.35f),
                    radius = size.width * 0.65f,
                )
            )
            // Delicate vertical hairline crosshair / insertion guide
            drawLine(
                color = colors.accent.copy(alpha = 0.85f),
                start = Offset(size.width / 2f, size.height * 0.22f),
                end = Offset(size.width / 2f, size.height * 0.78f),
                strokeWidth = 2.dp.toPx(),
            )
        }

        // Enlarged magnified text snippet centered inside the lens
        Text(
            text = previewText.ifEmpty { "•" },
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
            ),
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}

/**
 * Model representing an item in Glasmio's floating Edit Menu.
 */
data class GlasmioEditMenuItem(
    val id: String,
    val title: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * 1:1 Apple iOS / iPadOS Liquid Glass Edit Menu (`GlasmioTextSelectionMenu`).
 * Floats directly above or below selected text with:
 * - Liquid glass pill shape + delicate hairline dividers
 * - Directional arrow pointer / callout pointing at anchor point
 * - Interactive touch lift and squash physics on each item
 * - Overflow chevron for paginated actions
 */
@Composable
fun GlasmioTextSelectionMenu(
    anchorOffset: Offset,
    isFlippedBelow: Boolean,
    hasSelection: Boolean,
    modifier: Modifier = Modifier,
    onCut: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
    onPaste: (() -> Unit)? = null,
    onSelectAll: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    customItems: List<GlasmioEditMenuItem> = emptyList(),
    onDismiss: () -> Unit = {},
) {
    val colors = GlasmioTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Build visible items according to selection state
    val allItems = remember(hasSelection, onCut, onCopy, onPaste, onSelectAll, onShare, customItems) {
        val list = mutableListOf<GlasmioEditMenuItem>()
        if (hasSelection && onCut != null) {
            list.add(GlasmioEditMenuItem("cut", "Cut", Icons.Rounded.ContentCut, onClick = onCut))
        }
        if (hasSelection && onCopy != null) {
            list.add(GlasmioEditMenuItem("copy", "Copy", Icons.Rounded.ContentCopy, onClick = onCopy))
        }
        if (onPaste != null) {
            list.add(GlasmioEditMenuItem("paste", "Paste", Icons.Rounded.ContentPaste, onClick = onPaste))
        }
        if (onSelectAll != null) {
            list.add(GlasmioEditMenuItem("selectAll", "Select All", Icons.Rounded.SelectAll, onClick = onSelectAll))
        }
        if (hasSelection && onShare != null) {
            list.add(GlasmioEditMenuItem("share", "Share", Icons.Rounded.Share, onClick = onShare))
        }
        list.addAll(customItems)
        list
    }

    if (allItems.isEmpty()) return

    // Pagination for overflow items (up to 4 per page)
    val itemsPerPage = 4
    val totalPages = (allItems.size + itemsPerPage - 1) / itemsPerPage
    var currentPage by remember { mutableIntStateOf(0) }
    val startIndex = currentPage * itemsPerPage
    val pageItems = allItems.subList(startIndex, min(startIndex + itemsPerPage, allItems.size))

    // Position menu horizontally centered on anchorOffset.x
    val menuEstimatedWidth = (pageItems.size * 68 + if (totalPages > 1) 36 else 0).dp
    val menuEstimatedWidthPx = with(density) { menuEstimatedWidth.toPx() }
    val menuHeightPx = with(density) { 44.dp.toPx() }
    val calloutHeightPx = with(density) { 7.dp.toPx() }

    val leftPx = (anchorOffset.x - menuEstimatedWidthPx / 2f).coerceAtLeast(16f)
    val topPx = if (isFlippedBelow) {
        (anchorOffset.y + 12f).coerceAtLeast(16f)
    } else {
        (anchorOffset.y - menuHeightPx - calloutHeightPx - 10f).coerceAtLeast(16f)
    }

    Column(
        modifier = modifier
            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
            .wrapContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // If flipped below, caret points UP at the anchor
        if (isFlippedBelow) {
            Canvas(
                modifier = Modifier
                    .size(width = 16.dp, height = 7.dp)
                    .graphicsLayer { rotationZ = 180f }
            ) {
                val path = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(path, color = if (colors.isDark) Color(0xFF1E1E22) else Color(0xFFF9F9FB))
            }
        }

        // The Glass Pill Edit Menu Bar
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(14.dp),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.22f),
                )
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (colors.isDark) {
                        Color(0xFF1E1E22).copy(alpha = 0.94f)
                    } else {
                        Color(0xFFFDFDFD).copy(alpha = 0.96f)
                    }
                )
                .border(
                    width = 0.75.dp,
                    color = colors.subtleStroke,
                    shape = RoundedCornerShape(14.dp),
                )
                .height(42.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                // Backward pagination arrow
                if (currentPage > 0) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .glasmioInteractiveSurface(
                                shape = RoundedCornerShape(9.dp),
                                enabled = true,
                                liftScale = 1.05f,
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                currentPage--
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous actions",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(24.dp)
                            .background(colors.separator)
                    )
                }

                // Page items
                pageItems.forEachIndexed { index, item ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(24.dp)
                                .background(colors.separator)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .padding(horizontal = 2.dp)
                            .glasmioInteractiveSurface(
                                shape = RoundedCornerShape(9.dp),
                                enabled = item.enabled,
                                liftScale = 1.04f,
                            )
                            .clickable(enabled = item.enabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                item.onClick()
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (item.icon != null) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (item.enabled) colors.content else colors.tertiaryContent,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.1).sp,
                                ),
                                color = if (item.enabled) colors.content else colors.tertiaryContent,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Forward pagination arrow
                if (currentPage < totalPages - 1) {
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(24.dp)
                            .background(colors.separator)
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .glasmioInteractiveSurface(
                                shape = RoundedCornerShape(9.dp),
                                enabled = true,
                                liftScale = 1.05f,
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                currentPage++
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "More actions",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // If NOT flipped below, caret points DOWN towards the anchor
        if (!isFlippedBelow) {
            Canvas(
                modifier = Modifier
                    .size(width = 16.dp, height = 7.dp)
            ) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width / 2f, size.height)
                    close()
                }
                drawPath(path, color = if (colors.isDark) Color(0xFF1E1E22) else Color(0xFFFDFDFD))
            }
        }
    }
}

/**
 * 1:1 Glasmio Apple-style Text Selection Anchor Handle.
 * Rendered at the left (start) or right (end) of selected text.
 * Shows an accent-tinted liquid tear handle with elastic lift and drag physics.
 */
@Composable
fun GlasmioSelectionHandle(
    isLeftHandle: Boolean,
    position: Offset,
    onDrag: (Offset) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var isPressed by remember { mutableStateOf(false) }
    val handleScale by animateFloatAsState(
        targetValue = if (isPressed) 1.28f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "handleScale",
    )

    val handleRadius = 11.dp
    val handleRadiusPx = with(density) { handleRadius.toPx() }

    Box(
        modifier = modifier
            .offset {
                IntOffset(
                    (position.x - handleRadiusPx).roundToInt(),
                    position.y.roundToInt(),
                )
            }
            .size(handleRadius * 2)
            .graphicsLayer {
                scaleX = handleScale
                scaleY = handleScale
            }
            .pointerInput(isLeftHandle) {
                detectDragGestures(
                    onDragStart = {
                        isPressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDragStart()
                    },
                    onDragEnd = {
                        isPressed = false
                        onDragEnd()
                    },
                    onDragCancel = {
                        isPressed = false
                        onDragEnd()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount)
                    }
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Teardrop/lollipop selection handle
            val circleCenter = Offset(size.width / 2f, size.height * 0.6f)
            val circleRadius = size.width * 0.45f

            // Top stem connecting to cursor
            val stemWidth = 2.dp.toPx()
            drawLine(
                color = colors.accent,
                start = Offset(if (isLeftHandle) size.width * 0.75f else size.width * 0.25f, 0f),
                end = circleCenter,
                strokeWidth = stemWidth,
            )

            // Circular bulb with specular lens highlight
            drawCircle(
                color = colors.accent,
                radius = circleRadius,
                center = circleCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(circleCenter.x - circleRadius * 0.3f, circleCenter.y - circleRadius * 0.3f),
                    radius = circleRadius,
                ),
                radius = circleRadius,
                center = circleCenter,
            )
        }
    }
}

/**
 * 1:1 Glasmio Editable Text Field (`GlasmioEditableText`).
 * Completely redesigns text fields to match Apple Music / iOS Glasmio:
 * - Solid grouped inset backing or floating liquid glass capsule
 * - Interactive touch focus highlight
 * - Native coordination with `GlasmioTextSelectionHost`
 * - Liquid glass magnifier loupe on long press or cursor drag
 * - Floating Apple iOS Edit Menu ("Cut", "Copy", "Paste", "Select All", "Share")
 * - Spring clear button
 * - API 26+ compatible without native shader requirement
 */
@Composable
fun GlasmioEditableText(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    placeholderContent: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 8,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Text),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isGlassCapsule: Boolean = false,
    showClearButton: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    val colors = GlasmioTheme.colors
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val selectionHost = LocalGlasmioTextSelectionHost.current

    var isFocused by remember { mutableStateOf(false) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var fieldCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val shape = if (isGlassCapsule) CircleShape else RoundedCornerShape(14.dp)

    // Cursor and selection colors
    val customSelectionColors = TextSelectionColors(
        handleColor = colors.accent,
        backgroundColor = colors.accent.copy(alpha = 0.28f),
    )

    // Sync state with host when focused
    fun updateHostMenu() {
        val host = selectionHost ?: return
        val coords = fieldCoordinates ?: return
        val layout = textLayoutResult ?: return
        val windowBounds = coords.boundsInWindow()

        host.currentSelection = value.selection
        host.currentText = value.text
        host.textLayoutResult = layout

        // Actions
        host.onCut = if (!readOnly && !value.selection.collapsed) {
            {
                val selected = value.text.substring(value.selection.min, value.selection.max)
                clipboardManager.setText(AnnotatedString(selected))
                val newText = value.text.removeRange(value.selection.min, value.selection.max)
                onValueChange(TextFieldValue(newText, TextRange(value.selection.min)))
            }
        } else null

        host.onCopy = if (!value.selection.collapsed) {
            {
                val selected = value.text.substring(value.selection.min, value.selection.max)
                clipboardManager.setText(AnnotatedString(selected))
            }
        } else null

        host.onPaste = if (!readOnly && clipboardManager.hasText()) {
            {
                val clip = clipboardManager.getText()?.text ?: ""
                val min = value.selection.min
                val max = value.selection.max
                val newText = value.text.replaceRange(min, max, clip)
                onValueChange(TextFieldValue(newText, TextRange(min + clip.length)))
            }
        } else null

        host.onSelectAll = if (value.text.isNotEmpty()) {
            {
                onValueChange(value.copy(selection = TextRange(0, value.text.length)))
            }
        } else null

        host.onShare = if (!value.selection.collapsed) {
            {
                val selected = value.text.substring(value.selection.min, value.selection.max)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, selected)
                }
                context.startActivity(Intent.createChooser(intent, null))
            }
        } else null

        // Anchor above selection
        val cursorIndex = value.selection.max.coerceIn(0, max(0, value.text.length))
        val cursorOffset = layout.getCursorRect(cursorIndex)
        val anchorInWindow = Offset(
            x = windowBounds.left + cursorOffset.center.x,
            y = windowBounds.top + cursorOffset.top,
        )
        val flipped = windowBounds.top < with(density) { 90.dp.toPx() }
        host.showMenu(anchorInWindow, flippedBelow = flipped)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .glasmioInteractiveSurface(
                shape = shape,
                enabled = enabled,
                selected = isFocused,
                fallbackColor = if (isGlassCapsule) colors.container else colors.elevatedBackground,
                liftScale = 1.012f,
                pressScale = 0.99f,
                squashStrength = 0.015f,
            )
            .onGloballyPositioned { fieldCoordinates = it }
            .pointerInput(value) {
                detectTapGestures(
                    onLongPress = { tapOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (value.text.isNotEmpty()) {
                            // Select word at tap
                            val layout = textLayoutResult
                            if (layout != null) {
                                val offset = layout.getOffsetForPosition(tapOffset)
                                val wordRange = layout.getWordBoundary(offset)
                                onValueChange(value.copy(selection = wordRange))
                            }
                        }
                        updateHostMenu()
                    }
                )
            }
            .padding(horizontal = 14.dp, vertical = if (isGlassCapsule) 10.dp else 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier.padding(end = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    leadingIcon()
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(value.text) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val host = selectionHost ?: return@detectDragGestures
                                val layout = textLayoutResult ?: return@detectDragGestures
                                val coords = fieldCoordinates ?: return@detectDragGestures
                                val windowBounds = coords.boundsInWindow()
                                val charIndex = layout.getOffsetForPosition(startOffset).coerceIn(0, value.text.length)
                                val preview = if (value.text.isNotEmpty()) {
                                    val start = (charIndex - 2).coerceAtLeast(0)
                                    val end = (charIndex + 3).coerceAtMost(value.text.length)
                                    value.text.substring(start, end)
                                } else ""
                                host.showLoupe(
                                    position = Offset(windowBounds.left + startOffset.x, windowBounds.top + startOffset.y),
                                    previewText = preview,
                                )
                                onValueChange(value.copy(selection = TextRange(charIndex)))
                            },
                            onDragEnd = {
                                selectionHost?.hideLoupe()
                                updateHostMenu()
                            },
                            onDragCancel = {
                                selectionHost?.hideLoupe()
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val host = selectionHost ?: return@detectDragGestures
                                val layout = textLayoutResult ?: return@detectDragGestures
                                val coords = fieldCoordinates ?: return@detectDragGestures
                                val windowBounds = coords.boundsInWindow()
                                val charIndex = layout.getOffsetForPosition(change.position).coerceIn(0, value.text.length)
                                val preview = if (value.text.isNotEmpty()) {
                                    val start = (charIndex - 2).coerceAtLeast(0)
                                    val end = (charIndex + 3).coerceAtMost(value.text.length)
                                    value.text.substring(start, end)
                                } else ""
                                host.updateLoupe(
                                    position = Offset(windowBounds.left + change.position.x, windowBounds.top + change.position.y),
                                    previewText = preview,
                                )
                                onValueChange(value.copy(selection = TextRange(charIndex)))
                            }
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.text.isEmpty()) {
                    if (placeholderContent != null) {
                        placeholderContent()
                    } else if (!placeholder.isNullOrBlank()) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(
                                color = colors.secondaryContent.copy(alpha = 0.65f),
                                fontWeight = FontWeight.Normal,
                            ),
                            maxLines = maxLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                CompositionLocalProvider(LocalTextSelectionColors provides customSelectionColors) {
                    BasicTextField(
                        value = value,
                        onValueChange = { nextValue ->
                            onValueChange(nextValue)
                            if (nextValue.selection != value.selection && !nextValue.selection.collapsed) {
                                updateHostMenu()
                            }
                        },
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        textStyle = textStyle.copy(
                            color = colors.content,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        onTextLayout = { textLayoutResult = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                            .onFocusChanged { focusState ->
                                isFocused = focusState.isFocused
                                if (!focusState.isFocused) {
                                    selectionHost?.dismissAll()
                                }
                            },
                    )
                }
            }

            // Clear Button (Apple-style subtle circular fill button)
            if (showClearButton && value.text.isNotEmpty() && !readOnly) {
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.tertiaryContent.copy(alpha = 0.35f), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onValueChange(TextFieldValue("", TextRange.Zero))
                            selectionHost?.dismissAll()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear text",
                        tint = colors.elevatedBackground,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            if (trailingIcon != null) {
                Box(
                    modifier = Modifier.padding(start = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    trailingIcon()
                }
            }
        }
    }
}

/**
 * Convenient string overload for [GlasmioEditableText].
 */
@Composable
fun GlasmioEditableText(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 8,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Text),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isGlassCapsule: Boolean = false,
    showClearButton: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    var textFieldValueState by remember(value) {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }

    GlasmioEditableText(
        value = textFieldValueState,
        onValueChange = { next ->
            textFieldValueState = next
            if (next.text != value) {
                onValueChange(next.text)
            }
        },
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        maxLines = maxLines,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        isGlassCapsule = isGlassCapsule,
        showClearButton = showClearButton,
        focusRequester = focusRequester,
    )
}
