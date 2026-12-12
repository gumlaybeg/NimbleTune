@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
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
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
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
    val screenBackdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(
                    top = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding() + 8.dp,
                    bottom = 28.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            item(key = "preset_custom") {
                                val isCustom = eqState.currentPresetIndex !in eqState.presets.indices
                                FilterChip(
                                    selected = isCustom,
                                    onClick = { },
                                    leadingIcon = if (isCustom) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = stringResource(R.string.equalizer_custom),
                                            fontWeight = if (isCustom) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .pointerGlassLiftSquash(selected = isCustom)
                                        .testTag("equalizer_preset_custom")
                                )
                            }
                            itemsIndexed(
                                items = eqState.presets,
                                key = { index, name -> "preset_${index}_$name" }
                            ) { index, presetName ->
                                val selected = eqState.currentPresetIndex == index
                                FilterChip(
                                    selected = selected,
                                    enabled = eqState.isSupported,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        playerConnection?.selectEqPreset(index)
                                    },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = presetName,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .pointerGlassLiftSquash(
                                            selected = selected,
                                            enabled = eqState.isSupported,
                                        )
                                        .testTag("equalizer_preset_$index")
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
                        val shape = listItemShape(effectIdx++, effectCount, cornerRadius = 26.dp, innerRadius = 8.dp)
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
                        val shape = listItemShape(effectIdx, effectCount, cornerRadius = 26.dp, innerRadius = 8.dp)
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

        TopAppBar(
            title = { Text(stringResource(R.string.equalizer)) },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        playerConnection?.resetEqualizer()
                    },
                    modifier = Modifier.testTag("equalizer_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.reset)
                    )
                }
            },
            colors = glassTopAppBarColors(
                fallbackColor = Color.Transparent,
                scrolledFallbackColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
            ),
            scrollBehavior = scrollBehavior,
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
        )
    }
}

@Composable
private fun EqualizerHeroCard(
    eqState: EqualizerState,
    onToggleEnabled: (Boolean) -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (eqState.enabled && eqState.isSupported) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "eqHeroColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (eqState.enabled && eqState.isSupported) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        label = "eqHeroContentColor"
    )

    val cardShape = RoundedCornerShape(32.dp)
    val isActive = eqState.enabled && eqState.isSupported
    Surface(
        shape = cardShape,
        color = glassContainerColor(containerColor),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .interactiveGlassSurface(
                shape = cardShape,
                selected = isActive,
                fallbackColor = containerColor,
            )
            .testTag("equalizer_hero_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = if (eqState.enabled && eqState.isSupported) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (eqState.enabled && eqState.isSupported) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.equalizer),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor,
                )
                Text(
                    text = stringResource(R.string.equalizer_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = CircleShape,
                    color = if (!eqState.isSupported) {
                        MaterialTheme.colorScheme.errorContainer
                    } else if (eqState.isSessionAttached) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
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
                            eqState.isSessionAttached -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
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
}

@Composable
private fun EqualizerCurveCard(
    bands: List<EqBand>,
    enabled: Boolean,
) {
    val lineColor by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        label = "eqCurveLine"
    )
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant
    val dotCenterColor = MaterialTheme.colorScheme.surface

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

    val cardShape = RoundedCornerShape(28.dp)
    Surface(
        shape = cardShape,
        color = glassContainerColor(),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f)
            .interactiveGlassSurface(shape = cardShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
                // Reference lines: +max, 0dB, -min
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
}

@Composable
private fun EqualizerBandsCard(
    bands: List<EqBand>,
    enabled: Boolean,
    onBandLevelChange: (Int, Short) -> Unit,
) {
    val cardShape = RoundedCornerShape(28.dp)
    Surface(
        shape = cardShape,
        color = glassContainerColor(),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f)
            .interactiveGlassSurface(shape = cardShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.equalizer_bands),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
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
}

@Composable
private fun VerticalBandFader(
    band: EqBand,
    enabled: Boolean,
    onLevelChange: (Short) -> Unit,
    modifier: Modifier = Modifier,
) {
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

    val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val thumbBg = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val thumbDot = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface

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
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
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
                val trackW = 8.dp.toPx()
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

                // Expressive pill thumb
                val thumbW = 24.dp.toPx()
                val thumbH = 12.dp.toPx()
                drawRoundRect(
                    color = thumbBg,
                    topLeft = Offset(centerX - thumbW / 2f, thumbY - thumbH / 2f),
                    size = androidx.compose.ui.geometry.Size(thumbW, thumbH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(thumbH / 2f, thumbH / 2f)
                )
                drawCircle(
                    color = thumbDot,
                    radius = 2.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = formatFrequencyLabel(band.centerFreqHz),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val percent = ((strength / 1000f) * 100).roundToInt().coerceIn(0, 100)
    Surface(
        shape = shape,
        color = glassContainerColor(),
        modifier = modifier
            .fillMaxWidth()
            .interactiveGlassSurface(shape = shape)
            .clip(shape)
            .alpha(if (enabled) 1f else 0.65f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (enabled && strength > 0) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled && strength > 0) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Slider(
                value = strength.toFloat(),
                onValueChange = { onValueChange(it.roundToInt()) },
                valueRange = 0f..1000f,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatFrequencyLabel(freqHz: Int): String = when {
    freqHz >= 1000 -> {
        val khz = freqHz / 1000f
        if (khz % 1f == 0f) "${khz.toInt()}kHz" else "${"%.1f".format(khz)}kHz"
    }
    else -> "${freqHz}Hz"
}
