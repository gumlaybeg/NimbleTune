package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioGroupedSection
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioHairlineDivider
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme

fun listItemShape(index: Int, total: Int, cornerRadius: Dp = 18.dp, innerRadius: Dp = 4.dp): CornerBasedShape = when {
    total <= 1 -> RoundedCornerShape(cornerRadius)
    index == 0 -> RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius, bottomStart = innerRadius, bottomEnd = innerRadius)
    index == total - 1 -> RoundedCornerShape(topStart = innerRadius, topEnd = innerRadius, bottomStart = cornerRadius, bottomEnd = cornerRadius)
    else -> RoundedCornerShape(innerRadius)
}

data class Material3SettingsItem(
    val icon: Painter? = null,
    val leadingContent: (@Composable () -> Unit)? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val enabled: Boolean = true,
    val modifier: Modifier = Modifier,
    val onClick: (() -> Unit)? = null,
)

@Composable
fun ExpressiveSettingGroup(
    items: List<Material3SettingsItem>,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    val colors = GlasmioTheme.colors
    GlasmioGroupedSection(
        title = title,
        cornerRadius = 18.dp,
        modifier = modifier,
    ) {
        items.forEachIndexed { index, item ->
            val hasLeading = item.leadingContent != null || item.icon != null
            val dividerInset = if (hasLeading) 54.dp else 16.dp
            val interactionSource = remember { MutableInteractionSource() }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = item.modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = colors.content.copy(alpha = 0.08f)),
                        enabled = item.enabled && item.onClick != null,
                        onClick = { item.onClick?.invoke() },
                    )
                    .alpha(if (item.enabled) 1f else 0.42f)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                if (item.leadingContent != null) {
                    Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        item.leadingContent.invoke()
                    }
                    Spacer(Modifier.width(12.dp))
                } else if (item.icon != null) {
                    Box(
                        modifier = Modifier.size(28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = item.icon,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.bodyLarge.copy(
                            color = colors.content,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                        )
                    ) {
                        item.title()
                    }

                    item.description?.let { desc ->
                        ProvideTextStyle(
                            MaterialTheme.typography.bodySmall.copy(
                                color = colors.secondaryContent,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                            )
                        ) {
                            desc()
                        }
                    }
                }

                if (item.trailingContent != null) {
                    Spacer(Modifier.width(12.dp))
                    ProvideTextStyle(
                        MaterialTheme.typography.bodyMedium.copy(
                            color = colors.secondaryContent,
                        )
                    ) {
                        item.trailingContent.invoke()
                    }
                } else if (item.onClick != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.tertiaryContent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (index < items.lastIndex) {
                GlasmioHairlineDivider(insetStart = dividerInset)
            }
        }
    }
}

@Composable
fun <T> EnumDialog(
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    title: String,
    current: T,
    values: List<T>,
    valueText: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    ListDialog(
        onDismiss = onDismiss,
        modifier = modifier,
    ) {
        item {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.content,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        items(values.size) { index ->
            val value = values[index]
            val isSelected = value == current
            val interactionSource = remember { MutableInteractionSource() }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) colors.accent.copy(alpha = 0.08f) else Color.Transparent
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = colors.content.copy(alpha = 0.08f)),
                            onClick = { onSelect(value) },
                        )
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = valueText(value),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (isSelected) colors.accent else colors.content,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (index < values.lastIndex) {
                    GlasmioHairlineDivider(insetStart = 20.dp)
                }
            }
        }
    }
}