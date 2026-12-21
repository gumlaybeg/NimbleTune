package com.gumlaybeg.nimbletune.ui.player

import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.VideoQuality
import com.gumlaybeg.nimbletune.constants.VideoQualityKey
import com.gumlaybeg.nimbletune.playback.MusicVideoEngine
import com.gumlaybeg.nimbletune.ui.fresnel.ContinuousRoundedRectangle
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.IosTypography
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import kotlin.math.roundToInt

/**
 * Displays the active music video picture from [MusicVideoEngine], fitted or cropped
 * to its bounds. Fades in smoothly once the first frame lands on this surface so the
 * caller's artwork remains visible underneath while loading.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun MusicVideoSurface(
    videoId: String,
    fit: Boolean,
    onRenderedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    priority: Int = 1,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isForeground = true
                Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var textureView by remember { mutableStateOf<TextureView?>(null) }
    DisposableEffect(textureView, isForeground, priority) {
        val target = textureView
        val release = if (target != null && isForeground) {
            MusicVideoEngine.claim(target, priority)
        } else {
            null
        }
        onDispose { release?.invoke() }
    }

    val shown by MusicVideoEngine.shownVideoId.collectAsStateWithLifecycle()
    val frameOn by MusicVideoEngine.frameOn.collectAsStateWithLifecycle()
    val aspect by MusicVideoEngine.aspect.collectAsStateWithLifecycle()
    val playing by MusicVideoEngine.playing.collectAsStateWithLifecycle()
    val rendered = textureView != null && frameOn === textureView && shown == videoId

    val keepAwake = rendered && playing
    LaunchedEffect(textureView, keepAwake) {
        textureView?.keepScreenOn = keepAwake
    }

    val report by rememberUpdatedState(onRenderedChanged)
    LaunchedEffect(rendered) { report(rendered) }
    DisposableEffect(Unit) { onDispose { report(false) } }

    val alpha by animateFloatAsState(
        targetValue = if (rendered) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "musicVideoSurfaceAlpha",
    )

    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { context ->
                TextureView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    isOpaque = false
                    this.alpha = 0f
                    textureView = this
                }
            },
            update = { it.alpha = alpha },
            onRelease = { if (textureView === it) textureView = null },
            modifier = Modifier.layout { measurable, constraints ->
                val width = constraints.maxWidth
                val height = if (constraints.hasBoundedHeight) {
                    constraints.maxHeight
                } else {
                    (width / aspect).roundToInt()
                }
                val safeAspect = aspect.coerceIn(0.45f, 2.6f)
                val boundsAspect = width.toFloat() / height.coerceAtLeast(1)
                val wider = boundsAspect > safeAspect
                val (w, h) = if (wider == fit) {
                    (height * safeAspect).roundToInt() to height
                } else {
                    width to (width / safeAspect).roundToInt()
                }
                val placeable = measurable.measure(
                    Constraints.fixed(w.coerceAtLeast(1), h.coerceAtLeast(1))
                )
                layout(width, height) {
                    placeable.place((width - w) / 2, (height - h) / 2)
                }
            },
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun MusicVideoQualitySheet(
    onDismiss: () -> Unit,
) {
    val quality by MusicVideoEngine.quality.collectAsStateWithLifecycle()
    val (storedQuality, onStoredQualityChange) = rememberEnumPreference(
        key = VideoQualityKey,
        defaultValue = VideoQuality.AUTO,
    )
    val colors = FresnelTheme.colors

    FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.video_quality),
        containerColor = colors.elevatedBackground,
    ) { dismissSheet ->
        val cardShape = ContinuousRoundedRectangle(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(cardShape)
                .background(colors.groupedBackground, cardShape)
                .border(0.5.dp, colors.separator.copy(alpha = 0.45f), cardShape),
        ) {
            val active = quality.activeHeight
            quality.options.forEachIndexed { index, option ->
                val selected = storedQuality == option || quality.selected == option
                val label = when (option) {
                    VideoQuality.AUTO -> if (active != null) {
                        "${stringResource(R.string.video_quality_auto)} (${active}p)"
                    } else {
                        stringResource(R.string.video_quality_auto)
                    }
                    VideoQuality.HIGHEST -> if (selected && active != null) {
                        "${stringResource(R.string.video_quality_highest)} (${active}p)"
                    } else {
                        stringResource(R.string.video_quality_highest)
                    }
                    VideoQuality.Q2160P -> stringResource(R.string.video_quality_2160p)
                    VideoQuality.Q1440P -> stringResource(R.string.video_quality_1440p)
                    VideoQuality.Q1080P -> stringResource(R.string.video_quality_1080p)
                    VideoQuality.Q720P -> stringResource(R.string.video_quality_720p)
                    VideoQuality.Q480P -> stringResource(R.string.video_quality_480p)
                    VideoQuality.Q360P -> stringResource(R.string.video_quality_360p)
                }

                if (index > 0) {
                    FresnelHairlineDivider(insetStart = 16.dp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onStoredQualityChange(option)
                            MusicVideoEngine.setVideoQuality(option)
                            dismissSheet()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = IosTypography.body.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (selected) colors.accent else colors.content,
                    )
                    if (selected) {
                        Icon(
                            painter = painterResource(R.drawable.solar_check),
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}
