package com.gumlaybeg.nimbletune.ui.glasmio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Item descriptor for Glasmio's Apple-style cascading nested submenus.
 */
@Immutable
data class GlasmioMenuItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val icon: ImageVector? = null,
    val secondaryText: String? = null,
    val badge: String? = null,
    val isSelected: Boolean = false,
    val isDestructive: Boolean = false,
    val isDividerBefore: Boolean = false,
    val enabled: Boolean = true,
    val subItems: List<GlasmioMenuItem>? = null,
    val onClick: (() -> Unit)? = null,
)

/**
 * Controller managing navigation depth and stack across cascading submenus.
 */
@Stable
class GlasmioCascadingMenuState(
    initialTitle: String = "Menu",
    initialItems: List<GlasmioMenuItem> = emptyList(),
) {
    data class MenuLevel(
        val title: String,
        val items: List<GlasmioMenuItem>,
    )

    internal val levelStack = mutableStateListOf<MenuLevel>()
    var isNavigatingBack by mutableStateOf(false)
        private set

    init {
        if (initialItems.isNotEmpty()) {
            levelStack.add(MenuLevel(initialTitle, initialItems))
        }
    }

    val currentLevel: MenuLevel?
        get() = levelStack.lastOrNull()

    val canNavigateBack: Boolean
        get() = levelStack.size > 1

    fun navigateToSubmenu(title: String, subItems: List<GlasmioMenuItem>) {
        isNavigatingBack = false
        levelStack.add(MenuLevel(title, subItems))
    }

    fun navigateBack(): Boolean {
        if (canNavigateBack) {
            isNavigatingBack = true
            levelStack.removeAt(levelStack.lastIndex)
            return true
        }
        return false
    }

    fun reset(title: String, items: List<GlasmioMenuItem>) {
        levelStack.clear()
        levelStack.add(MenuLevel(title, items))
        isNavigatingBack = false
    }
}

/**
 * 1:1 Apple iOS Glasmio Cascading Menu (`GlasmioCascadingMenu`).
 * Supports:
 * - Multi-level submenus with directional chevron disclosure indicators
 * - Fluid spring horizontal slide transitions between parent and child menus
 * - Back navigation button with parent title
 * - Liquid press physics on each item row
 * - Destructive action highlights, select checkmarks, and custom badges
 * - Solid grouped Apple Music card surface with crisp 0.5dp borders
 */
@Composable
fun GlasmioCascadingMenu(
    items: List<GlasmioMenuItem>,
    modifier: Modifier = Modifier,
    title: String = "Menu",
    state: GlasmioCascadingMenuState = remember(items, title) {
        GlasmioCascadingMenuState(title, items)
    },
    cornerRadius: Dp = 20.dp,
    onDismissRequest: () -> Unit = {},
) {
    val colors = GlasmioTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape: CornerBasedShape = RoundedCornerShape(cornerRadius)

    BackHandler(enabled = state.canNavigateBack) {
        state.navigateBack()
    }

    val currentLevel = state.currentLevel ?: return

    Box(
        modifier = modifier
            .widthIn(min = 260.dp, max = 340.dp)
            .shadow(
                elevation = 18.dp,
                shape = shape,
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.22f),
            )
            .clip(shape)
            .background(
                if (colors.isDark) {
                    Color(0xFF1E1E22).copy(alpha = 0.94f)
                } else {
                    Color(0xFFFBFBFD).copy(alpha = 0.96f)
                }
            )
            .border(0.75.dp, colors.subtleStroke, shape)
            .padding(vertical = 6.dp),
    ) {
        AnimatedContent(
            targetState = currentLevel,
            transitionSpec = {
                val goingBack = state.isNavigatingBack
                if (goingBack) {
                    (slideInHorizontally(
                        initialOffsetX = { -it / 3 },
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    ) + fadeIn()).togetherWith(
                        slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                        ) + fadeOut()
                    )
                } else {
                    (slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    ) + fadeIn()).togetherWith(
                        slideOutHorizontally(
                            targetOffsetX = { -it / 3 },
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                        ) + fadeOut()
                    )
                }.using(SizeTransform(clip = false))
            },
            label = "cascadingLevelTransition",
        ) { level ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
            ) {
                // Header (shown when in submenu)
                if (state.canNavigateBack) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                state.navigateBack()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        thickness = 0.5.dp,
                        color = colors.separator.copy(alpha = 0.5f),
                    )
                    Spacer(Modifier.height(4.dp))
                }

                // Menu items list
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(scrollState),
                ) {
                    level.items.forEachIndexed { index, item ->
                        if (item.isDividerBefore && index > 0) {
                            HorizontalDivider(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                thickness = 0.5.dp,
                                color = colors.separator.copy(alpha = 0.5f),
                            )
                        }

                        GlasmioCascadingMenuItemRow(
                            item = item,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                if (item.subItems != null && item.subItems.isNotEmpty()) {
                                    state.navigateToSubmenu(item.title, item.subItems)
                                } else {
                                    item.onClick?.invoke()
                                    onDismissRequest()
                                }
                            },
                        )

                        if (index < level.items.size - 1 && !item.isDividerBefore) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = if (item.icon != null) 48.dp else 16.dp),
                                thickness = 0.5.dp,
                                color = colors.separator.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Single item row in a Glasmio cascading menu.
 */
@Composable
private fun GlasmioCascadingMenuItemRow(
    item: GlasmioMenuItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val rowShape = RoundedCornerShape(12.dp)

    val labelColor = when {
        !item.enabled -> colors.tertiaryContent
        item.isDestructive -> colors.destructive
        else -> colors.content
    }

    val iconColor = when {
        !item.enabled -> colors.tertiaryContent
        item.isDestructive -> colors.destructive
        item.isSelected -> colors.accent
        else -> colors.secondaryContent
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .glasmioInteractiveSurface(
                shape = rowShape,
                enabled = item.enabled,
                liftScale = 1.025f,
                pressScale = 0.985f,
                squashStrength = 0.02f,
            )
            .clickable(enabled = item.enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            if (item.icon != null) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
            }

            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (item.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.5.sp,
                        letterSpacing = (-0.15).sp,
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!item.secondaryText.isNullOrBlank()) {
                    Text(
                        text = item.secondaryText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Trailing elements (Submenu disclosure, Checkmark, Badge)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!item.badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.15f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.accent,
                    )
                }
            }

            if (item.isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            } else if (item.subItems != null && item.subItems.isNotEmpty()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Submenu",
                    tint = colors.tertiaryContent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Self-contained floating Glasmio Cascading Menu Dialog popup.
 * Opens as a lightweight floating card at an anchor point or centered.
 */
@Composable
fun GlasmioCascadingMenuPopup(
    items: List<GlasmioMenuItem>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Menu",
    anchorOffset: Offset? = null,
) {
    val density = LocalDensity.current

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                ),
            contentAlignment = if (anchorOffset != null) Alignment.TopStart else Alignment.Center,
        ) {
            val popupModifier = if (anchorOffset != null) {
                val xPx = anchorOffset.x.coerceIn(24f, 600f)
                val yPx = anchorOffset.y.coerceIn(40f, 1200f)
                Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            } else {
                Modifier
                    .padding(24.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            }

            GlasmioCascadingMenu(
                items = items,
                title = title,
                modifier = popupModifier.then(modifier),
                onDismissRequest = onDismissRequest,
            )
        }
    }
}
