package com.gumlaybeg.nimbletune.ui.fresnel

import android.os.Build
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlin.math.roundToInt

/** Lens body height in horizontal orientation; selection widgets taller than this suppress the loupe. */
internal val FresnelLoupeBodyHeight: Dp = 85.dp

@Immutable
data class FresnelTextSelectionLabels(
    val cut: String = "Cut",
    val copy: String = "Copy",
    val paste: String = "Paste",
    val selectAll: String = "Select All",
    val autofill: String = "AutoFill",
    val more: String = "More",
    val expanded: String = "Expanded",
    val collapsed: String = "Collapsed",
)

@Stable
class FresnelTextEditingHost(val windowView: View? = null) {
    var coordinates by mutableStateOf<LayoutCoordinates?>(null)
    internal var active by mutableStateOf<FresnelTextEditor?>(null)
    var menuOwnsFocus by mutableStateOf(false)
    var selectionRect by mutableStateOf<Rect?>(null)
    var isMenuVisible by mutableStateOf(false)
    var onCut: (() -> Unit)? = null
    var onCopy: (() -> Unit)? = null
    var onPaste: (() -> Unit)? = null
    var onSelectAll: (() -> Unit)? = null

    internal fun activate(editor: FresnelTextEditor) {
        if (active !== editor) active?.dismiss()
        active = editor
    }
}

val LocalFresnelTextEditingHost = staticCompositionLocalOf<FresnelTextEditingHost?> { null }

@Composable
internal fun rememberFresnelTextEditingHost(): FresnelTextEditingHost {
    val windowView = LocalView.current.rootView
    return remember(windowView) { FresnelTextEditingHost(windowView) }
}

private data class LegacySelectionRequest(
    val bounds: Rect,
    val cut: (() -> Unit)?,
    val copy: (() -> Unit)?,
    val paste: (() -> Unit)?,
    val selectAll: (() -> Unit)?,
)

private class FresnelSelectionToolbar : TextToolbar {
    var request by mutableStateOf<LegacySelectionRequest?>(null)
        private set

    override val status: TextToolbarStatus
        get() = if (request != null) TextToolbarStatus.Shown else TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        request = LegacySelectionRequest(
            bounds = rect,
            cut = onCutRequested,
            copy = onCopyRequested,
            paste = onPasteRequested,
            selectAll = onSelectAllRequested,
        )
    }

    override fun hide() {
        request = null
    }
}

/**
 * Top-level container hosting Apple's compact Edit Menu, expanded cascading actions,
 * lollipop selection handles, and magnifier loupe inside [FresnelTextSelectionHost].
 */
@Composable
fun FresnelTextSelectionHost(
    modifier: Modifier = Modifier,
    labels: FresnelTextSelectionLabels = FresnelTextSelectionLabels(),
    additionalItems: List<FresnelMenuItem> = emptyList(),
    backdrop: Backdrop = LocalGlassBackdrop.current,
    content: @Composable () -> Unit,
) {
    val toolbar = remember { FresnelSelectionToolbar() }
    val editingHost = rememberFresnelTextEditingHost()
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    var toolbarBounds by remember { mutableStateOf<Rect?>(null) }
    var retainedBounds by remember { mutableStateOf<Rect?>(null) }
    var retainedPrimary by remember { mutableStateOf<List<FresnelMenuItem>>(emptyList()) }
    var retainedAdditional by remember { mutableStateOf<List<FresnelMenuItem>>(emptyList()) }
    val colors = LocalGlassColors.current
    val hostBackdrop = rememberLayerBackdrop()

    DisposableEffect(toolbar) { onDispose { toolbar.hide() } }

    val selectionColors = remember(colors.accent) {
        TextSelectionColors(
            handleColor = colors.accent,
            backgroundColor = colors.accent.copy(alpha = 0.24f),
        )
    }

    CompositionLocalProvider(
        LocalFresnelTextEditingHost provides editingHost,
        LocalTextToolbar provides toolbar,
        LocalTextSelectionColors provides selectionColors,
    ) {
        Box(
            modifier = modifier
                .onGloballyPositioned {
                    coordinates = it
                    editingHost.coordinates = it
                }
                .pointerInput(toolbar) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (toolbar.status == TextToolbarStatus.Shown) {
                            val point = coordinates?.takeIf { it.isAttached }?.localToScreen(down.position)
                            if (point != null && toolbarBounds?.contains(point) != true) toolbar.hide()
                        }
                    }
                },
        ) {
            val needBackdrop = editingHost.active != null || toolbar.status == TextToolbarStatus.Shown
            Box(
                modifier = if (needBackdrop) Modifier.layerBackdrop(hostBackdrop) else Modifier,
            ) {
                content()
            }

            FresnelTextEditingOverlay(
                host = editingHost,
                hostBackdrop = hostBackdrop,
                modifier = Modifier.matchParentSize(),
            )

            val activeReq = toolbar.request
            val root = if (activeReq != null) coordinates?.takeIf { it.isAttached } else null
            val activePresentation = if (root != null && activeReq != null) {
                val editingBounds = editingHost.active?.takeIf { it.chromeVisible }?.selectionBounds()
                val screenBounds = editingBounds ?: run {
                    val b = activeReq.bounds
                    val owner = root.findRootCoordinates()
                    Rect(owner.localToScreen(b.topLeft), owner.localToScreen(b.bottomRight))
                }
                val actions = buildList {
                    activeReq.cut?.let { cb ->
                        add(FresnelMenuItem(title = labels.cut, systemName = "scissors", onClick = { cb(); toolbar.hide() }))
                    }
                    activeReq.copy?.let { cb ->
                        add(FresnelMenuItem(title = labels.copy, systemName = "document.on.document", onClick = { cb(); toolbar.hide() }))
                    }
                    activeReq.paste?.let { cb ->
                        add(FresnelMenuItem(title = labels.paste, systemName = "document.on.clipboard", onClick = { cb(); toolbar.hide() }))
                    }
                    activeReq.selectAll?.let { cb ->
                        add(FresnelMenuItem(title = labels.selectAll, systemName = "square.dashed", onClick = { cb() }))
                    }
                }
                val primary = actions.take(3)
                val remaining = actions.drop(3) + additionalItems
                Triple(screenBounds, primary, remaining)
            } else null

            SideEffect {
                editingHost.isMenuVisible = activePresentation != null
                if (activePresentation != null) {
                    retainedBounds = activePresentation.first
                    retainedPrimary = activePresentation.second
                    retainedAdditional = activePresentation.third
                    editingHost.selectionRect = activePresentation.first
                }
            }

            val shownBounds = activePresentation?.first ?: retainedBounds
            val shownPrimary = activePresentation?.second ?: retainedPrimary
            val shownAdditional = activePresentation?.third ?: retainedAdditional

            if (shownBounds != null && (shownPrimary.isNotEmpty() || shownAdditional.isNotEmpty())) {
                FresnelTextSelectionMenu(
                    selectionBounds = shownBounds,
                    primaryActions = shownPrimary,
                    additionalItems = shownAdditional,
                    onDismiss = toolbar::hide,
                    modifier = Modifier.matchParentSize(),
                    labels = labels,
                    backdrop = if (backdrop === emptyBackdrop()) hostBackdrop else backdrop,
                    onToolbarBoundsChanged = { toolbarBounds = it },
                    expanded = activePresentation != null,
                    onClosed = {
                        if (toolbar.status == TextToolbarStatus.Hidden) {
                            retainedBounds = null
                            retainedPrimary = emptyList()
                            retainedAdditional = emptyList()
                            toolbarBounds = null
                            editingHost.selectionRect = null
                        }
                    },
                )
            }
        }
    }
}

