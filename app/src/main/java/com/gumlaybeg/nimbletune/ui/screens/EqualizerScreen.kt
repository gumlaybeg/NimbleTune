@file:OptIn(ExperimentalMaterial3Api::class)

package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.playback.EqBand
import com.gumlaybeg.nimbletune.playback.EqualizerState
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelChip
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSlider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val playerConnection = LocalPlayerConnection.current
    val eqState by (playerConnection?.equalizerState?.collectAsState()
        ?: remember { androidx.compose.runtime.mutableStateOf(EqualizerState()) })
    val haptic = LocalHapticFeedback.current
    val fresnelColors = FresnelTheme.colors
    val scrollState = rememberScrollState()
    val collapseThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val titleAlpha = (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(scrollState)
                .padding(
                    top = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding() + 56.dp,
                    bottom = 28.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.equalizer),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = fresnelColors.content,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            EqualizerHeroCard(
                eqState = eqState,
                onToggleEnabled = { enabled ->
                    haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
                    playerConnection?.setEqEnabled(enabled)
                }
            )

            if (eqState.bands.isNotEmpty()) {
                EqualizerCurveCard(
                    bands = eqState.bands,
                    enabled = eqState.enabled && eqState.isSupported,
                )

                if (eqState.presets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.equalizer_presets),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = fresnelColors.secondaryContent,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            item(key = "preset_custom") {
                                val isCustom = eqState.currentPresetIndex !in eqState.presets.indices
                                FresnelChip(
                                    label = stringResource(R.string.equalizer_custom),
                                    selected = isCustom,
                                    onClick = { },
                                    modifier = Modifier.testTag("equalizer_preset_custom")
                                )
                            }
                            itemsIndexed(
                                items = eqState.presets,
                                key = { index, name -> "preset_${index}_$name" }
                            ) { index, presetName ->
                                val selected = eqState.currentPresetIndex == index
                                FresnelChip(
                                    label = presetName,
                                    selected = selected,
                                    enabled = eqState.isSupported,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        playerConnection?.selectEqPreset(index)
                                    },
                                    modifier = Modifier.testTag("equalizer_preset_$index")
                                )
                            }
                        }
                    }
                }

                EqualizerBandsCard(
                    bands = eqState.bands,
                    enabled = eqState.enabled && eqState.isSupported,
                    onBandLevelChange = { index, levelMb ->
                        playerConnection?.setEqBandLevel(index, levelMb)
                    }
                )
            }

            if (eqState.bassBoostSupported || eqState.virtualizerSupported) {
                val effectCount = listOf(eqState.bassBoostSupported, eqState.virtualizerSupported).count { it }
                var effectIdx = 0
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (eqState.bassBoostSupported) {
                        val shape = listItemShape(effectIdx++, effectCount, cornerRadius = 18.dp, innerRadius = 4.dp)
                        EffectStrengthCard(
                            title = stringResource(R.string.equalizer_bass_boost),
                            icon = Icons.Rounded.Speaker,
                            strength = eqState.bassBoostStrength,
                            enabled = eqState.enabled,
                            shape = shape,
                            onValueChange = { playerConnection?.setBassBoost(it) },
                            modifier = Modifier.testTag("equalizer_bass_slider")
                        )
                    }
                    if (eqState.virtualizerSupported) {
                        val shape = listItemShape(effectIdx, effectCount, cornerRadius = 18.dp, innerRadius = 4.dp)
                        EffectStrengthCard(
                            title = stringResource(R.string.equalizer_virtualizer),
                            icon = Icons.Rounded.SurroundSound,
                            strength = eqState.virtualizerStrength,
                            enabled = eqState.enabled,
                            shape = shape,
                            onValueChange = { playerConnection?.setVirtualizer(it) },
                            modifier = Modifier.testTag("equalizer_virtualizer_slider")
                        )
                    }
                }
            }
        }

        FresnelTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.equalizer),
            titleAlpha = titleAlpha,
            trailingContent = {
                FresnelIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        playerConnection?.resetEqualizer()
                    },
                    size = 40.dp,
                    modifier = Modifier.testTag("equalizer_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.reset),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )
    }
}

