package com.gumlaybeg.nimbletune.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.utils.isScrollingUp
import com.kyant.backdrop.Backdrop

@Composable
private fun LiquidGlassFAB(
    shape: CornerBasedShape,
    interactionSource: MutableInteractionSource,
    backdrop: Backdrop?,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit,
) {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val glassTint = MaterialTheme.colorScheme.secondaryContainer.copy(
        alpha = if (isLight) 0.58f else 0.44f
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(16.dp)
            .glassLiftSquash(
                interactionSource = interactionSource,
                enabled = LocalLiquidGlassEnabled.current,
                liftScale = 1.08f,
                pressScale = 0.90f,
                squashStrength = 0.075f,
            )
            .size(56.dp)
            .clip(shape)
            .liquidGlass(
                shape = shape,
                surfaceTint = glassTint,
                backdropOverride = backdrop ?: NoOpBackdrop,
            )
            .semantics { role = Role.Button }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
            )
    ) {
        iconContent()
    }
}

@Composable
fun BoxScope.HideOnScrollFAB(
    visible: Boolean = true,
    lazyListState: LazyListState,
    @DrawableRes icon: Int,
    backdrop: Backdrop? = null,
    useLiquidGlass: Boolean = LocalLiquidGlassEnabled.current,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberMorphingPercentageShape(interactionSource, defaultPercent = 28, pressedPercent = 50)

    AnimatedVisibility(
        visible = visible && lazyListState.isScrollingUp(),
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)) + slideInVertically(tween(220)) { it / 4 },
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 4 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
    ) {
        if (useLiquidGlass) {
            LiquidGlassFAB(
                shape = shape,
                interactionSource = interactionSource,
                backdrop = backdrop,
                onClick = onClick,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = glassContentColor(),
                )
            }
        } else {
            FloatingActionButton(
                modifier = Modifier.padding(16.dp),
                onClick = onClick,
                shape = shape,
                interactionSource = interactionSource,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
fun BoxScope.HideOnScrollFAB(
    visible: Boolean = true,
    lazyListState: LazyGridState,
    @DrawableRes icon: Int,
    backdrop: Backdrop? = null,
    useLiquidGlass: Boolean = (icon == R.drawable.shuffle),
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberMorphingPercentageShape(interactionSource, defaultPercent = 28, pressedPercent = 50)

    AnimatedVisibility(
        visible = visible && lazyListState.isScrollingUp(),
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)) + slideInVertically(tween(220)) { it / 4 },
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 4 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
    ) {
        if (useLiquidGlass) {
            LiquidGlassFAB(
                shape = shape,
                interactionSource = interactionSource,
                backdrop = backdrop,
                onClick = onClick,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = glassContentColor(),
                )
            }
        } else {
            FloatingActionButton(
                modifier = Modifier.padding(16.dp),
                onClick = onClick,
                shape = shape,
                interactionSource = interactionSource,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
fun BoxScope.HideOnScrollFAB(
    visible: Boolean = true,
    lazyListState: LazyGridState,
    icon: ImageVector,
    backdrop: Backdrop? = null,
    useLiquidGlass: Boolean = LocalLiquidGlassEnabled.current,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberMorphingPercentageShape(interactionSource, defaultPercent = 28, pressedPercent = 50)

    AnimatedVisibility(
        visible = visible && lazyListState.isScrollingUp(),
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)) + slideInVertically(tween(220)) { it / 4 },
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 4 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
    ) {
        if (useLiquidGlass) {
            LiquidGlassFAB(
                shape = shape,
                interactionSource = interactionSource,
                backdrop = backdrop,
                onClick = onClick,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = glassContentColor(),
                )
            }
        } else {
            FloatingActionButton(
                modifier = Modifier.padding(16.dp),
                onClick = onClick,
                shape = shape,
                interactionSource = interactionSource,
            ) {
                Icon(
                    icon,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
fun BoxScope.HideOnScrollFAB(
    visible: Boolean = true,
    scrollState: ScrollState,
    @DrawableRes icon: Int,
    backdrop: Backdrop? = null,
    useLiquidGlass: Boolean = (icon == R.drawable.shuffle),
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberMorphingPercentageShape(interactionSource, defaultPercent = 28, pressedPercent = 50)

    AnimatedVisibility(
        visible = visible && scrollState.isScrollingUp(),
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)) + slideInVertically(tween(220)) { it / 4 },
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 4 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
    ) {
        if (useLiquidGlass) {
            LiquidGlassFAB(
                shape = shape,
                interactionSource = interactionSource,
                backdrop = backdrop,
                onClick = onClick,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = glassContentColor(),
                )
            }
        } else {
            FloatingActionButton(
                modifier = Modifier.padding(16.dp),
                onClick = onClick,
                shape = shape,
                interactionSource = interactionSource,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
fun BoxScope.HideOnScrollFAB(
    visible: Boolean = true,
    lazyListState: LazyListState,
    icon: ImageVector,
    backdrop: Backdrop? = null,
    useLiquidGlass: Boolean = (icon == Icons.Rounded.Shuffle),
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberMorphingPercentageShape(interactionSource, defaultPercent = 28, pressedPercent = 50)

    AnimatedVisibility(
        visible = visible && lazyListState.isScrollingUp(),
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)) + slideInVertically(tween(220)) { it / 4 },
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 4 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
    ) {
        if (useLiquidGlass) {
            LiquidGlassFAB(
                shape = shape,
                interactionSource = interactionSource,
                backdrop = backdrop,
                onClick = onClick,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = glassContentColor(),
                )
            }
        } else {
            FloatingActionButton(
                modifier = Modifier.padding(16.dp),
                onClick = onClick,
                shape = shape,
                interactionSource = interactionSource,
            ) {
                Icon(
                    icon,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
fun BoxScope.HideOnScrollFAB(
    visible: Boolean = true,
    scrollState: ScrollState,
    icon: ImageVector,
    backdrop: Backdrop? = null,
    useLiquidGlass: Boolean = (icon == Icons.Rounded.Shuffle),
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberMorphingPercentageShape(interactionSource, defaultPercent = 28, pressedPercent = 50)

    AnimatedVisibility(
        visible = visible && scrollState.isScrollingUp(),
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)) + slideInVertically(tween(220)) { it / 4 },
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 4 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
    ) {
        if (useLiquidGlass) {
            LiquidGlassFAB(
                shape = shape,
                interactionSource = interactionSource,
                backdrop = backdrop,
                onClick = onClick,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = glassContentColor(),
                )
            }
        } else {
            FloatingActionButton(
                modifier = Modifier.padding(16.dp),
                onClick = onClick,
                shape = shape,
                interactionSource = interactionSource,
            ) {
                Icon(
                    icon,
                    contentDescription = null
                )
            }
        }
    }
}
