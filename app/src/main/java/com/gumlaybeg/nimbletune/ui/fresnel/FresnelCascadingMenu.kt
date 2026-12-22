package com.gumlaybeg.nimbletune.ui.fresnel

import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.component.findHostActivity
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.isGlassSupported
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private fun fastBoxBlurBitmap(source: Bitmap, radius: Int, passes: Int = 3): Bitmap {
    val w = source.width
    val h = source.height
    if (w <= 2 || h <= 2 || radius <= 0) return source
    val srcPixels = IntArray(w * h)
    val tmpPixels = IntArray(w * h)
    source.getPixels(srcPixels, 0, w, 0, 0, w, h)
    val windowSize = radius * 2 + 1
    repeat(passes) {
        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = srcPixels[row + k.coerceIn(0, w - 1)]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                tmpPixels[row + x] = (0xFF shl 24) or
                    ((rSum / windowSize) shl 16) or
                    ((gSum / windowSize) shl 8) or
                    (bSum / windowSize)
                val outPx = srcPixels[row + (x - radius).coerceIn(0, w - 1)]
                val inPx = srcPixels[row + (x + radius + 1).coerceIn(0, w - 1)]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = tmpPixels[k.coerceIn(0, h - 1) * w + x]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                srcPixels[y * w + x] = (0xFF shl 24) or
                    ((rSum / windowSize) shl 16) or
                    ((gSum / windowSize) shl 8) or
                    (bSum / windowSize)
                val outPx = tmpPixels[(y - radius).coerceIn(0, h - 1) * w + x]
                val inPx = tmpPixels[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
    }
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(srcPixels, 0, w, 0, 0, w, h)
    return out
}

@Immutable
data class FresnelMenuItem(
    val id: String = "",
    val title: String,
    @DrawableRes val iconRes: Int? = null,
    val systemName: String? = null,
    val secondaryText: String? = null,
    val subtitle: String? = null,
    val badge: String? = null,
    val isSelected: Boolean = false,
    val checked: Boolean? = null,
    val isDestructive: Boolean = false,
    val destructive: Boolean = false,
    val isDividerBefore: Boolean = false,
    val separatorBefore: Boolean = false,
    val enabled: Boolean = true,
    val subItems: List<FresnelMenuItem>? = null,
    val children: List<FresnelMenuItem> = emptyList(),
    val onClick: (() -> Unit)? = null,
    val iconComposable: (@Composable () -> Unit)? = null,
) {
    constructor(
        title: String,
        systemName: String? = null,
        destructive: Boolean = false,
        separatorBefore: Boolean = false,
        children: List<FresnelMenuItem> = emptyList(),
        enabled: Boolean = true,
        onClick: () -> Unit = {},
        subtitle: String? = null,
        icon: (@Composable () -> Unit)? = null,
    ) : this(
        id = title,
        title = title,
        systemName = systemName,
        destructive = destructive,
        isDestructive = destructive,
        separatorBefore = separatorBefore,
        isDividerBefore = separatorBefore,
        children = children,
        subItems = children.ifEmpty { null },
        enabled = enabled,
        onClick = onClick,
        subtitle = subtitle,
        secondaryText = subtitle,
        iconComposable = icon,
    )

    val effectiveDestructive: Boolean get() = isDestructive || destructive
    val effectiveDividerBefore: Boolean get() = isDividerBefore || separatorBefore
    val effectiveSubItems: List<FresnelMenuItem> get() = subItems ?: children
    val effectiveSecondary: String? get() = secondaryText ?: subtitle
    val effectiveChecked: Boolean get() = isSelected || (checked == true)
}

typealias FresnelCascadingMenuItem = FresnelMenuItem

@Stable
class FresnelMenuAnchorState {
    var anchorBounds by mutableStateOf<Rect?>(null)
    val dragSelection = FresnelMenuDragSelection()
}

@Composable
fun rememberFresnelMenuAnchorState(): FresnelMenuAnchorState = remember { FresnelMenuAnchorState() }

fun Modifier.fresnelMenuAnchor(state: FresnelMenuAnchorState): Modifier = this

private data class CascadingMenuLevel(
    val title: String,
    val items: List<FresnelMenuItem>,
)

// Fresnel DropdownMorphSpring (response = 0.3s, dampingRatio = 0.8f -> stiffness = (2 * PI / 0.3)^2 = 438.64908f)
private val DropdownMorphSpring = spring<Float>(
    dampingRatio = 0.8f,
    stiffness = 438.64908f,
    visibilityThreshold = 0.001f,
)

private val PopupMenuWidth = 238.dp
private val DefaultMenuItemHeight = 44.dp
private val DefaultMenuSeparatorHeight = 20.dp
private val MenuHorizontalInset = 16.dp
private val MenuIconSize = 20.dp
private val MenuCheckWidth = 20.dp
private val MenuCheckSpacing = 2.dp

@Composable
internal fun menuSafeViewport(viewportBounds: Rect?): IntRect {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.fresnelSafeDrawing
    return menuSafeViewport(
        LocalWindowInfo.current.containerSize,
        IntRect(
            safe.getLeft(density, direction),
            safe.getTop(density),
            safe.getRight(density, direction),
            safe.getBottom(density),
        ),
        viewportBounds,
    )
}

internal fun menuSafeViewport(window: IntSize, insets: IntRect, viewport: Rect?): IntRect {
    val width = window.width.coerceAtLeast(1)
    val height = window.height.coerceAtLeast(1)
    val safeLeft = insets.left.coerceIn(0, width - 1)
    val safeTop = insets.top.coerceIn(0, height - 1)
    val safeRight = (width - insets.right).coerceIn(safeLeft + 1, width)
    val safeBottom = (height - insets.bottom).coerceIn(safeTop + 1, height)
    val left = viewport?.left?.roundToInt()?.coerceIn(safeLeft, safeRight - 1) ?: safeLeft
    val top = viewport?.top?.roundToInt()?.coerceIn(safeTop, safeBottom - 1) ?: safeTop
    val right = viewport?.right?.roundToInt()?.coerceIn(left + 1, safeRight) ?: safeRight
    val bottom = viewport?.bottom?.roundToInt()?.coerceIn(top + 1, safeBottom) ?: safeBottom
    return IntRect(left, top, right, bottom)
}

internal class FresnelPopupPositionProvider(
    private val targetMenuHeightPx: Int,
    private val targetMenuWidthPx: Int,
    private val horizontalInsetPx: Int,
    private val viewport: IntRect,
    private val forceBelowAnchor: Boolean,
    private val centerHorizontally: Boolean,
    private val viewportCenterXPx: Int? = null,
    private val alignToAnchorStart: Boolean = false,
    private val anchorAlignment: Alignment.Horizontal = Alignment.Start,
    initialOpensAbove: Boolean? = null,
    private val onAnchorOriginResolved: (Float) -> Unit = {},
    private val onDirectionResolved: (opensAbove: Boolean) -> Unit = {},
) : PopupPositionProvider {
    private var opensAbove: Boolean? = initialOpensAbove

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val resolvedDirection = if (forceBelowAnchor) {
            false
        } else {
            opensAbove ?: run {
                val roomBelow = viewport.bottom - anchorBounds.bottom
                val roomAbove = anchorBounds.top - viewport.top
                (roomBelow < targetMenuHeightPx && roomAbove > roomBelow).also {
                    opensAbove = it
                    onDirectionResolved(it)
                }
            }
        }
        val inset = horizontalInsetPx.coerceAtMost(
            ((viewport.width - targetMenuWidthPx) / 2).coerceAtLeast(0),
        )
        val requestedLeft = when {
            centerHorizontally -> (viewportCenterXPx ?: (windowSize.width / 2)) - targetMenuWidthPx / 2
            alignToAnchorStart -> if (layoutDirection == LayoutDirection.Rtl) anchorBounds.right - targetMenuWidthPx else anchorBounds.left
            else -> anchorBounds.right - targetMenuWidthPx
        }
        val minLeft = viewport.left + inset
        val maxLeft = (viewport.right - targetMenuWidthPx - inset).coerceAtLeast(minLeft)
        val menuLeft = requestedLeft.coerceIn(minLeft, maxLeft)
        val anchorX = anchorBounds.left + anchorAlignment.align(0, anchorBounds.width, layoutDirection)
        onAnchorOriginResolved((anchorX - menuLeft).toFloat() / targetMenuWidthPx.coerceAtLeast(1))

        val requestedTop = when {
            forceBelowAnchor -> anchorBounds.bottom
            resolvedDirection -> anchorBounds.bottom - targetMenuHeightPx
            else -> anchorBounds.top
        }
        val menuTop = requestedTop.coerceIn(
            viewport.top,
            (viewport.bottom - targetMenuHeightPx).coerceAtLeast(viewport.top),
        )
        return IntOffset(menuLeft, menuTop)
    }
}