@Composable
private fun EqualizerHeroCard(
    eqState: EqualizerState,
    onToggleEnabled: (Boolean) -> Unit,
) {
    val fresnelColors = FresnelTheme.colors
    val isActive = eqState.enabled && eqState.isSupported
    val badgeBgColor by animateColorAsState(
        targetValue = if (isActive) fresnelColors.accent else fresnelColors.systemGray5,
        label = "eqBadgeBg"
    )
    val cardShape = RoundedCornerShape(18.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(fresnelColors.elevatedBackground, cardShape)
            .border(
                width = 0.5.dp,
                color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f),
                shape = cardShape
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag("equalizer_hero_card")
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = badgeBgColor,
            modifier = Modifier.size(50.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (isActive) Color.White else fresnelColors.secondaryContent,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.equalizer),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fresnelColors.content,
            )
            Text(
                text = stringResource(R.string.equalizer_desc),
                style = MaterialTheme.typography.bodySmall,
                color = fresnelColors.secondaryContent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = CircleShape,
                color = if (!eqState.isSupported) {
                    MaterialTheme.colorScheme.errorContainer
                } else if (eqState.isSessionAttached) {
                    fresnelColors.accent.copy(alpha = 0.14f)
                } else {
                    fresnelColors.systemGray5
                },
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = when {
                        !eqState.isSupported -> stringResource(R.string.equalizer_unsupported)
                        eqState.isSessionAttached -> stringResource(R.string.equalizer_session_active)
                        else -> stringResource(R.string.equalizer_session_pending)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        !eqState.isSupported -> MaterialTheme.colorScheme.onErrorContainer
                        eqState.isSessionAttached -> fresnelColors.accent
                        else -> fresnelColors.secondaryContent
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        ModernSwitch(
            checked = eqState.enabled,
            onCheckedChange = onToggleEnabled,
            enabled = eqState.isSupported,
            modifier = Modifier.testTag("equalizer_master_switch")
        )
    }
}

@Composable
private fun EqualizerCurveCard(
    bands: List<EqBand>,
    enabled: Boolean,
) {
    val fresnelColors = FresnelTheme.colors
    val lineColor by animateColorAsState(
        targetValue = if (enabled) fresnelColors.accent else fresnelColors.tertiaryContent,
        label = "eqCurveLine"
    )
    val zeroLineColor = fresnelColors.separator
    val dotCenterColor = fresnelColors.elevatedBackground

    val animatedNormalized = bands.mapIndexed { idx, band ->
        val span = (band.maxLevelMb - band.minLevelMb).toFloat().coerceAtLeast(1f)
        val target = ((band.currentLevelMb - band.minLevelMb).toFloat() / span).coerceIn(0f, 1f)
        val animated by animateFloatAsState(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "eqCurvePoint_$idx"
        )
        animated
    }

    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f)
            .clip(cardShape)
            .background(fresnelColors.elevatedBackground, cardShape)
            .border(
                width = 0.5.dp,
                color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f),
                shape = cardShape
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        ) {
            if (animatedNormalized.isEmpty()) return@Canvas
            val padX = 14.dp.toPx()
            val padY = 14.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            drawLine(
                color = zeroLineColor.copy(alpha = 0.45f),
                start = Offset(0f, padY),
                end = Offset(size.width, padY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
            drawLine(
                color = zeroLineColor.copy(alpha = 0.85f),
                start = Offset(0f, padY + usableH / 2f),
                end = Offset(size.width, padY + usableH / 2f),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dashEffect
            )
            drawLine(
                color = zeroLineColor.copy(alpha = 0.45f),
                start = Offset(0f, padY + usableH),
                end = Offset(size.width, padY + usableH),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )

            val stepX = if (animatedNormalized.size > 1) usableW / (animatedNormalized.size - 1) else 0f
            val points = animatedNormalized.mapIndexed { i, norm ->
                val x = if (animatedNormalized.size == 1) size.width / 2f else padX + i * stepX
                val y = padY + (1f - norm) * usableH
                Offset(x, y)
            }

            val curvePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(curvePath)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.34f),
                        lineColor.copy(alpha = 0.02f),
                    )
                )
            )

            drawPath(
                path = curvePath,
                color = lineColor,
                style = Stroke(
                    width = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
            )

            points.forEach { pt ->
                drawCircle(
                    color = lineColor,
                    radius = 5.5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = dotCenterColor,
                    radius = 2.5.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

@Composable
private fun EqualizerBandsCard(
    bands: List<EqBand>,
    enabled: Boolean,
    onBandLevelChange: (Int, Short) -> Unit,
) {
    val fresnelColors = FresnelTheme.colors
    val cardShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f)
            .clip(cardShape)
            .background(fresnelColors.elevatedBackground, cardShape)
            .border(
                width = 0.5.dp,
                color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f),
                shape = cardShape
            )
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Equalizer,
                contentDescription = null,
                tint = fresnelColors.accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.equalizer_bands),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fresnelColors.content,
            )
        }

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            bands.forEachIndexed { idx, band ->
                VerticalBandFader(
                    band = band,
                    enabled = enabled,
                    onLevelChange = { levelMb -> onBandLevelChange(idx, levelMb) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("equalizer_band_$idx")
                )
            }
        }
    }
}

