package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalOptionTrailing = staticCompositionLocalOf { false }
val LocalOptionRowContentAlpha = staticCompositionLocalOf { 1f }

/**
 * Shared leading, label, and trailing layout for list and preference rows.
 */
@Composable
fun FresnelOptionRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = LocalGlassColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(ContinuousRoundedRectangle(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (icon != null) {
                CompositionLocalProvider(LocalContentColor provides (colors.accent)) {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        icon()
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = IosTypography.body,
                    color = if (enabled) colors.content else colors.tertiaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = IosTypography.subheadline,
                        color = colors.secondaryContent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            CompositionLocalProvider(
                LocalOptionTrailing provides true,
                LocalContentColor provides colors.secondaryContent,
            ) {
                trailing()
            }
        }
    }
}

@Composable
fun FresnelListRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(ContinuousRoundedRectangle(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun FresnelCardTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    Text(
        text = text,
        style = IosTypography.headline,
        color = colors.content,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
fun FresnelSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    Text(
        text = text.uppercase(),
        style = IosTypography.caption,
        fontWeight = FontWeight.SemiBold,
        color = colors.secondaryContent,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
    )
}

/**
 * 1:1 Inset Grouped Section container matching Apple Music settings with solid elevated surface
 * and hairline borders.
 */
@Composable
fun FresnelGroupedSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalGlassColors.current
    val shape: CornerBasedShape = ContinuousRoundedRectangle(cornerRadius)

    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = IosTypography.subheadline.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                ),
                color = colors.secondaryContent,
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp, top = 6.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.elevatedBackground, shape)
                .border(0.5.dp, colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f), shape),
            content = content,
        )
    }
}

/** Grouped list wrapper for child rows. */
@Composable
fun FresnelGroupedList(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    FresnelGroupedSection(
        modifier = modifier,
        cornerRadius = cornerRadius,
        content = content,
    )
}

/** Crisp Apple-style hairline separator with optional leading inset. */
@Composable
fun FresnelHairlineDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = 54.dp,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart),
        thickness = 0.5.dp,
        color = LocalGlassColors.current.separator.copy(alpha = 0.65f),
    )
}