private fun Density.paddedMenuHeight(contentHeightPx: Int): Dp =
    (contentHeightPx + 2 * 10.dp.roundToPx()).toDp()

private fun menuRowHeight(base: Dp, title: String, subtitle: String?, fontScale: Float = 1f): Dp {
    val scale = fontScale.coerceAtLeast(1f)
    return base * scale + (if (!subtitle.isNullOrBlank()) 12.dp * scale else 0.dp) + (if ('\n' in title) 20.dp * scale else 0.dp)
}

private data class MenuColumns(val checks: Boolean, val icons: Boolean)

private fun resolveMenuColumns(items: List<FresnelMenuItem>): MenuColumns {
    val checks = items.any { it.isSelected || it.checked != null }
    val icons = !checks || items.any { it.iconRes != null || it.systemName != null || it.iconComposable != null }
    return MenuColumns(checks, icons)
}

/**
 * 1:1 Fresnel Cascading Nested Menu (inline sheet panel variant).
 * Used cleanly inside BottomSheetMenu (`SongMenu`, `YouTubeSongMenu`) with spring drill-down
 * submenu navigation, hairline dividers, checkmarks, icons, and destructive styling.
 */
@Composable
fun FresnelCascadingMenu(
    items: List<FresnelMenuItem>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Menu",
    anchorBounds: Rect? = null,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    dismissOnLeafClick: Boolean = false,
    maxHeight: Dp = 520.dp,
    headerContent: (@Composable ColumnScope.(execute: (() -> Unit) -> Unit) -> Unit)? = null,
) {
    val colors = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current
    val shape = ContinuousRoundedRectangle(LocalGlassDimensions.current.regularCornerRadius)

    val stack = remember { mutableStateListOf(CascadingMenuLevel(title, items)) }
    LaunchedEffect(items, title) {
        if (stack.isNotEmpty()) {
            stack[0] = CascadingMenuLevel(title, items)
        }
    }
    var isBackwards by remember { mutableStateOf(false) }

    BackHandler(enabled = stack.size > 1) {
        isBackwards = true
        stack.removeAt(stack.lastIndex)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.elevatedBackground, shape)
            .border(0.5.dp, colors.separator.copy(alpha = 0.5f), shape)
            .padding(vertical = 8.dp),
    ) {
        val currentLevel = stack.last()

        AnimatedContent(
            targetState = (stack.size - 1) to currentLevel.title,
            transitionSpec = {
                if (isBackwards) {
                    (slideInHorizontally { -it } + fadeIn()) togetherWith
                        (slideOutHorizontally { it } + fadeOut())
                } else {
                    (slideInHorizontally { it } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it } + fadeOut())
                }
            },
            label = "FresnelCascadingTransition",
        ) { _ ->
            val level = currentLevel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (stack.size == 1 && headerContent != null) {
                    headerContent { action ->
                        if (dismissOnLeafClick) onDismissRequest()
                        action()
                    }
                }

                if (stack.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .clip(ContinuousRoundedRectangle(14.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    isBackwards = true
                                    stack.removeAt(stack.lastIndex)
                                },
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_chevron_left),
                            contentDescription = "Back",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = level.title,
                            style = IosTypography.subheadline,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.separator.copy(alpha = 0.45f),
                    )
                }

                level.items.forEach { item ->
                    if (item.effectiveDividerBefore) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = colors.separator.copy(alpha = 0.45f),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }

                    val rowColor = when {
                        !item.enabled -> colors.tertiaryContent
                        item.effectiveDestructive -> colors.destructive
                        else -> colors.content
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .clip(ContinuousRoundedRectangle(14.dp))
                            .clickable(
                                enabled = item.enabled,
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val sub = item.effectiveSubItems
                                    if (sub.isNotEmpty()) {
                                        isBackwards = false
                                        stack.add(CascadingMenuLevel(item.title, sub))
                                    } else {
                                        if (dismissOnLeafClick) onDismissRequest()
                                        item.onClick?.invoke()
                                    }
                                },
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (item.iconRes != null) {
                                Icon(
                                    painter = painterResource(item.iconRes),
                                    contentDescription = null,
                                    tint = rowColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else if (item.systemName != null) {
                                SfIcon(
                                    systemName = item.systemName,
                                    size = 20.dp,
                                    tint = rowColor,
                                )
                            } else if (item.iconComposable != null) {
                                CompositionLocalProvider(LocalContentColor provides rowColor) {
                                    Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                        item.iconComposable.invoke()
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = item.title,
                                    style = IosTypography.body,
                                    color = rowColor,
                                    maxLines = if (item.id.startsWith("desc_line_")) 8 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!item.effectiveSecondary.isNullOrBlank()) {
                                    Text(
                                        text = item.effectiveSecondary!!,
                                        style = IosTypography.caption1,
                                        color = colors.secondaryContent,
                                        maxLines = if (item.id.startsWith("credit_")) 4 else 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (item.effectiveChecked) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_check),
                                    contentDescription = "Selected",
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (item.badge != null) {
                                Text(
                                    text = item.badge,
                                    style = IosTypography.footnote,
                                    color = colors.secondaryContent,
                                )
                            }
                            if (item.effectiveSubItems.isNotEmpty()) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_chevron_right),
                                    contentDescription = "Submenu",
                                    tint = colors.secondaryContent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Anchored floating popup overload for Edit Menu expansion and context menus.
 * Uses full-screen window positioning aligned directly to [anchorBounds] (`externalAnchorBounds`),
 * and morphs its surface bounds & corner radius smoothly using [DropdownMorphSpring] on open & collapse.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FresnelCascadingMenu(
    anchorBounds: Rect?,
    items: List<FresnelMenuItem>,
    title: String,
    expandedDescription: String = "",
    collapsedDescription: String = "",
    onDismiss: () -> Unit,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    headerActions: List<FresnelMenuItem> = emptyList(),
    onTriggerAlphaChanged: ((Float) -> Unit)? = null,
    menuAnchorState: FresnelMenuAnchorState? = null,
    useAccentIcons: Boolean = true,
    centerHorizontally: Boolean = false,
    expandFromAnchor: Alignment.Horizontal? = null,
    forceBelowAnchor: Boolean = false,
    morphFromAnchor: Boolean = true,
    headerContentHeight: Dp = 0.dp,
    viewportBounds: Rect? = null,
    itemHeight: Dp = DefaultMenuItemHeight,
    separatorHeight: Dp = DefaultMenuSeparatorHeight,
    headerContent: (@Composable ColumnScope.(execute: (() -> Unit) -> Unit) -> Unit)? = null,
) {
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val safeViewport = menuSafeViewport(viewportBounds)
    val localMenuAnchor = rememberFresnelMenuAnchorState()
    val sourceAnchor = menuAnchorState ?: localMenuAnchor
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnTriggerAlpha by rememberUpdatedState(onTriggerAlphaChanged)

    var open by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val progress = remember { Animatable(0f) }

    val stack = remember { mutableStateListOf(CascadingMenuLevel(title, headerActions + items)) }
    LaunchedEffect(headerActions, items, title) {
        if (stack.isNotEmpty()) {
            stack[0] = CascadingMenuLevel(title, headerActions + items)
        }
    }
    var isBackwards by remember { mutableStateOf(false) }

    fun closeWithMorph(action: (() -> Unit)? = null) {
        if (!open) return
        pendingAction = action
        open = false
    }

    LaunchedEffect(open) {
        if (open) {
            progress.animateTo(1f, DropdownMorphSpring)
        } else {
            progress.animateTo(0f, DropdownMorphSpring)
            currentOnTriggerAlpha?.invoke(1f)
            currentOnDismiss()
            pendingAction?.invoke()
            pendingAction = null
        }
    }

    LaunchedEffect(progress) {
        snapshotFlow { progress.value }.collect { p ->
            if (morphFromAnchor && anchorBounds != null) {
                val triggerAlpha = (1f - (p / 0.16f).coerceIn(0f, 1f))
                currentOnTriggerAlpha?.invoke(triggerAlpha)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            currentOnTriggerAlpha?.invoke(1f)
        }
    }

    val currentLevel = stack.last()
    val allEntries = currentLevel.items
    val columns = resolveMenuColumns(allEntries)
    val extraCheckWidth = if (columns.checks && columns.icons) MenuCheckWidth + MenuCheckSpacing else 0.dp
    val windowWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }

    val itemHeights by remember(allEntries, itemHeight, density.fontScale) {
        derivedStateOf { allEntries.map { menuRowHeight(itemHeight, it.title, it.effectiveSecondary, density.fontScale) } }
    }
    val longestRowWidth = allEntries.maxOfOrNull {
        textMeasurer.measure(it.title, style = IosTypography.body, maxLines = if ('\n' in it.title) 2 else 1).size.width
    } ?: 0
    val desiredMenuWidth = maxOf(
        if (headerContent != null) 256.dp else PopupMenuWidth,
        with(density) { longestRowWidth.toDp() } + 104.dp + extraCheckWidth,
    ).coerceAtMost((windowWidth - 24.dp).coerceAtLeast(1.dp))

    val headerHeightPx = with(density) {
        if (stack.size == 1 && headerContent != null) {
            if (headerContentHeight > 0.dp) headerContentHeight.roundToPx() else 74.dp.roundToPx()
        } else if (stack.size > 1) {
            42.dp.roundToPx()
        } else 0
    }
    val requestedHeight = with(density) {
        paddedMenuHeight(
            headerHeightPx +
                itemHeights.sumOf { it.roundToPx() } +
                allEntries.count { it.effectiveDividerBefore } * separatorHeight.roundToPx(),
        )
    }

    val resolvedMenuWidth = minOf(desiredMenuWidth, with(density) { safeViewport.width.toDp() })
    val menuHeight = minOf(requestedHeight, with(density) { safeViewport.height.toDp() })
    val targetMenuWidthPx = with(density) { resolvedMenuWidth.roundToPx() }
    val targetMenuHeightPx = with(density) { menuHeight.roundToPx() }
    val horizontalInsetPx = with(density) { 12.dp.roundToPx() }
    val viewportCenterXPx = viewportBounds?.center?.x?.roundToInt()

    var opensAbove by remember { mutableStateOf(false) }
    var resolvedFullScreenMenuOffset by remember { mutableStateOf<IntOffset?>(null) }

    val positionProvider = remember(
        targetMenuHeightPx,
        targetMenuWidthPx,
        horizontalInsetPx,
        safeViewport,
        forceBelowAnchor,
        centerHorizontally,
        viewportCenterXPx,
        expandFromAnchor,
    ) {
        FresnelPopupPositionProvider(
            targetMenuHeightPx = targetMenuHeightPx,
            targetMenuWidthPx = targetMenuWidthPx,
            horizontalInsetPx = horizontalInsetPx,
            viewport = safeViewport,
            forceBelowAnchor = forceBelowAnchor,
            centerHorizontally = centerHorizontally,
            viewportCenterXPx = viewportCenterXPx,
            alignToAnchorStart = expandFromAnchor == Alignment.Start,
            anchorAlignment = expandFromAnchor ?: Alignment.Start,
            onDirectionResolved = { opensAbove = it },
        )
    }

    val fullScreenPositionProvider = remember(positionProvider, anchorBounds) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                parentAnchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val requestedAnchor = anchorBounds?.let {
                    IntRect(it.left.roundToInt(), it.top.roundToInt(), it.right.roundToInt(), it.bottom.roundToInt())
                } ?: parentAnchorBounds
                resolvedFullScreenMenuOffset = positionProvider.calculatePosition(
                    requestedAnchor,
                    windowSize,
                    layoutDirection,
                    popupContentSize,
                )
                return IntOffset.Zero
            }
        }
    }

    val popupProperties = remember(open) {
        PopupProperties(
            focusable = open,
            dismissOnBackPress = open,
            dismissOnClickOutside = open,
            clippingEnabled = false,
        )
    }

    val hostDensity = LocalDensity.current
    val hostColors = LocalGlassColors.current
    val hostAppearance = LocalGlassAppearance.current
    val hostDimensions = LocalGlassDimensions.current
    val hostTextStyles = LocalFresnelTextStyles.current
    val hostLetterSpacing = LocalFresnelLetterSpacing.current
    val hostShapes = LocalFresnelShapes.current
    val hostSpacing = LocalFresnelSpacing.current

    Popup(
        popupPositionProvider = fullScreenPositionProvider,
        onDismissRequest = {
            if (stack.size > 1) {
                isBackwards = true
                stack.removeAt(stack.lastIndex)
            } else {
                closeWithMorph()
            }
        },
        properties = popupProperties,
    ) {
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
        ProvideMenuDragTargets(
            drag = sourceAnchor.dragSelection,
            isReady = { open && progress.value >= 0.5f },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .menuLongPressGestures()
                    .semantics { paneTitle = title },
                contentAlignment = AbsoluteAlignment.TopLeft,
            ) {
                // Full-screen outside click dismiss overlay
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                        ) { closeWithMorph() },
                )

                val menuOffset = resolvedFullScreenMenuOffset
                if (menuOffset != null) {
                    val panelMotion = LocalMenuPanelMotion.current
                    val panelFlex = if (panelMotion != null) {
                        rememberMenuPanelFlex(panelMotion, opensAbove) {
                            open && progress.value >= 0.5f
                        }
                    } else null
                    val menuContentInsetPx = with(density) { 10.dp.toPx() }
                    val selectionLayer = rememberMenuDragSelectionLayer {
                        if (panelFlex == null || progress.value < 0.99f) null
                        else panelFlex.bounds.topLeft + androidx.compose.ui.geometry.Offset(menuContentInsetPx, menuContentInsetPx)
                    }
                    val panelGesture = if (panelMotion != null && open) Modifier.menuPanelDrag(panelMotion) else Modifier

                    val targetRect = Rect(
                        left = menuOffset.x.toFloat(),
                        top = menuOffset.y.toFloat(),
                        right = (menuOffset.x + targetMenuWidthPx).toFloat(),
                        bottom = (menuOffset.y + targetMenuHeightPx).toFloat(),
                    )
                    val effectiveAnchorRect = if (morphFromAnchor && anchorBounds != null && !anchorBounds.isEmpty) {
                        anchorBounds
                    } else {
                        val pivotY = if (opensAbove) targetRect.bottom else targetRect.top
                        Rect(targetRect.left + targetRect.width * 0.1f, pivotY, targetRect.right - targetRect.width * 0.1f, pivotY + 44f)
                    }

                    val p = progress.value
                    val clampedP = p.coerceIn(0f, 1f)
                    val currentLeft = lerp(effectiveAnchorRect.left, targetRect.left, p)
                    val currentTop = lerp(effectiveAnchorRect.top, targetRect.top, p)
                    val currentRight = lerp(effectiveAnchorRect.right, targetRect.right, p)
                    val currentBottom = lerp(effectiveAnchorRect.bottom, targetRect.bottom, p)
                    val currentWidthPx = (currentRight - currentLeft).coerceAtLeast(1f)
                    val currentHeightPx = (currentBottom - currentTop).coerceAtLeast(1f)
                    val anchorRadius = if (morphFromAnchor && anchorBounds != null) 22f else 18f
                    val animatedRadius = lerp(anchorRadius, 34f, clampedP).dp
                    val animatedShape = ContinuousRoundedRectangle(animatedRadius)
                    val contentRevealAlpha = ((p - 0.12f) / 0.64f).coerceIn(0f, 1f)
                    val surfaceAlpha = if (morphFromAnchor && anchorBounds != null) {
                        (p / 0.08f).coerceIn(0f, 1f)
                    } else {
                        (p / 0.25f).coerceIn(0f, 1f)
                    }

                    val useGlass = appearance.liquidGlassEnabled && !appearance.reduceTransparency && isGlassSupported()
                    val resolvedBackdrop = if (backdrop === emptyBackdrop()) null else backdrop
                    val hostContext = LocalContext.current
                    var capturedBlurBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
                    val canCaptureBlur = useGlass && resolvedBackdrop == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

                    LaunchedEffect(canCaptureBlur, targetRect) {
                        if (!canCaptureBlur || capturedBlurBitmap != null || targetRect.width < 16f || targetRect.height < 16f) {
                            return@LaunchedEffect
                        }
                        val window = findHostActivity(hostContext)?.window ?: return@LaunchedEffect
                        val decor = window.decorView
                        if (decor.width <= 0 || decor.height <= 0) return@LaunchedEffect
                        val left = targetRect.left.roundToInt().coerceIn(0, decor.width - 2)
                        val top = targetRect.top.roundToInt().coerceIn(0, decor.height - 2)
                        val right = targetRect.right.roundToInt().coerceIn(left + 1, decor.width)
                        val bottom = targetRect.bottom.roundToInt().coerceIn(top + 1, decor.height)
                        val scale = 8
                        val bw = ((right - left) / scale).coerceIn(16, 96)
                        val bh = ((bottom - top) / scale).coerceIn(16, 160)
                        val rawBmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                        val scope = this
                        runCatching {
                            PixelCopy.request(
                                window,
                                AndroidRect(left, top, right, bottom),
                                rawBmp,
                                { status ->
                                    if (status == PixelCopy.SUCCESS) {
                                        scope.launch {
                                            val blurred = withContext(Dispatchers.Default) {
                                                fastBoxBlurBitmap(rawBmp, radius = 6, passes = 3)
                                            }
                                            if (blurred !== rawBmp && !rawBmp.isRecycled) {
                                                rawBmp.recycle()
                                            }
                                            capturedBlurBitmap = blurred.asImageBitmap()
                                        }
                                    } else {
                                        if (!rawBmp.isRecycled) rawBmp.recycle()
                                    }
                                },
                                Handler(Looper.getMainLooper()),
                            )
                        }.onFailure {
                            if (!rawBmp.isRecycled) rawBmp.recycle()
                        }
                    }

                    val hasCapturedBlur = capturedBlurBitmap != null
                    val frostedTint = if (colors.isDark) {
                        Color(0xFF1C1C22).copy(alpha = if (hasCapturedBlur) 0.72f else 0.92f)
                    } else {
                        Color(0xFFF6F6FA).copy(alpha = if (hasCapturedBlur) 0.74f else 0.94f)
                    }
                    val surfaceMod = if (useGlass && resolvedBackdrop != null) {
                        Modifier.interactiveGlassSurface(
                            shape = animatedShape,
                            backdropOverride = resolvedBackdrop,
                            surfaceTint = frostedTint,
                        )
                    } else if (useGlass) {
                        Modifier.background(frostedTint, animatedShape)
                    } else {
                        Modifier.background(colors.elevatedBackground, animatedShape)
                    }

                    Box(
                        modifier = Modifier
                            .absoluteOffset {
                                IntOffset(currentLeft.roundToInt(), currentTop.roundToInt())
                            }
                            .size(
                                width = with(density) { currentWidthPx.toDp() },
                                height = with(density) { currentHeightPx.toDp() },
                            )
                            .onGloballyPositioned { coords ->
                                val bounds = Rect(
                                    coords.localToScreen(androidx.compose.ui.geometry.Offset.Zero),
                                    androidx.compose.ui.geometry.Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
                                )
                                panelFlex?.bounds = bounds
                            }
                            .graphicsLayer {
                                alpha = surfaceAlpha
                                if (panelFlex != null) {
                                    panelFlex.applyTo(this, contentRevealAlpha)
                                }
                            }
                            .shadow(
                                elevation = (14f * clampedP).dp,
                                shape = animatedShape,
                                ambientColor = Color.Black.copy(alpha = 0.25f),
                                spotColor = Color.Black.copy(alpha = 0.30f),
                            )
                            .clip(animatedShape)
                            .then(surfaceMod)
                            .border(
                                width = 0.5.dp,
                                color = colors.separator.copy(alpha = 0.45f * clampedP),
                                shape = animatedShape,
                            )
                            .then(panelGesture),
                        contentAlignment = AbsoluteAlignment.TopLeft,
                    ) {
                        capturedBlurBitmap?.let { blurredImg ->
                            Image(
                                bitmap = blurredImg,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .let { mod ->
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            mod.blur(26.dp)
                                        } else {
                                            mod
                                        }
                                    },
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(frostedTint),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .requiredWidth(resolvedMenuWidth)
                                .padding(10.dp)
                                .graphicsLayer { alpha = contentRevealAlpha }
                                .then(selectionLayer?.modifier ?: Modifier),
                        ) {
                            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                                MenuDragSelectionContent(selectionLayer) {
                                    val menuScroll = rememberScrollState()
                                    AnimatedContent(
                                        targetState = (stack.size - 1) to currentLevel.title,
                                        transitionSpec = {
                                            if (isBackwards) {
                                                (slideInHorizontally { -it } + fadeIn()) togetherWith
                                                    (slideOutHorizontally { it } + fadeOut())
                                            } else {
                                                (slideInHorizontally { it } + fadeIn()) togetherWith
                                                    (slideOutHorizontally { -it } + fadeOut())
                                            }
                                        },
                                        label = "FresnelAnchoredCascadingTransition",
                                    ) { _ ->
                                        val level = currentLevel
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .verticalScroll(menuScroll, enabled = open && menuScroll.maxValue > 0),
                                        ) {
                                            if (stack.size == 1 && headerContent != null) {
                                                headerContent { action ->
                                                    closeWithMorph(action)
                                                }
                                            }

                                            if (stack.size > 1) {
                                                val backHighlight = rememberMenuItemHighlight()
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(ContinuousRoundedRectangle(14.dp))
                                                        .menuDragTarget(open, {
                                                            isBackwards = true
                                                            stack.removeAt(stack.lastIndex)
                                                        }, Capsule()) { backHighlight.pressProgress }
                                                        .clickable(
                                                            enabled = open,
                                                            interactionSource = null,
                                                            indication = null,
                                                            role = Role.Button,
                                                            onClick = {
                                                                isBackwards = true
                                                                stack.removeAt(stack.lastIndex)
                                                            },
                                                        )
                                                        .then(if (open) backHighlight.gestureModifier else Modifier)
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.solar_chevron_left),
                                                        contentDescription = "Back",
                                                        tint = colors.accent,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = level.title,
                                                        style = IosTypography.subheadline,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.accent,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                FresnelPopupSeparator(height = separatorHeight)
                                            }

                                            level.items.forEach { item ->
                                                if (item.effectiveDividerBefore) {
                                                    FresnelPopupSeparator(height = separatorHeight)
                                                }
                                                val rowHighlight = rememberMenuItemHighlight()
                                                val sub = item.effectiveSubItems
                                                val rowColor = when {
                                                    !item.enabled -> colors.tertiaryContent
                                                    item.effectiveDestructive -> colors.destructive
                                                    else -> colors.content
                                                }
                                                val iconTint = when {
                                                    !item.enabled -> colors.tertiaryContent
                                                    item.effectiveDestructive -> colors.destructive
                                                    useAccentIcons -> colors.accent
                                                    else -> colors.content
                                                }
                                                val rowHeight = menuRowHeight(itemHeight, item.title, item.effectiveSecondary, density.fontScale)
                                                val clickAction: () -> Unit = {
                                                    if (sub.isNotEmpty()) {
                                                        isBackwards = false
                                                        stack.add(CascadingMenuLevel(item.title, sub))
                                                    } else {
                                                        closeWithMorph { item.onClick?.invoke() }
                                                    }
                                                }
                                                CompositionLocalProvider(
                                                    LocalMenuItemAutoNavigationDelayMillis provides 500L.takeIf { sub.isNotEmpty() },
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = rowHeight)
                                                            .clip(Capsule())
                                                            .menuDragTarget(open && item.enabled, clickAction, Capsule()) {
                                                                rowHighlight.pressProgress
                                                            }
                                                            .then(
                                                                if (open && item.enabled) {
                                                                    Modifier
                                                                        .clickable(
                                                                            interactionSource = null,
                                                                            indication = null,
                                                                            role = Role.Button,
                                                                            onClick = clickAction,
                                                                        )
                                                                        .then(
                                                                            if (sub.isNotEmpty()) {
                                                                                Modifier.menuLongPressTarget(rowHighlight, clickAction)
                                                                            } else {
                                                                                rowHighlight.gestureModifier
                                                                            },
                                                                        )
                                                                } else Modifier,
                                                            )
                                                            .padding(horizontal = MenuHorizontalInset),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        if (columns.checks) {
                                                            Box(
                                                                modifier = Modifier.width(MenuCheckWidth),
                                                                contentAlignment = Alignment.CenterStart,
                                                            ) {
                                                                if (item.effectiveChecked) {
                                                                    Icon(
                                                                        painter = painterResource(R.drawable.solar_check),
                                                                        contentDescription = "Selected",
                                                                        tint = colors.content,
                                                                        modifier = Modifier.size(16.dp),
                                                                    )
                                                                }
                                                            }
                                                            Spacer(Modifier.width(MenuCheckSpacing))
                                                        }

                                                        if (columns.icons && (item.iconRes != null || item.systemName != null || item.iconComposable != null)) {
                                                            Box(
                                                                modifier = Modifier.width(MenuIconSize),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                when {
                                                                    item.iconRes != null -> Icon(
                                                                        painter = painterResource(item.iconRes),
                                                                        contentDescription = null,
                                                                        tint = iconTint,
                                                                        modifier = Modifier.size(MenuIconSize),
                                                                    )
                                                                    item.systemName != null -> SfIcon(
                                                                        systemName = item.systemName,
                                                                        size = MenuIconSize,
                                                                        tint = iconTint,
                                                                    )
                                                                    item.iconComposable != null -> CompositionLocalProvider(LocalContentColor provides iconTint) {
                                                                        item.iconComposable.invoke()
                                                                    }
                                                                }
                                                            }
                                                            Spacer(Modifier.width(12.dp))
                                                        }

                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                                        ) {
                                                            Text(
                                                                text = item.title,
                                                                style = IosTypography.body,
                                                                color = rowColor,
                                                                maxLines = if ('\n' in item.title) 2 else 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                            if (!item.effectiveSecondary.isNullOrBlank()) {
                                                                Text(
                                                                    text = item.effectiveSecondary!!,
                                                                    style = IosTypography.caption1,
                                                                    color = colors.secondaryContent,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                        }

                                                        if (item.badge != null) {
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                text = item.badge,
                                                                style = IosTypography.footnote,
                                                                color = colors.secondaryContent,
                                                            )
                                                        }

                                                        if (sub.isNotEmpty()) {
                                                            Spacer(Modifier.width(6.dp))
                                                            Icon(
                                                                painter = painterResource(R.drawable.solar_chevron_right),
                                                                contentDescription = if (expandedDescription.isNotBlank()) expandedDescription else "Submenu",
                                                                tint = colors.secondaryContent,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun FresnelPopupSeparator(
    modifier: Modifier = Modifier,
    height: Dp = DefaultMenuSeparatorHeight,
    horizontalInset: Dp = MenuHorizontalInset,
) {
    val color = LocalGlassColors.current.content.copy(alpha = 0.16f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        HorizontalDivider(
            modifier = Modifier
                .padding(horizontal = horizontalInset)
                .graphicsLayer {
                    blendMode = BlendMode.Luminosity
                    compositingStrategy = CompositingStrategy.Offscreen
                },
            thickness = 0.5.dp,
            color = color,
        )
    }
}