private val TextSelectionToolbarScaleSpec = tween<Float>(
    durationMillis = 180,
    easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
)

private fun editingOverlayTop(
    anchor: Rect,
    viewport: Rect,
    overlayHeight: Float,
    spacing: Float,
    preferAbove: Boolean,
): Float {
    val above = anchor.top - spacing - overlayHeight
    val below = anchor.bottom + spacing
    val aboveFits = above >= viewport.top && above + overlayHeight <= viewport.bottom
    val belowFits = below >= viewport.top && below + overlayHeight <= viewport.bottom
    val aboveSpace = (anchor.top - spacing - viewport.top).coerceAtLeast(0f)
    val belowSpace = (viewport.bottom - anchor.bottom - spacing).coerceAtLeast(0f)
    val useAbove = when {
        preferAbove && aboveFits -> true
        !preferAbove && belowFits -> false
        aboveFits -> true
        belowFits -> false
        aboveSpace == belowSpace -> preferAbove
        else -> aboveSpace > belowSpace
    }
    val maximumTop = (viewport.bottom - overlayHeight).coerceAtLeast(viewport.top)
    return (if (useAbove) above else below).coerceIn(viewport.top, maximumTop)
}

/**
 * Apple's compact Liquid Glass Edit Menu (Cut, Copy, Paste, Select All) with expandable More menu.
 */
@Composable
fun FresnelTextSelectionMenu(
    selectionBounds: Rect,
    primaryActions: List<FresnelMenuItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    additionalItems: List<FresnelMenuItem> = emptyList(),
    labels: FresnelTextSelectionLabels = FresnelTextSelectionLabels(),
    backdrop: Backdrop = LocalGlassBackdrop.current,
    onToolbarBoundsChanged: ((Rect) -> Unit)? = null,
    expanded: Boolean = true,
    onClosed: () -> Unit = {},
) {
    val scale = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(expanded) }
    var toolbarSize by remember { mutableStateOf(IntSize.Zero) }
    val latestOnClosed by rememberUpdatedState(onClosed)
    val hasActions = primaryActions.isNotEmpty() || additionalItems.isNotEmpty()
    val measured = toolbarSize != IntSize.Zero

    LaunchedEffect(expanded, measured, hasActions) {
        if (expanded && hasActions) {
            visible = true
            if (measured) scale.animateTo(1f, TextSelectionToolbarScaleSpec)
        } else {
            scale.animateTo(0f, TextSelectionToolbarScaleSpec)
            visible = false
            latestOnClosed()
        }
    }
    if (!visible || !hasActions) return

    val density = LocalDensity.current
    val colors = LocalGlassColors.current
    val menuAnchor = rememberFresnelMenuAnchorState()
    var moreExpanded by remember { mutableStateOf(false) }
    var triggerAlpha by remember { mutableFloatStateOf(1f) }
    var rootCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    var toolbarBounds by remember { mutableStateOf<Rect?>(null) }
    val editingHost = LocalFresnelTextEditingHost.current
    val safeInsets = WindowInsets.fresnelSafeDrawing.union(WindowInsets.ime)
    val layoutDirection = LocalLayoutDirection.current
    val windowSize = LocalWindowInfo.current.containerSize

    DisposableEffect(expanded, moreExpanded) {
        val ownsFocus = expanded && moreExpanded
        editingHost?.menuOwnsFocus = ownsFocus
        onDispose { if (ownsFocus) editingHost?.menuOwnsFocus = false }
    }
    LaunchedEffect(expanded) {
        if (!expanded) {
            moreExpanded = false
            triggerAlpha = 1f
        }
    }
    BackHandler(enabled = expanded && !moreExpanded, onBack = onDismiss)

    BoxWithConstraints(
        modifier
            .onGloballyPositioned { rootCoordinates = it },
    ) {
        val root = rootCoordinates?.takeIf { it.isAttached } ?: return@BoxWithConstraints
        val topLeft = root.screenToLocal(selectionBounds.topLeft)
        val bottomRight = root.screenToLocal(selectionBounds.bottomRight)
        val bounds = Rect(topLeft, bottomRight)
        val inset = with(density) { 12.dp.toPx() }
        val width = toolbarSize.width.toFloat()
        val height = with(density) { 44.dp.toPx() }
        val windowWidth = with(density) { maxWidth.toPx() }
        val windowHeight = with(density) { maxHeight.toPx() }
        val safeViewport = Rect(
            root.windowToLocal(Offset(safeInsets.getLeft(density, layoutDirection).toFloat(), safeInsets.getTop(density).toFloat())),
            root.windowToLocal(
                Offset(
                    (windowSize.width - safeInsets.getRight(density, layoutDirection)).toFloat(),
                    (windowSize.height - safeInsets.getBottom(density)).toFloat(),
                ),
            ),
        ).intersect(Rect(0f, 0f, windowWidth, windowHeight))
        val viewport = Rect(
            safeViewport.left + inset,
            safeViewport.top + inset,
            (safeViewport.right - inset).coerceAtLeast(safeViewport.left + inset),
            (safeViewport.bottom - inset).coerceAtLeast(safeViewport.top + inset),
        )
        val left = bounds.left.coerceIn(viewport.left, (viewport.right - width).coerceAtLeast(viewport.left))
        val top = editingOverlayTop(bounds, viewport, height, with(density) { 8.dp.toPx() }, preferAbove = false)
        val position by animateOffsetAsState(
            Offset(left, top),
            spring(dampingRatio = 0.85f, stiffness = 420f),
            label = "FresnelTextSelectionMenuPosition",
        )
        val shape = ContinuousRoundedRectangle(34.dp)

        GlassSurface(
            modifier = Modifier
                .absoluteOffset {
                    IntOffset(
                        position.x.coerceIn(viewport.left, (viewport.right - width).coerceAtLeast(viewport.left)).roundToInt(),
                        position.y.coerceIn(viewport.top, (viewport.bottom - height).coerceAtLeast(viewport.top)).roundToInt(),
                    )
                }
                .onSizeChanged { toolbarSize = it }
                .onGloballyPositioned {
                    toolbarBounds = Rect(
                        it.localToWindow(Offset.Zero),
                        Size(it.size.width.toFloat(), it.size.height.toFloat()),
                    )
                    onToolbarBoundsChanged?.invoke(
                        Rect(
                            it.localToScreen(Offset.Zero),
                            Size(it.size.width.toFloat(), it.size.height.toFloat()),
                        )
                    )
                }
                .graphicsLayer {
                    val toolbarLeft = position.x.coerceIn(viewport.left, (viewport.right - width).coerceAtLeast(viewport.left)).roundToInt()
                    val toolbarTop = position.y.coerceIn(viewport.top, (viewport.bottom - height).coerceAtLeast(viewport.top)).roundToInt()
                    val anchorY = if (toolbarTop >= bounds.center.y) bounds.bottom else bounds.top
                    transformOrigin = TransformOrigin(
                        (bounds.left - toolbarLeft) / size.width.coerceAtLeast(1f),
                        (anchorY - toolbarTop) / size.height.coerceAtLeast(1f),
                    )
                    scaleX = scale.value
                    scaleY = scale.value
                    alpha = scale.value * triggerAlpha
                }
                .border(
                    width = if (triggerAlpha <= 0.01f) 0.dp else 0.5.dp,
                    color = if (triggerAlpha <= 0.01f) Color.Transparent else colors.separator.copy(alpha = 0.45f * triggerAlpha),
                    shape = shape,
                )
                .fresnelMenuAnchor(menuAnchor),
            backdrop = backdrop,
            shape = shape,
            material = NavigationGlassMaterial.RegularMedium,
        ) {
            Row(
                Modifier
                    .height(44.dp)
                    .padding(start = 18.dp, end = if (additionalItems.isEmpty()) 18.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                primaryActions.forEachIndexed { index, action ->
                    if (index > 0) {
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(18.dp)
                                .background(colors.content.copy(alpha = 0.18f)),
                        )
                    }
                    Box(
                        Modifier
                            .height(44.dp)
                            .clip(ContinuousRoundedRectangle(20.dp))
                            .clickable(
                                enabled = expanded && !moreExpanded && action.enabled,
                                interactionSource = null,
                                indication = null,
                                role = Role.Button,
                                onClick = { action.onClick?.invoke() },
                            )
                            .padding(
                                start = if (index > 0) 14.dp else 0.dp,
                                end = if (additionalItems.isNotEmpty() || index < primaryActions.lastIndex) 14.dp else 0.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            action.title,
                            style = IosTypography.subheadline.copy(
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                letterSpacing = FresnelTheme.letterSpacing((-0.4).sp),
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.content.copy(alpha = if (action.enabled) 1f else 0.45f),
                            maxLines = 1,
                        )
                    }
                }
                if (additionalItems.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(ContinuousRoundedRectangle(18.dp))
                            .background(if (colors.isDark) Color(0xFF373737) else Color(0xFFEDEDED))
                            .clickable(
                                enabled = expanded && !moreExpanded,
                                interactionSource = null,
                                indication = null,
                                role = Role.Button,
                            ) {
                                editingHost?.menuOwnsFocus = true
                                moreExpanded = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon("chevron.right", labels.more, size = 16.dp, tint = colors.content)
                    }
                }
            }
        }

        if (expanded && moreExpanded && toolbarBounds != null) {
            FresnelCascadingMenu(
                anchorBounds = toolbarBounds,
                items = additionalItems.mapIndexed { index, item ->
                    if (index == 0 && primaryActions.isNotEmpty()) item.copy(separatorBefore = false, isDividerBefore = false) else item
                },
                title = labels.more,
                expandedDescription = labels.expanded,
                collapsedDescription = labels.collapsed,
                onDismiss = { moreExpanded = false },
                onTriggerAlphaChanged = { triggerAlpha = it },
                backdrop = backdrop,
                menuAnchorState = menuAnchor,
                useAccentIcons = false,
                expandFromAnchor = Alignment.Start,
                viewportBounds = Rect(root.localToWindow(safeViewport.topLeft), root.localToWindow(safeViewport.bottomRight)),
                itemHeight = 40.dp,
                separatorHeight = 21.dp,
                headerContentHeight = if (primaryActions.isEmpty()) 0.dp else 77.dp,
                headerContent = if (primaryActions.isEmpty()) null else { execute ->
                    TextSelectionQuickActions(primaryActions) { act -> execute { act.onClick?.invoke() } }
                    Box(Modifier.fillMaxWidth().height(21.dp), contentAlignment = Alignment.Center) {
                        HorizontalDivider(Modifier.padding(horizontal = 6.dp), thickness = 1.dp, color = colors.content.copy(alpha = 0.1f))
                    }
                },
            )
        }
    }
}

