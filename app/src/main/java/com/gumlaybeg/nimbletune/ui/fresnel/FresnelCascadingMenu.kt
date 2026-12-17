package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.kyant.backdrop.Backdrop

@Immutable
data class FresnelMenuItem(
    val id: String = title.ifBlank { "item" },
    val title: String,
    val icon: ImageVector? = null,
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
}

@Composable
fun rememberFresnelMenuAnchorState(): FresnelMenuAnchorState = remember { FresnelMenuAnchorState() }

fun Modifier.fresnelMenuAnchor(state: FresnelMenuAnchorState): Modifier = this

private data class CascadingMenuLevel(
    val title: String,
    val items: List<FresnelMenuItem>,
)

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
                            .clip(ContinuousRoundedRectangle(10.dp))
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
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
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
                            .clip(ContinuousRoundedRectangle(10.dp))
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
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (item.icon != null) {
                                Icon(
                                    imageVector = item.icon,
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
                                    maxLines = 1,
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
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (item.effectiveChecked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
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
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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

class FresnelPopupPositionProvider(
    private val anchorBounds: Rect,
    private val horizontalInsetPx: Int = 16,
    private val forceBelowAnchor: Boolean = false,
    private val centerHorizontally: Boolean = false,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val menuWidth = popupContentSize.width
        val menuHeight = popupContentSize.height

        val x = if (centerHorizontally) {
            anchorBounds.left + (anchorBounds.width - menuWidth) / 2
        } else {
            if (layoutDirection == LayoutDirection.Rtl) {
                anchorBounds.left
            } else {
                anchorBounds.right - menuWidth
            }
        }.coerceIn(horizontalInsetPx, (windowSize.width - menuWidth - horizontalInsetPx).coerceAtLeast(horizontalInsetPx))

        val spaceBelow = windowSize.height - anchorBounds.bottom
        val spaceAbove = anchorBounds.top
        val opensAbove = !forceBelowAnchor && spaceBelow < menuHeight && spaceAbove > spaceBelow

        val y = if (opensAbove) {
            (anchorBounds.top - menuHeight).coerceAtLeast(0)
        } else {
            anchorBounds.bottom.coerceAtMost(windowSize.height - menuHeight)
        }

        return IntOffset(x, y)
    }
}

/**
 * Anchored floating popup overload for Edit Menu expansion and context menus.
 */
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
    headerContent: (@Composable ColumnScope.(execute: (() -> Unit) -> Unit) -> Unit)? = null,
) {
    val scale = remember { Animatable(0.88f) }
    val opacity = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 420f))
    }
    LaunchedEffect(Unit) {
        opacity.animateTo(1f, spring(dampingRatio = 1f, stiffness = 500f))
    }

    val positionProvider = remember(anchorBounds, centerHorizontally, forceBelowAnchor) {
        FresnelPopupPositionProvider(
            anchorBounds = anchorBounds ?: Rect.Zero,
            centerHorizontally = centerHorizontally,
            forceBelowAnchor = forceBelowAnchor,
        )
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        FresnelCascadingMenu(
            items = headerActions + items,
            onDismissRequest = onDismiss,
            title = title,
            anchorBounds = anchorBounds,
            backdrop = backdrop,
            dismissOnLeafClick = true,
            maxHeight = 480.dp,
            headerContent = headerContent,
            modifier = Modifier
                .widthIn(min = 260.dp, max = 320.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    alpha = opacity.value
                },
        )
    }
}