@Composable
private fun VerticalBandFader(
    band: EqBand,
    enabled: Boolean,
    onLevelChange: (Short) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fresnelColors = FresnelTheme.colors
    val dbValue = band.currentLevelMb / 100f
    val dbFormatted = remember(band.currentLevelMb) {
        val rounded = (dbValue * 10f).roundToInt() / 10f
        if (rounded > 0f) "+${"%.1f".format(rounded)}" else "%.1f".format(rounded)
    }
    val span = (band.maxLevelMb - band.minLevelMb).toFloat().coerceAtLeast(1f)
    val fraction = ((band.currentLevelMb - band.minLevelMb).toFloat() / span).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fader_${band.index}"
    )

    val trackBg = fresnelColors.systemGray5
    val activeColor = if (enabled) fresnelColors.accent else fresnelColors.tertiaryContent
    val thumbBg = Color.White
    val thumbStroke = if (enabled) fresnelColors.accent else fresnelColors.tertiaryContent

    var faderHeightPx = remember { 1f }

    fun updateFromY(y: Float) {
        if (!enabled || faderHeightPx <= 1f) return
        val norm = (1f - (y / faderHeightPx)).coerceIn(0f, 1f)
        val level = (band.minLevelMb + norm * span).roundToInt()
            .coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt())
            .toShort()
        onLevelChange(level)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(horizontal = 2.dp)
    ) {
        Text(
            text = "${dbFormatted}dB",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled && band.currentLevelMb != 0.toShort()) {
                fresnelColors.accent
            } else {
                fresnelColors.secondaryContent
            },
            maxLines = 1,
            textAlign = TextAlign.Center,
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .widthIn(min = 48.dp)
                .height(196.dp)
                .onSizeChanged { size ->
                    faderHeightPx = size.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(band.index, enabled, band.minLevelMb, band.maxLevelMb) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        updateFromY(offset.y)
                    }
                }
                .pointerInput(band.index, enabled, band.minLevelMb, band.maxLevelMb) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        updateFromY(change.position.y)
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
            ) {
                val trackW = 6.dp.toPx()
                val centerX = size.width / 2f
                val corner = trackW / 2f
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(centerX - trackW / 2f, 0f),
                    size = androidx.compose.ui.geometry.Size(trackW, size.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
                )

                val thumbY = (1f - animatedFraction) * size.height
                val zeroY = size.height / 2f
                val topY = minOf(thumbY, zeroY)
                val barH = kotlin.math.abs(thumbY - zeroY).coerceAtLeast(2.dp.toPx())
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(centerX - trackW / 2f, topY),
                    size = androidx.compose.ui.geometry.Size(trackW, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
                )

                val thumbW = 24.dp.toPx()
                val thumbH = 14.dp.toPx()
                drawRoundRect(
                    color = thumbBg,
                    topLeft = Offset(centerX - thumbW / 2f, thumbY - thumbH / 2f),
                    size = androidx.compose.ui.geometry.Size(thumbW, thumbH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(thumbH / 2f, thumbH / 2f)
                )
                drawRoundRect(
                    color = thumbStroke.copy(alpha = 0.25f),
                    topLeft = Offset(centerX - thumbW / 2f, thumbY - thumbH / 2f),
                    size = androidx.compose.ui.geometry.Size(thumbW, thumbH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(thumbH / 2f, thumbH / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = fresnelColors.systemGray5,
        ) {
            Text(
                text = formatFrequencyLabel(band.centerFreqHz),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fresnelColors.secondaryContent,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun EffectStrengthCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    strength: Int,
    enabled: Boolean,
    shape: androidx.compose.foundation.shape.CornerBasedShape,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fresnelColors = FresnelTheme.colors
    val percent = ((strength / 1000f) * 100).roundToInt().coerceIn(0, 100)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fresnelColors.elevatedBackground, shape)
            .border(
                width = 0.5.dp,
                color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f),
                shape = shape
            )
            .alpha(if (enabled) 1f else 0.65f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (enabled && strength > 0) fresnelColors.accent else fresnelColors.systemGray5,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled && strength > 0) Color.White else fresnelColors.secondaryContent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = fresnelColors.content,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = fresnelColors.accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fresnelColors.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        FresnelSlider(
            value = strength.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..1000f,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun formatFrequencyLabel(freqHz: Int): String = when {
    freqHz >= 1000 -> {
        val khz = freqHz / 1000f
        if (khz % 1f == 0f) "${khz.toInt()}kHz" else "${"%.1f".format(khz)}kHz"
    }
    else -> "${freqHz}Hz"
}