/** Overload with explicit callback arguments. */
@Composable
fun FresnelTextSelectionMenu(
    selectionBounds: Rect,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCut: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
    onPaste: (() -> Unit)? = null,
    onSelectAll: (() -> Unit)? = null,
    labels: FresnelTextSelectionLabels = FresnelTextSelectionLabels(),
) {
    val actions = remember(onCut, onCopy, onPaste, onSelectAll, labels) {
        buildList {
            onCut?.let { cb -> add(FresnelMenuItem(title = labels.cut, systemName = "scissors", onClick = { cb(); onDismiss() })) }
            onCopy?.let { cb -> add(FresnelMenuItem(title = labels.copy, systemName = "document.on.document", onClick = { cb(); onDismiss() })) }
            onPaste?.let { cb -> add(FresnelMenuItem(title = labels.paste, systemName = "document.on.clipboard", onClick = { cb(); onDismiss() })) }
            onSelectAll?.let { cb -> add(FresnelMenuItem(title = labels.selectAll, systemName = "square.dashed", onClick = { cb(); onDismiss() })) }
        }
    }
    FresnelTextSelectionMenu(
        selectionBounds = selectionBounds,
        primaryActions = actions.take(3),
        onDismiss = onDismiss,
        modifier = modifier,
        additionalItems = actions.drop(3),
        labels = labels,
    )
}

