package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumlaybeg.nimbletune.R
import com.kyant.backdrop.Backdrop

enum class FresnelTopBarStyle { Default, CompactLargeTitle, LargeTitle, TwoLine, TwoLineLeading }
enum class FresnelToolbarActionStyle { Merged, Separated }

val LocalFresnelTopBarAnchorSide = androidx.compose.runtime.staticCompositionLocalOf { Alignment.Start }

object FresnelToolbarDefaults {
    val Height = 62.dp
    val ControlHeight = 44.dp
    val VerticalPadding = (Height - ControlHeight) / 2
}

@Composable
fun FresnelToolbarActionGroup(
    modifier: Modifier = Modifier,
    style: FresnelToolbarActionStyle = FresnelToolbarActionStyle.Merged,
    separationProgress: Float? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun FresnelToolbarTitle(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LocalGlassColors.current.content,
    textAlign: TextAlign = TextAlign.Center,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val textMeasurer = rememberTextMeasurer()
        val naturalWidth = remember(text, style, textMeasurer) {
            textMeasurer.measure(
                AnnotatedString(text), style = style, maxLines = 1, softWrap = false,
            ).size.width
        }
        val overflowing = naturalWidth > with(LocalDensity.current) { maxWidth.toPx() } + .5f
        val fadeModifier = if (overflowing) {
            Modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithCache {
                    val edge = minOf(14.dp.toPx(), size.width / 2f)
                    val width = size.width.coerceAtLeast(1f)
                    val start = (edge / width).coerceIn(0f, .5f)
                    val end = (1f - edge / width).coerceIn(.5f, 1f)
                    val mask = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        start to Color.White,
                        end to Color.White,
                        1f to Color.Transparent,
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(mask, blendMode = BlendMode.DstIn)
                    }
                }
        } else Modifier
        Box(Modifier.fillMaxWidth().then(fadeModifier)) {
            Text(
                text = text,
                style = style,
                color = color,
                textAlign = textAlign,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (overflowing) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
            )
        }
    }
}

/**
 * 1:1 Fresnel Top Bar supporting both direct back/title navigation
 * and Apple-style top action chrome variants.
 */
@Composable
fun FresnelTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backButtonModifier: Modifier = Modifier,
    onBackLongClick: (() -> Unit)? = null,
    title: String? = null,
    titleAlpha: Float = 1f,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = LocalGlassColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        FresnelIconButton(
            onClick = onBack,
            onLongClick = onBackLongClick,
            size = 40.dp,
            modifier = backButtonModifier,
        ) {
            Icon(
                painter = painterResource(R.drawable.solar_arrow_left),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }

        if (!title.isNullOrBlank() && titleAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 12.dp)
                    .graphicsLayer { alpha = titleAlpha.coerceIn(0f, 1f) }
                    .fresnelInteractiveSurface(
                        shape = CircleShape,
                        enabled = false,
                        fallbackColor = colors.container,
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    ),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (trailingContent != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailingContent,
            )
        } else {
            Spacer(Modifier.size(40.dp))
        }
    }
}

@Composable
fun <T> FresnelScrollableTabRow(
    items: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = LocalGlassColors.current
    LazyRow(
        modifier = modifier.fresnelHorizontalEdgeToEdgeImpl(),
        contentPadding = fresnelHorizontalContentPaddingImpl(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items, key = { it.first.toString() }) { (value, label) ->
            val isSelected = value == selected
            Text(
                text = label,
                color = if (isSelected) Color.White else colors.content,
                style = IosTypography.subheadline,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .background(
                        if (isSelected) colors.prominentContainer.copy(alpha = 1f)
                        else colors.segmentedControlBackground,
                        Capsule(),
                    )
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab,
                    ) { onSelected(value) }
                    .padding(horizontal = 15.dp, vertical = 7.dp),
            )
        }
    }
}
