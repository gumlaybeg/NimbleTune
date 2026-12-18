package com.gumlaybeg.nimbletune.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.SwipeToQueueKey
import com.gumlaybeg.nimbletune.utils.rememberPreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val AppleMusicIndigo = Color(0xFF5856D6)
private val AppleMusicBlue = Color(0xFF007AFF)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeToQueueBox(
    modifier: Modifier = Modifier,
    item: MediaItem,
    content: @Composable BoxScope.() -> Unit,
    snackbarHostState: SnackbarHostState,
    enabled: Boolean = true,
    containerColor: Color = Color.Transparent,
    swipeBackgroundColor: Color = MaterialTheme.colorScheme.surface,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val swipeOffset = remember { mutableFloatStateOf(0f) }
    val progress = remember { mutableIntStateOf(0) }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val screenWidthPx = with(density) { screenWidthDp.toPx() }
    val firstThresholdPx = with(density) { 88.dp.toPx() }
    val secondThresholdPx = with(density) { 172.dp.toPx() }
    val maxSwipePx = (screenWidthPx * 0.56f).coerceAtLeast(secondThresholdPx + with(density) { 36.dp.toPx() })

    val draggableState = rememberDraggableState { delta ->
        val raw = swipeOffset.floatValue + delta
        // Subtle iOS rubber-band resistance beyond the second threshold
        val adjusted = if (raw > secondThresholdPx && delta > 0f) {
            swipeOffset.floatValue + delta * 0.42f
        } else {
            raw
        }
        swipeOffset.floatValue = adjusted.coerceIn(0f, maxSwipePx)
    }

    val swipeToQueueEnabled by rememberPreference(SwipeToQueueKey, true)

    if (!enabled || !swipeToQueueEnabled) {
        Box(modifier = modifier) { content() }
    } else {
        val currentOffset = swipeOffset.floatValue
        val newStage = when {
            currentOffset >= secondThresholdPx -> 2
            currentOffset >= firstThresholdPx -> 1
            else -> 0
        }
        if (newStage != progress.intValue) {
            if (newStage == 1) {
                haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
            } else if (newStage == 2) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            progress.intValue = newStage
        }

        val revealFraction = (currentOffset / firstThresholdPx).coerceIn(0f, 1f)
        val secondRevealFraction = ((currentOffset - firstThresholdPx * 0.6f) / (secondThresholdPx - firstThresholdPx * 0.6f)).coerceIn(0f, 1f)

        val nextScale by animateFloatAsState(
            targetValue = if (progress.intValue == 1) 1.08f else 0.96f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
            label = "swipeNextScale",
        )
        val lastScale by animateFloatAsState(
            targetValue = if (progress.intValue == 2) 1.08f else 0.94f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
            label = "swipeLastScale",
        )

        Box(
            modifier = modifier
                .fillMaxWidth()
                .clipToBounds()
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = draggableState,
                    onDragStopped = {
                        when {
                            swipeOffset.floatValue >= secondThresholdPx -> {
                                playerConnection?.enqueueEnd(item)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = context.getString(
                                            R.string.song_added_to_queue_end,
                                            item.mediaMetadata.title
                                        ),
                                        duration = SnackbarDuration.Short
                                    )
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            swipeOffset.floatValue >= firstThresholdPx -> {
                                playerConnection?.enqueueNext(item)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = context.getString(
                                            R.string.song_added_to_queue,
                                            item.mediaMetadata.title
                                        ),
                                        duration = SnackbarDuration.Short
                                    )
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                        }
                        progress.intValue = 0
                        resetDrag(coroutineScope, swipeOffset)
                    }
                )
        ) {
            if (currentOffset > 0.5f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .matchParentSize()
                        .background(swipeBackgroundColor.copy(alpha = 0.35f))
                        .padding(start = 12.dp, top = 5.dp, bottom = 5.dp),
                ) {
                    IosSwipeActionPill(
                        color = AppleMusicIndigo,
                        iconRes = R.drawable.solar_playlist_play,
                        label = "Next",
                        active = progress.intValue == 1,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(66.dp)
                            .alpha(revealFraction)
                            .graphicsLayer {
                                scaleX = nextScale * (0.85f + 0.15f * revealFraction)
                                scaleY = nextScale * (0.85f + 0.15f * revealFraction)
                            }
                    )

                    if (secondRevealFraction > 0.02f) {
                        IosSwipeActionPill(
                            color = AppleMusicBlue,
                            iconRes = R.drawable.solar_playlist_add,
                            label = "Last",
                            active = progress.intValue == 2,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(66.dp)
                                .alpha(secondRevealFraction)
                                .graphicsLayer {
                                    scaleX = lastScale * (0.82f + 0.18f * secondRevealFraction)
                                    scaleY = lastScale * (0.82f + 0.18f * secondRevealFraction)
                                }
                        )
                    }
                }
            }

            // Foreground draggable row
            Box(
                modifier = Modifier
                    .offset { IntOffset(currentOffset.roundToInt(), 0) }
                    .fillMaxWidth()
                    .background(if (currentOffset > 0.5f) swipeBackgroundColor else containerColor),
                content = content
            )
        }
    }
}

private fun resetDrag(scope: CoroutineScope, offset: MutableState<Float>) {
    scope.launch {
        animate(
            initialValue = offset.value,
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = 0.80f,
                stiffness = Spring.StiffnessMediumLow,
            )
        ) { value, _ ->
            offset.value = value
        }
    }
}

@Composable
private fun IosSwipeActionPill(
    color: Color,
    @DrawableRes iconRes: Int,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(if (active) color else color.copy(alpha = 0.78f), shape)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun DragActionIcon(
    modifier: Modifier,
    color: Color,
    tint: Color,
    @DrawableRes iconRes: Int
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .size(24.dp),
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint
        )
    }
}