@Composable
private fun TextSelectionQuickActions(
    actions: List<FresnelMenuItem>,
    onClick: (FresnelMenuItem) -> Unit,
) {
    val colors = LocalGlassColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(56.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        actions.forEach { action ->
            val shape = ContinuousRoundedRectangle(18.dp)
            Column(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(shape)
                    .fresnelInteractiveSurface(shape = shape, enabled = action.enabled)
                    .clickable(
                        enabled = action.enabled,
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                    ) { onClick(action) }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(22.dp), contentAlignment = Alignment.Center) {
                    when {
                        action.iconRes != null -> androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(action.iconRes), null, modifier = Modifier.size(20.dp), tint = colors.content)
                        action.systemName != null -> SfIcon(action.systemName, null, size = 20.dp, tint = colors.content)
                        action.iconComposable != null -> CompositionLocalProvider(LocalContentColor provides colors.content) {
                            action.iconComposable.invoke()
                        }
                    }
                }
                Text(
                    action.title,
                    style = IosTypography.caption1.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight(510)),
                    color = colors.content.copy(alpha = if (action.enabled) 1f else 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 1:1 Apple Cupertino text input field with continuous corner styling,
 * window-local selection handles, magnifier loupe tracking, and TextFieldValue support.
 */
@Composable
fun FresnelEditableText(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    placeholderContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = IosTypography.body,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorBrush: Brush = SolidColor(LocalGlassColors.current.accent),
    focusRequester: FocusRequester? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    decorationBox: (@Composable (innerTextField: @Composable () -> Unit) -> Unit)? = null,
) {
    require(maxLines > 0) { "maxLines must be positive." }
    val colors = LocalGlassColors.current
    val resolvedStyle = if (textStyle.color == Color.Unspecified) textStyle.copy(color = colors.content) else textStyle
    val baseMod = modifier
        .swipeBackExcluded(enabled)
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)

    val host = LocalFresnelTextEditingHost.current
    val view = LocalView.current

    val composedDecoration: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { innerField ->
        val innerRow: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.text.isEmpty()) {
                        if (placeholderContent != null) {
                            CompositionLocalProvider(LocalContentColor provides colors.tertiaryContent) {
                                placeholderContent()
                            }
                        } else if (!placeholder.isNullOrBlank()) {
                            Text(
                                text = placeholder,
                                style = resolvedStyle,
                                color = colors.tertiaryContent,
                            )
                        }
                    }
                    innerField()
                }
                if (trailingIcon != null) {
                    trailingIcon()
                }
            }
        }
        if (decorationBox != null) decorationBox(innerRow) else innerRow()
    }

    if (host == null || (host.windowView != null && host.windowView !== view.rootView)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = baseMod,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = resolvedStyle,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            onTextLayout = onTextLayout,
            cursorBrush = cursorBrush,
            decorationBox = composedDecoration,
        )
        return
    }

    val realWindow = LocalWindowInfo.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val bringIntoView = remember { BringIntoViewRequester() }
    val toolbar = LocalTextToolbar.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val editor = remember(host, scrollState, toolbar, clipboard) {
        FresnelTextEditor(host, scope, scrollState, toolbar, clipboard, value)
    }
    val hiddenNativeChrome = remember(realWindow) {
        object : WindowInfo by realWindow {
            override val isWindowFocused: Boolean get() = false
        }
    }
    val offsetMapping = remember(value.annotatedString, visualTransformation) {
        visualTransformation.filter(value.annotatedString).offsetMapping
    }

    SideEffect {
        if (editor.value.text != value.text) {
            editor.showHandles = false
            editor.dismissMenu()
        }
        editor.value = value
        editor.change = onValueChange
        editor.mapping = offsetMapping
        editor.enabled = enabled
        editor.readOnly = readOnly
        editor.password = visualTransformation is PasswordVisualTransformation
        editor.realWindowFocused = realWindow.isWindowFocused
        editor.density = density
        editor.singleLine = singleLine
        editor.reverseScroll = singleLine && layoutDirection == LayoutDirection.Rtl
    }

    DisposableEffect(editor) {
        onDispose {
            editor.dismiss()
            if (host.active === editor) host.active = null
        }
    }
    LaunchedEffect(editor, enabled, editor.focused, realWindow.isWindowFocused, host.menuOwnsFocus) {
        val ownedMenu = host.menuOwnsFocus && host.active === editor
        if (!enabled) editor.dismiss()
        else if (!ownedMenu && (!editor.focused || !realWindow.isWindowFocused)) {
            withFrameNanos { }
            if (!editor.chromeVisible) editor.dismiss()
        }
    }
    LaunchedEffect(editor, singleLine) {
        editor.dismiss()
        scrollState.scrollTo(0)
    }
    LaunchedEffect(editor, value.text, value.selection, editor.focused) {
        editor.blink = true
        while (isActive && editor.focused) {
            delay(500)
            editor.blink = !editor.blink
        }
    }
    LaunchedEffect(editor, value.text, value.selection, editor.layout, editor.focused, editor.viewportSize, singleLine) {
        if (editor.focused && enabled && editor.pointerScreen == null) {
            withFrameNanos { }
            editor.cursorRect(value.selection.end)?.let { bringIntoView.bringIntoView(it) }
        }
    }
    LaunchedEffect(editor, editor.draggingHandle) {
        while (isActive && editor.draggingHandle != null && editor.chromeVisible) {
            withFrameNanos { }
            editor.scrollAtEdge()
        }
    }

    val fieldModifier = baseMod
        .onFocusChanged {
            editor.focused = it.isFocused
            if (it.isFocused) host.activate(editor) else if (!host.menuOwnsFocus) editor.dismiss()
        }
        .onGloballyPositioned { editor.decoration = it }
        .pointerInput(editor) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (!editor.enabled || down.type == PointerType.Mouse) return@awaitEachGesture
                editor.beginTouch()
                var finishedNormally = false
                try {
                    var point = down.position
                    var movedBeforeLongPress = false
                    val completed = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                            point = change.position
                            if (!change.pressed) return@withTimeoutOrNull true
                            if ((point - down.position).getDistance() > viewConfiguration.touchSlop) {
                                movedBeforeLongPress = true
                                return@withTimeoutOrNull true
                            }
                        }
                        @Suppress("UNREACHABLE_CODE") true
                    }
                    if (completed == null) {
                        editor.decoration?.let { editor.updatePointer(it.localToScreen(point)) }
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            editor.decoration?.let { editor.updatePointer(it.localToScreen(change.position)) }
                        }
                    }
                    editor.pointerScreen = null
                    editor.magnifierSource = null
                    editor.finishTouch(showHandles = !movedBeforeLongPress, showMenu = completed == null)
                    finishedNormally = true
                } finally {
                    if (!finishedNormally) editor.cancelTouch()
                }
            }
        }

    CompositionLocalProvider(
        LocalWindowInfo provides hiddenNativeChrome,
        LocalTextToolbar provides editor.legacyAdapter,
        LocalTextSelectionColors provides TextSelectionColors(colors.accent, colors.accent.copy(alpha = 0.22f)),
    ) {
        BasicTextField(
            value = value,
            onValueChange = { next ->
                val textEdited = editor.value.text != next.text
                editor.value = next
                if (!editor.touching && editor.draggingHandle == null) {
                    if (textEdited) {
                        editor.showHandles = false
                        editor.dismissMenu()
                    } else {
                        editor.showHandles = !next.selection.collapsed
                    }
                }
                onValueChange(next)
            },
            modifier = fieldModifier,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = resolvedStyle,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
            visualTransformation = visualTransformation,
            onTextLayout = { editor.layout = it; onTextLayout(it) },
            cursorBrush = SolidColor(Color.Transparent),
            decorationBox = { nativeInner ->
                composedDecoration {
                    val textMeasurer = rememberTextMeasurer()
                    val maximumHeight = if (!singleLine && maxLines != Int.MAX_VALUE) {
                        remember(resolvedStyle, density, maxLines, textMeasurer) {
                            val paragraph = textMeasurer.measure(
                                AnnotatedString("HHHHHHHHHH\nHHHHHHHHHH\nHHHHHHHHHH"),
                                style = resolvedStyle,
                            ).multiParagraph
                            val height = paragraph.getLineHeight(0) +
                                paragraph.getLineHeight(1) * maxOf(maxLines - 2, 0) +
                                paragraph.getLineHeight(2) * minOf(maxLines - 1, 1)
                            with(density) { height.roundToInt().toDp() }
                        }
                    } else Dp.Infinity
                    BoxWithConstraints(Modifier.heightIn(max = maximumHeight), propagateMinConstraints = true) {
                        val minimumWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
                        val minimumHeight = constraints.minHeight
                        val scrolling = if (singleLine) Modifier.horizontalScroll(scrollState) else Modifier.verticalScroll(scrollState)
                        Box(
                            Modifier
                                .onGloballyPositioned(editor::updateViewportCoordinates)
                                .then(scrolling),
                            propagateMinConstraints = true,
                        ) {
                            Box(
                                Modifier
                                    .layout { measurable, incoming ->
                                        val contentConstraints = if (singleLine) {
                                            incoming.copy(minWidth = minimumWidth, maxWidth = Constraints.Infinity)
                                        } else {
                                            incoming.copy(minWidth = minimumWidth, minHeight = minimumHeight, maxHeight = Constraints.Infinity)
                                        }
                                        val placeable = measurable.measure(contentConstraints)
                                        layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                                    }
                                    .onGloballyPositioned(editor::updateContentCoordinates)
                                    .bringIntoViewRequester(bringIntoView)
                                    .drawWithContent {
                                        drawContent()
                                        if (editor.chromeVisible && !readOnly && value.selection.collapsed && (editor.blink || editor.touching)) {
                                            editor.cursorRect(value.selection.end)?.let { rect ->
                                                drawRect(
                                                    cursorBrush,
                                                    Offset(rect.left, rect.top),
                                                    Size(2.dp.toPx(), rect.height),
                                                )
                                            }
                                        }
                                    },
                            ) {
                                nativeInner()
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
fun FresnelEditableText(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    placeholderContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = IosTypography.body,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorBrush: Brush = SolidColor(LocalGlassColors.current.accent),
    focusRequester: FocusRequester? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    var owned by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var lastText by remember(value) { mutableStateOf(value) }
    val current = if (owned.text == value) owned else owned.copy(text = value, selection = TextRange(value.length))
    SideEffect { if (owned != current) owned = current }

    FresnelEditableText(
        value = current,
        onValueChange = { next ->
            owned = next
            if (next.text != lastText) {
                lastText = next.text
                onValueChange(next.text)
            }
        },
        modifier = modifier,
        placeholder = placeholder,
        placeholderContent = placeholderContent,
        singleLine = singleLine,
        maxLines = maxLines,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = cursorBrush,
        focusRequester = focusRequester,
        trailingIcon = trailingIcon,
        onTextLayout = onTextLayout,
    )
}

@Composable
fun FresnelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
) {
    FresnelEditableText(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        singleLine = singleLine,
        enabled = enabled,
    )
}

@Suppress("DEPRECATION")
internal class FresnelTextEditor(
    val host: FresnelTextEditingHost,
    private val scope: CoroutineScope,
    private val scroll: ScrollState,
    private val toolbar: TextToolbar,
    private val clipboard: ClipboardManager,
    initial: TextFieldValue,
) {
    var value by mutableStateOf(initial)
    var layout by mutableStateOf<TextLayoutResult?>(null)
    var coordinates: LayoutCoordinates? = null
    var decoration: LayoutCoordinates? = null
    var viewport: LayoutCoordinates? = null
    var viewportSize by mutableStateOf(IntSize.Zero)
    var positionVersion by mutableIntStateOf(0)
    private var contentScreenBounds: Rect? = null
    private var viewportScreenBounds: Rect? = null
    var focused by mutableStateOf(false)
    var realWindowFocused by mutableStateOf(true)
    var enabled = true
    var readOnly = false
    var password = false
    var density: Density = Density(1f)
    var singleLine = true
    var reverseScroll = false
    var mapping: OffsetMapping = OffsetMapping.Identity
    var change: (TextFieldValue) -> Unit = {}
    var touching = false
    var blink by mutableStateOf(true)
    var showHandles by mutableStateOf(false)
    var pointerScreen by mutableStateOf<Offset?>(null)
    var magnifierSource by mutableStateOf<Offset?>(null)
    var magnifierRetainedSource by mutableStateOf<Offset?>(null)
    var draggingHandle by mutableStateOf<Boolean?>(null)
    private var magnifierOrigin: Size? = null
    private var fixedHandleOffset: Int? = null
    val draggingSelection: Boolean get() = fixedHandleOffset != null
    private var nativeLegacy: (() -> Unit)? = null
    private var settleJob: Job? = null
    private var pendingMenuJob: Job? = null
    private var interactionGeneration = 0L

    val chromeVisible: Boolean
        get() = enabled && ((focused && realWindowFocused) || (host.menuOwnsFocus && host.active === this))

    fun updateContentCoordinates(node: LayoutCoordinates) {
        coordinates = node
        val bounds = Rect(
            node.localToScreen(Offset.Zero),
            node.localToScreen(Offset(node.size.width.toFloat(), node.size.height.toFloat())),
        )
        if (contentScreenBounds != bounds) {
            contentScreenBounds = bounds
            positionVersion++
        }
    }

    fun updateViewportCoordinates(node: LayoutCoordinates) {
        viewport = node
        viewportSize = node.size
        val bounds = node.boundsInWindow().translate(node.localToScreen(Offset.Zero) - node.localToWindow(Offset.Zero))
        if (viewportScreenBounds != bounds) {
            viewportScreenBounds = bounds
            positionVersion++
        }
    }

    val legacyAdapter = object : TextToolbar {
        override val status: TextToolbarStatus get() = toolbar.status
        override fun showMenu(
            rect: Rect,
            onCopyRequested: (() -> Unit)?,
            onPasteRequested: (() -> Unit)?,
            onCutRequested: (() -> Unit)?,
            onSelectAllRequested: (() -> Unit)?,
        ) {
            val selectAll: (() -> Unit)? = if (onSelectAllRequested != null) ({ this@FresnelTextEditor.selectAll() }) else null
            nativeLegacy = { toolbar.showMenu(rect, onCopyRequested, onPasteRequested, onCutRequested, selectAll) }
            if (chromeVisible) nativeLegacy?.invoke()
        }

        override fun hide() = Unit
    }

    fun cursorRect(offset: Int): Rect? {
        val result = layout ?: return null
        val transformed = mapping.originalToTransformed(offset.coerceIn(0, value.text.length))
            .coerceIn(0, result.layoutInput.text.length)
        return result.getCursorRect(transformed)
    }

    fun viewportBounds(): Rect? {
        positionVersion
        val view = viewport?.takeIf { it.isAttached } ?: return null
        return view.boundsInWindow().translate(view.localToScreen(Offset.Zero) - view.localToWindow(Offset.Zero))
    }

    fun handleRect(start: Boolean): Rect? {
        positionVersion
        val node = coordinates?.takeIf { it.isAttached } ?: return null
        val rect = cursorRect(if (start) value.selection.start else value.selection.end) ?: return null
        return Rect(node.localToScreen(rect.topLeft), node.localToScreen(rect.bottomRight))
    }

    fun selectionBounds(): Rect? {
        val start = handleRect(true) ?: return null
        val end = handleRect(false) ?: return null
        val vp = viewportBounds() ?: return null
        val bounds = if (!singleLine && !value.selection.collapsed) {
            val result = layout ?: return null
            val node = coordinates?.takeIf { it.isAttached } ?: return null
            val firstLine = result.getLineForVerticalPosition(node.screenToLocal(vp.topLeft).y)
            val lastLine = result.getLineForVerticalPosition(node.screenToLocal(vp.bottomRight).y)
            val from = maxOf(mapping.originalToTransformed(value.selection.min), result.getLineStart(firstLine))
            val to = minOf(mapping.originalToTransformed(value.selection.max), result.getLineEnd(lastLine))
            if (from >= to) return null
            val local = result.getPathForRange(from, to).getBounds()
            Rect(node.localToScreen(local.topLeft), node.localToScreen(local.bottomRight)).intersect(vp)
        } else {
            Rect(
                minOf(start.left, end.left),
                minOf(start.top, end.top),
                maxOf(start.right, end.right),
                maxOf(start.bottom, end.bottom),
            )
        }
        val pop = if (showHandles && !value.selection.collapsed) with(density) { 16.dp.toPx() } else 0f
        return Rect(bounds.left, bounds.top - pop, bounds.right, bounds.bottom + pop)
    }

    fun updatePointer(screen: Offset) {
        pointerScreen = screen
        val node = coordinates?.takeIf { it.isAttached } ?: return
        val vp = viewportBounds() ?: return
        val point = Offset(screen.x.coerceIn(vp.left, vp.right), screen.y.coerceIn(vp.top, vp.bottom))
        val local = node.screenToLocal(point)
        val result = layout ?: return
        val offset = result.getOffsetForPosition(local)
        val cursor = result.getCursorRect(offset.coerceIn(0, result.layoutInput.text.length))
        magnifierSource = node.localToScreen(Offset(local.x, cursor.center.y)).copy(
            x = point.x,
            y = node.localToScreen(cursor.center).y.coerceIn(vp.top, vp.bottom),
        )
        magnifierOrigin = cursor.size
        magnifierRetainedSource = magnifierSource
    }

    fun magnifierOriginSize(): Size? {
        val sz = magnifierOrigin ?: return null
        return with(density) {
            Size(
                maxOf(sz.width, 2.dp.toPx()).toDp().value,
                maxOf(sz.height, 1.dp.toPx()).toDp().value,
            )
        }
    }

    fun allowsMagnifier(): Boolean {
        val sz = magnifierOrigin ?: return false
        return with(density) { sz.height.toDp() } <= FresnelLoupeBodyHeight
    }

    fun clearRetainedMagnifier() {
        if (magnifierSource == null) magnifierRetainedSource = null
    }

    fun dragHandle(start: Boolean, screen: Offset) {
        val node = coordinates?.takeIf { it.isAttached } ?: return
        val result = layout ?: return
        updatePointer(screen)
        val vp = viewportBounds() ?: return
        val point = Offset(screen.x.coerceIn(vp.left, vp.right), screen.y.coerceIn(vp.top, vp.bottom))
        val transformed = result.getOffsetForPosition(node.screenToLocal(point))
        val original = mapping.transformedToOriginal(transformed.coerceIn(0, result.layoutInput.text.length))
            .coerceIn(0, value.text.length)
        val selection = if (draggingHandle != null) {
            val fixed = fixedHandleOffset
            if (fixed == null) TextRange(original)
            else if (start) TextRange(original, fixed) else TextRange(fixed, original)
        } else if (value.selection.collapsed) TextRange(original)
        else if (start) TextRange(original, value.selection.end) else TextRange(value.selection.start, original)
        val next = value.copy(selection = selection)
        value = next
        change(next)
        blink = true
    }

    fun beginHandle(start: Boolean) {
        dismissMenu()
        fixedHandleOffset = if (value.selection.collapsed) null else if (start) value.selection.end else value.selection.start
        draggingHandle = start
    }

    fun endHandle(released: Boolean) {
        if (released) draggingHandle?.let { handle -> pointerScreen?.let { dragHandle(handle, it) } }
        draggingHandle = null
        fixedHandleOffset = null
        pointerScreen = null
        magnifierSource = null
        if (released && chromeVisible) {
            showHandles = true
            showMenuAfterGesture(fromHandle = true)
        }
    }

    fun beginTouch() {
        dismissMenu()
        touching = true
    }

    fun cancelTouch() {
        touching = false
        pointerScreen = null
        magnifierSource = null
        dismissMenu()
    }

    fun finishTouch(showHandles: Boolean, showMenu: Boolean) {
        val generation = interactionGeneration
        settleJob?.cancel()
        settleJob = scope.launch {
            withFrameNanos { }
            if (generation != interactionGeneration || !chromeVisible) return@launch
            touching = false
            this@FresnelTextEditor.showHandles = showHandles
            if (showMenu) showMenuAfterGesture()
        }
    }

    suspend fun scrollAtEdge() {
        val handle = draggingHandle ?: return
        val pointer = pointerScreen ?: return
        dragHandle(handle, pointer)
        val bounds = viewportBounds() ?: return
        val edge = with(density) { 24.dp.toPx() }
        val position = if (singleLine) pointer.x else pointer.y
        val minimum = if (singleLine) bounds.left else bounds.top
        val maximum = if (singleLine) bounds.right else bounds.bottom
        val speed = with(density) { 12.dp.toPx() }
        val delta = when {
            position < minimum + edge -> -((minimum + edge - position) / edge).coerceIn(0f, 1f) * speed
            position > maximum - edge -> ((position - maximum + edge) / edge).coerceIn(0f, 1f) * speed
            else -> 0f
        }
        if (delta != 0f) scroll.scrollBy(if (reverseScroll) -delta else delta)
    }

    fun dismissMenu() {
        interactionGeneration++
        settleJob?.cancel()
        settleJob = null
        pendingMenuJob?.cancel()
        pendingMenuJob = null
        toolbar.hide()
    }

    fun dismiss() {
        dismissMenu()
        touching = false
        pointerScreen = null
        magnifierSource = null
        magnifierRetainedSource = null
        showHandles = false
        draggingHandle = null
        fixedHandleOffset = null
    }

    fun showMenuAfterGesture(fromHandle: Boolean = false) {
        val generation = interactionGeneration
        pendingMenuJob?.cancel()
        pendingMenuJob = scope.launch {
            withFrameNanos { }
            if (generation != interactionGeneration || !chromeVisible || touching || draggingHandle != null) return@launch
            if (!fromHandle && nativeLegacy != null) nativeLegacy?.invoke() else showFallbackMenu()
        }
    }

    private fun selectAll() {
        val next = value.copy(selection = TextRange(0, value.text.length))
        value = next
        change(next)
        showHandles = true
        showMenuAfterGesture(fromHandle = true)
    }

    private fun showFallbackMenu() {
        val bounds = handleRect(false) ?: return
        val root = coordinates?.takeIf { it.isAttached }?.findRootCoordinates() ?: return
        val rect = Rect(root.screenToLocal(bounds.topLeft), root.screenToLocal(bounds.bottomRight))
        val selection = value.selection
        val hasSelection = !selection.collapsed
        fun selectedText() = value.text.substring(value.selection.min, value.selection.max)
        fun replace(text: String) {
            val start = value.selection.min
            val next = TextFieldValue(
                value.text.replaceRange(start, value.selection.max, text),
                TextRange(start + text.length),
            )
            value = next
            change(next)
            showHandles = false
        }
        toolbar.showMenu(
            rect = rect,
            onCopyRequested = if (hasSelection && !password) ({ clipboard.setText(AnnotatedString(selectedText())); dismissMenu() }) else null,
            onPasteRequested = if (!readOnly && clipboard.hasText()) ({ clipboard.getText()?.let { replace(it.text) }; dismissMenu() }) else null,
            onCutRequested = if (!readOnly && hasSelection && !password) ({ clipboard.setText(AnnotatedString(selectedText())); replace(""); dismissMenu() }) else null,
            onSelectAllRequested = if (value.text.isNotEmpty() && selection.length < value.text.length) ::selectAll else null,
        )
    }
}

@Composable
internal fun FresnelTextEditingOverlay(
    host: FresnelTextEditingHost,
    hostBackdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
) {
    val editor = host.active ?: return
    val root = host.coordinates?.takeIf { it.isAttached } ?: return
    if (!editor.chromeVisible) return
    val viewport = editor.viewportBounds() ?: return
    val popOffset = with(LocalDensity.current) { 8.dp.toPx() }
    val handles = if (editor.showHandles && (!editor.value.selection.collapsed || editor.draggingSelection) && editor.value.text.isNotEmpty()) {
        listOf(true, false).mapNotNull { editingHandle(editor, root, viewport, popOffset, it) }
    } else emptyList()

    val handlesBackdrop = rememberLayerBackdrop()
    Box(modifier.layerBackdrop(handlesBackdrop)) {
        handles.forEach { handle ->
            key(editor, handle.start) {
                FresnelEditingHandle(editor, handle.start, handle.anchor, handle.lineHeight)
            }
        }
    }

    val liveSource = editor.magnifierSource
    val source = liveSource ?: editor.magnifierRetainedSource ?: return
    val originSize = editor.magnifierOriginSize() ?: return
    if (!editor.allowsMagnifier()) return
    val combined = rememberCombinedBackdrop(hostBackdrop, handlesBackdrop)
    FresnelMagnifier(
        visible = liveSource != null,
        sourcePosition = root.screenToLocal(source),
        modifier = modifier,
        backdrop = combined,
        originSize = DpSize(originSize.width.dp, originSize.height.dp),
        identity = editor.value.selection.collapsed,
        tracking = liveSource != null,
        onDismissed = editor::clearRetainedMagnifier,
    )
}

@Composable
private fun FresnelEditingHandle(
    editor: FresnelTextEditor,
    start: Boolean,
    anchor: Offset,
    lineHeight: Float,
) {
    val density = LocalDensity.current
    val color = LocalGlassColors.current.accent
    val halfTouch = with(density) { 22.dp.toPx() }
    Canvas(
        Modifier
            .absoluteOffset { IntOffset((anchor.x - halfTouch).roundToInt(), (anchor.y - halfTouch).roundToInt()) }
            .size(44.dp)
            .semantics { contentDescription = if (start) "Selection start" else "Selection end" }
            .pointerInput(editor, start) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    editor.beginHandle(start)
                    var released = false
                    try {
                        val rect = editor.handleRect(start) ?: return@awaitEachGesture
                        var point = Offset(rect.left, rect.center.y)
                        editor.updatePointer(point)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                released = true
                                break
                            }
                            point += change.positionChange()
                            editor.dragHandle(start, point)
                            change.consume()
                        }
                    } finally {
                        editor.endHandle(released)
                    }
                }
            },
    ) {
        drawEditingHandle(
            center = Offset(size.width / 2f, size.height / 2f),
            lineHeight = lineHeight,
            start = start != editor.value.selection.reversed,
            color = color,
        )
    }
}

private fun DrawScope.drawEditingHandle(
    center: Offset,
    lineHeight: Float,
    start: Boolean,
    color: Color,
) {
    val stickLength = lineHeight + 11.dp.toPx()
    drawLine(color, center, center + Offset(0f, if (start) stickLength else -stickLength), 2.dp.toPx())
    drawCircle(color, 8.dp.toPx(), center)
}

private class EditingHandle(val start: Boolean, val anchor: Offset, val lineHeight: Float)

private fun editingHandle(
    editor: FresnelTextEditor,
    root: LayoutCoordinates,
    viewport: Rect,
    popOffset: Float,
    start: Boolean,
): EditingHandle? {
    val rect = editor.handleRect(start) ?: return null
    val leading = start != editor.value.selection.reversed
    val edge = if (leading) rect.top else rect.bottom
    val popDirection = if (leading) -popOffset else popOffset
    val anchor = Offset(rect.left, edge + popDirection)
    val dragging = editor.draggingHandle == start
    if (!dragging && !(anchor.x in viewport.left..viewport.right && edge in (viewport.top - 1f)..(viewport.bottom + 1f))) return null
    val visibleAnchor = if (dragging) {
        Offset(anchor.x.coerceIn(viewport.left, viewport.right), edge.coerceIn(viewport.top, viewport.bottom) + popDirection)
    } else anchor
    return EditingHandle(start, root.screenToLocal(visibleAnchor), rect.height)
}

/**
 * 1:1 Fresnel Glass Magnifier Loupe with low-pass/spring follow, flex deformation,
 * opening/closing morph springs, and refraction backing when supported.
 */
@Composable
fun FresnelMagnifier(
    sourcePosition: Offset,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    originSize: DpSize = DpSize(2.dp, 22.dp),
    viewportBounds: Rect? = null,
    lensSize: DpSize = DpSize(115.dp, FresnelLoupeBodyHeight),
    verticalOffset: Dp = 75.dp,
    orientation: FresnelLoupeOrientation = FresnelLoupeOrientation.Horizontal,
    magnification: Float = 1.25f,
    collapsedMagnification: Float = 0.125f,
    horizontalInset: Dp = 8.dp,
    motion: FresnelLoupeMotion = FresnelLoupeMotion(),
    tracking: Boolean = visible,
    identity: Any? = Unit,
    dismissalProgress: Float = 0f,
    backgroundColor: Color = if (LocalGlassColors.current.isDark) Color.Black else Color.White,
    onDismissed: (() -> Unit)? = null,
) {
    if (!sourcePosition.x.isFinite() || !sourcePosition.y.isFinite()) return

    val vertical = orientation == FresnelLoupeOrientation.Vertical
    val body = if (vertical) DpSize(lensSize.height, lensSize.width) else lensSize
    val origin = if (vertical) DpSize(originSize.height, originSize.width) else originSize
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeInsets = WindowInsets.fresnelSafeDrawing.union(WindowInsets.ime)
    val bodyWidthPx = with(density) { body.width.toPx() }
    val bodyHeightPx = with(density) { body.height.toPx() }

    val openSpring = spring<Float>(motion.openRevealDampingRatio, loupeSpringStiffness(motion.openRevealResponseSeconds))
    val morphSpring = spring<Float>(motion.openMorphDampingRatio, loupeSpringStiffness(motion.openMorphResponseSeconds))
    val closeSpring = spring<Float>(motion.closeDampingRatio, loupeSpringStiffness(motion.closeResponseSeconds))
    val activationSpring = spring<Float>(motion.flex.trackingDampingRatio, loupeSpringStiffness(motion.flex.responseSeconds))

    val shown = visible && !isLoupeDismissed(dismissalProgress, motion)
    var mounted by remember { mutableStateOf(shown) }
    var closing by remember { mutableStateOf(false) }
    val currentSource = rememberUpdatedState(sourcePosition)
    val dismissed = rememberUpdatedState(onDismissed)
    val follow = rememberFresnelLoupeFollow(
        target = sourcePosition,
        motion = motion,
        snapDistance = loupeSnapDistance(bodyWidthPx, bodyHeightPx),
        enabled = mounted,
    )
    val reveal = remember { Animatable(0f) }
    val morph = remember { Animatable(0f) }
    val activation = remember { Animatable(0f) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }

    LaunchedEffect(shown, identity) {
        if (shown) {
            mounted = true
            closing = false
            follow.snapTo(currentSource.value)
            activation.snapTo(1f)
            coroutineScope {
                launch { reveal.animateTo(1f, openSpring) }
                launch { morph.animateTo(1f, morphSpring) }
                launch { activation.animateTo(0f, activationSpring) }
            }
        } else if (mounted) {
            closing = true
            coroutineScope {
                launch { reveal.animateTo(0f, closeSpring) }
                launch { morph.animateTo(0f, closeSpring) }
                launch { activation.animateTo(0f, closeSpring) }
            }
            mounted = false
            dismissed.value?.invoke()
        }
    }
    if (!mounted) return

    val velocity = rememberLoupeVelocitySample(follow.position, enabled = tracking)
    BoxWithConstraints(
        modifier
            .onGloballyPositioned { coordinates = it },
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight) return@BoxWithConstraints
        coordinates?.takeIf { it.isAttached } ?: return@BoxWithConstraints
        val fullViewport = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val safeViewport = Rect(
            Offset(safeInsets.getLeft(density, layoutDirection).toFloat(), safeInsets.getTop(density).toFloat()),
            Offset(
                (constraints.maxWidth - safeInsets.getRight(density, layoutDirection)).toFloat(),
                (constraints.maxHeight - safeInsets.getBottom(density)).toFloat(),
            ),
        ).intersect(fullViewport)
        val requestedViewport = viewportBounds ?: fullViewport
        val viewport = requestedViewport.intersect(safeViewport)
        if (viewport.width < 1f || viewport.height < 1f) return@BoxWithConstraints

        val fit = minOf(1f, viewport.width / bodyWidthPx, viewport.height / bodyHeightPx)
        val width = (bodyWidthPx * fit).coerceAtLeast(1f)
        val height = (bodyHeightPx * fit).coerceAtLeast(1f)
        val originWidth = (with(density) { origin.width.toPx() } * fit).coerceIn(1f, width)
        val originHeight = (with(density) { origin.height.toPx() } * fit).coerceIn(1f, height)
        val lift = with(density) { verticalOffset.toPx() }
        val inset = with(density) { horizontalInset.toPx() }
        val center = follow.position

        val lensCenterX = if (vertical) {
            loupeLiftCenter(center.x, -lift, width, viewport.left, viewport.right)
        } else {
            loupeClampX(center.x, viewport.left, viewport.right, width, inset)
        }
        val lensCenterY = if (vertical) {
            loupeClampX(center.y, viewport.top, viewport.bottom, height, inset)
        } else {
            loupeLiftCenter(center.y, lift, height, viewport.top, viewport.bottom)
        }
        val lensLeft = lensCenterX - width / 2f
        val lensTop = lensCenterY - height / 2f

        val progress = morph.value
        val anchorX = (1f - progress) * (center.x - lensCenterX)
        val anchorY = (1f - progress) * (center.y - lensCenterY)
        val bodyScaleX = 1f - (1f - progress) * (1f - originWidth / width)
        val bodyScaleY = 1f - (1f - progress) * (1f - originHeight / height)
        val activationScale = loupeActivationScale(activation.value, motion.flex)
        val bodyScale = Offset(bodyScaleX, bodyScaleY)

        val flexTarget = remember(velocity, width, height, bodyScale, motion.flex, density, tracking) {
            if (!tracking) FresnelLoupeFlex()
            else loupeFlex(
                acceleration = velocity.acceleration / density.density,
                velocity = velocity.velocity / density.density,
                width = width / density.density,
                height = height / density.density,
                motion = motion.flex,
                bodyScale = bodyScale,
            )
        }
        val flexScale = rememberLoupeSpringOffset(
            target = flexTarget.scale,
            dampingRatio = if (tracking) motion.flex.trackingDampingRatio else motion.flex.dampingRatio,
            stiffness = loupeSpringStiffness(motion.flex.responseSeconds),
            initial = Offset(1f, 1f),
            enabled = mounted,
        )
        val flexDrift = rememberLoupeSpringOffset(
            target = flexTarget.drift,
            dampingRatio = if (tracking) motion.flex.trackingDampingRatio else motion.flex.dampingRatio,
            stiffness = loupeSpringStiffness(motion.flex.responseSeconds),
            initial = Offset.Zero,
            enabled = mounted,
        ) * density.density

        val zoom = if (closing) {
            loupeLerp(progress.coerceIn(0f, 1f), collapsedMagnification, magnification)
        } else magnification
        val currentZoom = rememberUpdatedState(zoom)
        val currentTouchLocal = rememberUpdatedState(
            Offset(follow.samplePosition.x - lensLeft, follow.samplePosition.y - lensTop),
        )
        val currentAnchor = rememberUpdatedState(Offset(width / 2f, height / 2f))
        val currentBackground = rememberUpdatedState(backgroundColor)

        val magnifiedBackdrop = remember(backdrop) {
            object : Backdrop {
                override val isCoordinatesDependent: Boolean get() = backdrop.isCoordinatesDependent

                override fun DrawScope.drawBackdrop(
                    density: Density,
                    coordinates: LayoutCoordinates?,
                    layerBlock: (GraphicsLayerScope.() -> Unit)?,
                ) {
                    drawRect(currentBackground.value)
                    val touch = currentTouchLocal.value
                    val anchor = currentAnchor.value
                    val s = currentZoom.value
                    withTransform({
                        translate(s * (anchor.x - touch.x), s * (anchor.y - touch.y))
                        scale(s, s, pivot = anchor)
                    }) {
                        with(backdrop) {
                            drawBackdrop(density, coordinates, layerBlock)
                        }
                    }
                }
            }
        }

        val colors = LocalGlassColors.current
        val hasBlur = supportsFresnelBlur()
        val loupeShape = remember { Capsule() }
        val loupeShadow = remember {
            Shadow(
                radius = 12.dp,
                offset = DpOffset(0.dp, 4.dp),
                color = Color.Black.copy(alpha = 0.24f),
            )
        }
        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(lensLeft.roundToInt(), lensTop.roundToInt()) }
                .graphicsLayer {
                    alpha = reveal.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin.Center
                    scaleX = bodyScaleX * flexScale.x * activationScale.x
                    scaleY = bodyScaleY * flexScale.y * activationScale.y
                    translationX = anchorX + flexDrift.x
                    translationY = anchorY + flexDrift.y
                }
                .size(with(density) { width.toDp() }, with(density) { height.toDp() })
                .drawBackdrop(
                    backdrop = magnifiedBackdrop,
                    shape = { loupeShape },
                    effects = {
                        if (hasBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            lens(
                                refractionHeight = 10.dp.toPx(),
                                refractionAmount = 14.dp.toPx(),
                                chromaticAberration = true,
                            )
                        }
                    },
                    highlight = { Highlight.Default },
                    shadow = { loupeShadow },
                )
                .border(1.dp, colors.subtleStroke, loupeShape),
        )
    }
}
