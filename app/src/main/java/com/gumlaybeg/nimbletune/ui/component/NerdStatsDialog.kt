@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.gumlaybeg.nimbletune.ui.component

import android.content.ClipData
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Format
import androidx.media3.common.Player
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AudioNormalizationKey
import com.gumlaybeg.nimbletune.constants.AudioOffload
import com.gumlaybeg.nimbletune.constants.PlaybackClient
import com.gumlaybeg.nimbletune.constants.PlaybackClientKey
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.playback.AutoMixTransitionPoint
import com.gumlaybeg.nimbletune.playback.AutoMixUiState
import com.gumlaybeg.nimbletune.playback.PlayerConnection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils.displayName
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.round
import kotlin.math.roundToInt

private val IosGreen = Color(0xFF34C759)
private val IosBlue = Color(0xFF0A84FF)
private val IosOrange = Color(0xFFFF9F0A)
private val IosRed = Color(0xFFFF453A)

@Composable
fun NerdStatsDialog(
    playerConnection: PlayerConnection,
    mediaMetadata: MediaMetadata,
    currentFormat: FormatEntity?,
    clipboardManager: Clipboard,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = FresnelTheme.colors

    val playbackState by playerConnection.playbackState.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isLoading by playerConnection.isLoading.collectAsState()
    val playbackParameters by playerConnection.playbackParameters.collectAsState()
    val activeAudioFormat by playerConnection.activeAudioFormat.collectAsState()
    val playbackClientInfo by playerConnection.currentPlaybackClient.collectAsState()
    val playerError by playerConnection.error.collectAsState()
    val autoMixState by playerConnection.autoMixState.collectAsState()

    val preferredClient by rememberEnumPreference(PlaybackClientKey, PlaybackClient.AUTO)
    val audioOffload by rememberPreference(AudioOffload, false)
    val audioNormalization by rememberPreference(AudioNormalizationKey, true)

    var bufferedPercentage by remember { mutableIntStateOf(playerConnection.player.bufferedPercentage) }
    var volume by remember { mutableFloatStateOf(playerConnection.player.volume) }
    var liveSpeed by remember { mutableFloatStateOf(playerConnection.player.playbackParameters.speed) }
    var livePitch by remember { mutableFloatStateOf(playerConnection.player.playbackParameters.pitch) }

    LaunchedEffect(playerConnection) {
        while (isActive) {
            bufferedPercentage = playerConnection.player.bufferedPercentage
            volume = playerConnection.player.volume
            val params = playerConnection.player.playbackParameters
            liveSpeed = params.speed
            livePitch = params.pitch
            delay(140L)
        }
    }

    val stateText = when {
        playerError != null -> stringResource(
            R.string.nerd_stats_state_error,
            playerError?.errorCodeName ?: "UNKNOWN"
        )
        playbackState == Player.STATE_BUFFERING -> stringResource(R.string.nerd_stats_state_loading)
        playbackState == Player.STATE_READY && isPlaying -> stringResource(R.string.nerd_stats_state_ready_playing)
        playbackState == Player.STATE_READY -> stringResource(R.string.nerd_stats_state_ready_paused)
        playbackState == Player.STATE_ENDED -> stringResource(R.string.nerd_stats_state_ended)
        else -> stringResource(R.string.nerd_stats_state_idle)
    }

    val stateAccentColor = when {
        playerError != null -> IosRed
        playbackState == Player.STATE_READY && isPlaying -> IosGreen
        playbackState == Player.STATE_BUFFERING || isLoading -> IosOrange
        playbackState == Player.STATE_READY -> IosBlue
        else -> colors.secondaryContent
    }

    val localLabel = stringResource(R.string.nerd_stats_client_local)
    val cachedLabel = stringResource(R.string.nerd_stats_client_cached)
    val unknownLabel = stringResource(R.string.unknown)

    val clientText = when {
        mediaMetadata.isLocal || playbackClientInfo?.isLocal == true -> localLabel
        playbackClientInfo?.clientName != null -> {
            val info = playbackClientInfo!!
            buildString {
                append(info.friendlyName ?: info.clientName)
                if (info.friendlyName != null && info.friendlyName != info.clientName) {
                    append(" (${info.clientName}")
                    if (!info.clientVersion.isNullOrBlank()) append(" ${info.clientVersion}")
                    append(")")
                } else if (!info.clientVersion.isNullOrBlank()) {
                    append(" v${info.clientVersion}")
                }
                if (info.isCached) append(" · Cached")
                if (!info.fallbackReason.isNullOrBlank() && !info.requestedClientName.isNullOrBlank()) {
                    append(" [Fallback: ${info.requestedClientName}]")
                }
            }
        }
        playbackClientInfo?.isCached == true -> cachedLabel
        else -> "${preferredClient.displayName()} (Pending)"
    }

    val mime = currentFormat?.mimeType
        ?: activeAudioFormat?.containerMimeType
        ?: activeAudioFormat?.sampleMimeType
    val codec = currentFormat?.codecs?.takeIf { it.isNotBlank() }
        ?: activeAudioFormat?.codecs?.takeIf { it.isNotBlank() }
        ?: activeAudioFormat?.sampleMimeType
    val codecDisplay = when {
        codec != null && mime != null && codec != mime -> "$codec ($mime)"
        codec != null -> codec
        mime != null -> mime
        else -> unknownLabel
    }

    val sampleRateValue = currentFormat?.sampleRate?.takeIf { it > 0 }
        ?: activeAudioFormat?.sampleRate?.takeIf { it != Format.NO_VALUE && it > 0 }
    val sampleRateText = sampleRateValue?.let {
        "${NumberFormat.getIntegerInstance().format(it)} Hz"
    } ?: unknownLabel

    val channelsText = activeAudioFormat?.channelCount?.takeIf { it != Format.NO_VALUE && it > 0 }?.let { ch ->
        when (ch) {
            1 -> "Mono (1 ch)"
            2 -> "Stereo (2 ch)"
            else -> "$ch ch"
        }
    } ?: unknownLabel

    val bitrateValue = currentFormat?.bitrate?.takeIf { it > 0 }
        ?: activeAudioFormat?.bitrate?.takeIf { it != Format.NO_VALUE && it > 0 }
    val bitrateShort = bitrateValue?.let { "${it / 1000} kbps" } ?: "—"
    val bitrateText = bitrateValue?.let { "${it / 1000} kbps" } ?: unknownLabel

    val sizeText = remember(mediaMetadata.isLocal, mediaMetadata.localPath, currentFormat?.contentLength) {
        val localFile = mediaMetadata.localPath?.let { File(it) }
        when {
            mediaMetadata.isLocal && localFile != null && localFile.exists() ->
                Formatter.formatShortFileSize(context, localFile.length())
            currentFormat?.contentLength != null && currentFormat.contentLength > 0L ->
                Formatter.formatShortFileSize(context, currentFormat.contentLength)
            else -> null
        }
    } ?: unknownLabel

    val effectiveSpeed = if (autoMixState.isTransitionActive) autoMixState.liveSpeedMultiplier else liveSpeed
    val effectivePitchRatio = if (autoMixState.isTransitionActive) {
        playbackParameters.pitch.takeIf { it.isFinite() && it > 0.01f } ?: livePitch
    } else {
        livePitch
    }
    val exactSemitones = if (autoMixState.isTransitionActive) {
        autoMixState.livePitchSemitones
    } else {
        (12.0 * ln(effectivePitchRatio.toDouble().coerceAtLeast(0.01)) / ln(2.0)).toFloat()
    }
    val speedText = String.format(Locale.US, "%.2fx", effectiveSpeed)
    val semitoneSign = if (exactSemitones > 0.005f) "+" else ""
    val semitoneStr = if (abs(exactSemitones) < 0.01f) {
        "0.00 st"
    } else {
        String.format(Locale.US, "%s%.2f st", semitoneSign, exactSemitones)
    }
    val pitchText = String.format(Locale.US, "%.2fx (%s)", effectivePitchRatio, semitoneStr)
    val pitchShort = if (abs(exactSemitones) < 0.01f) {
        "0 st"
    } else {
        String.format(Locale.US, "%s%.2f st", semitoneSign, exactSemitones)
    }

    val loudnessText = currentFormat?.loudnessDb?.let {
        String.format(Locale.US, "%.2f dB", it)
    } ?: unknownLabel

    val bufferText = if (mediaMetadata.isLocal) "100%" else "$bufferedPercentage%"
    val volumeText = "${(volume * 100).roundToInt()}%"
    val offloadText = if (audioOffload) "On" else "Off"
    val normText = if (audioNormalization) "On" else "Off"
    val videoStreamText = if (mediaMetadata.isVideo) {
        playbackClientInfo?.videoQualityLabel ?: unknownLabel
    } else {
        stringResource(R.string.nerd_stats_video_none)
    }

    val formatAnalysisSource: (String) -> String = { source ->
        if (source == "api") "ReccoBeats API" else "On-device ($source)"
    }

    val playbackRows = listOf(
        stringResource(R.string.nerd_stats_state) to if (isLoading && playbackState == Player.STATE_READY) "$stateText · ${stringResource(R.string.nerd_stats_loading_ahead)}" else stateText,
        stringResource(R.string.nerd_stats_client) to clientText,
        stringResource(R.string.nerd_stats_buffer) to if (mediaMetadata.isLocal) "100% (Local)" else bufferText,
        stringResource(R.string.volume) to volumeText,
        stringResource(R.string.nerd_stats_speed) to speedText,
        stringResource(R.string.nerd_stats_pitch) to pitchText,
    )

    val streamRows = buildList {
        add(stringResource(R.string.nerd_stats_codec) to codecDisplay)
        add(stringResource(R.string.bitrate) to bitrateText)
        add(stringResource(R.string.nerd_stats_sample_rate) to sampleRateText)
        add(stringResource(R.string.nerd_stats_channels) to channelsText)
        add(stringResource(R.string.file_size) to sizeText)
        add(stringResource(R.string.nerd_stats_video_quality) to videoStreamText)
        if (!mediaMetadata.isLocal) {
            add(stringResource(R.string.loudness) to loudnessText)
            add("Itag" to (currentFormat?.itag?.toString() ?: unknownLabel))
        }
    }

    val processingRows = listOf(
        stringResource(R.string.nerd_stats_offload) to offloadText,
        stringResource(R.string.nerd_stats_normalization) to normText,
    )

    val autoMixRows = buildList {
        add(
            stringResource(R.string.auto_mix) to when {
                !autoMixState.enabled -> stringResource(androidx.compose.ui.R.string.state_off)
                autoMixState.isTransitionActive -> stringResource(R.string.auto_mix_status_blending)
                autoMixState.plannedTransition != null -> autoMixState.plannedTransition!!.formatCompactSummary()
                autoMixState.currentAnalysis != null -> {
                    val cur = autoMixState.currentAnalysis!!
                    "${cur.bpm?.roundToInt() ?: "?"} BPM · ${cur.keyLabel ?: "?"}"
                }
                else -> autoMixState.detailMessage ?: stringResource(R.string.auto_mix_status_analyzing)
            }
        )
        if (autoMixState.enabled) {
            add(stringResource(R.string.auto_mix_activity) to autoMixState.activity)
            val livePitchLabel = String.format(
                Locale.US,
                "%s (%.2fx · %s)",
                semitoneStr,
                effectiveSpeed,
                autoMixState.livePhase,
            )
            add("Live pitch & tempo" to livePitchLabel)
            autoMixState.currentAnalysis?.let { cur ->
                add(
                    stringResource(R.string.auto_mix_current_track) to
                        "${cur.bpm?.let { "${it.roundToInt()} BPM" } ?: "?"} · ${cur.keyLabel ?: "?"} (${(cur.confidence * 100).roundToInt()}%) · ${formatAnalysisSource(cur.source)}"
                )
            }
            autoMixState.nextAnalysis?.let { nxt ->
                add(
                    stringResource(R.string.auto_mix_next_track) to
                        "${nxt.bpm?.let { "${it.roundToInt()} BPM" } ?: "?"} · ${nxt.keyLabel ?: "?"} (${(nxt.confidence * 100).roundToInt()}%) · ${formatAnalysisSource(nxt.source)}"
                )
            }
        }
        autoMixState.lastTransitionSummary?.takeIf { it.isNotBlank() }?.let { summary ->
            add(stringResource(R.string.auto_mix_last_blend) to summary)
        }
    }

    val allStatRows = playbackRows + streamRows + processingRows + autoMixRows + listOf(
        stringResource(R.string.media_id) to mediaMetadata.id
    )

    val copyValue: (String, String) -> Unit = { label, value ->
        clipboardManager.nativeClipboard.setPrimaryClip(
            ClipData.newPlainText(label, AnnotatedString(value))
        )
        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.groupedBackground,
        modifier = Modifier.testTag("nerd_stats_dialog"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp)
        ) {
            // iOS Sheet Navigation Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.systemGray5)
                        .clickable(onClick = onDismiss)
                        .testTag("nerd_stats_close_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.solar_close),
                        contentDescription = stringResource(android.R.string.ok),
                        tint = colors.content,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.nerd_stats),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = mediaMetadata.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .clickable {
                            val dump = buildString {
                                appendLine("Track: ${mediaMetadata.title} — ${mediaMetadata.artists.joinToString { it.name }}")
                                allStatRows.forEach { (k, v) -> appendLine("$k: $v") }
                            }
                            copyValue("Nerd Stats", dump)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("nerd_stats_copy_all_button"),
                ) {
                    Text(
                        text = stringResource(R.string.copy),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Live status & 3-up iOS summary card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.elevatedBackground)
                        .border(0.5.dp, colors.separator.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(stateAccentColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stateText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.content,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = bufferText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = stateAccentColor,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        IosMetricTile(
                            label = stringResource(R.string.nerd_stats_speed),
                            value = speedText,
                            modifier = Modifier.weight(1f),
                        )
                        IosMetricTile(
                            label = stringResource(R.string.nerd_stats_pitch),
                            value = pitchShort,
                            modifier = Modifier.weight(1f),
                        )
                        IosMetricTile(
                            label = stringResource(R.string.bitrate),
                            value = bitrateShort,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Auto-Mix Transition Graph (BPM + Pitch/Key)
                if (autoMixState.enabled || autoMixState.transitionHistory.isNotEmpty()) {
                    AutoMixTransitionGraphCard(
                        autoMixState = autoMixState,
                    )
                }

                IosStatSection(
                    title = stringResource(R.string.nerd_stats_section_playback),
                    rows = playbackRows,
                    onCopy = copyValue,
                )

                IosStatSection(
                    title = stringResource(R.string.nerd_stats_section_stream),
                    rows = streamRows,
                    onCopy = copyValue,
                )

                IosStatSection(
                    title = stringResource(R.string.nerd_stats_section_processing),
                    rows = processingRows,
                    onCopy = copyValue,
                )

                IosStatSection(
                    title = stringResource(R.string.auto_mix),
                    rows = autoMixRows,
                    onCopy = copyValue,
                )

                IosStatSection(
                    title = stringResource(R.string.nerd_stats_section_track),
                    rows = listOf(stringResource(R.string.media_id) to mediaMetadata.id),
                    onCopy = copyValue,
                )

                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun IosMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = FresnelTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.groupedBackground)
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AutoMixTransitionGraphCard(
    autoMixState: AutoMixUiState,
) {
    val colors = FresnelTheme.colors
    val recorded = autoMixState.transitionHistory
    val plan = autoMixState.activeAppliedPlan ?: autoMixState.plannedTransition

    val isPreview = recorded.size < 2 && plan != null
    val points: List<AutoMixTransitionPoint> = remember(recorded, plan) {
        if (recorded.size >= 2) {
            recorded
        } else if (plan != null) {
            val startBpm = plan.targetBpm?.let { it * plan.speedMultiplier } ?: plan.sourceBpm
            val endBpm = plan.targetBpm ?: plan.sourceBpm
            val startPitch = plan.pitchSemitones
            (0..20).map { i ->
                val f = i / 20f
                val blendDone = f >= 0.45f
                val restoreFrac = if (blendDone) ((f - 0.45f) / 0.55f).coerceIn(0f, 1f) else 0f
                val curSpeed = plan.speedMultiplier + (1f - plan.speedMultiplier) * restoreFrac
                AutoMixTransitionPoint(
                    progress = f,
                    bpm = if (startBpm != null && endBpm != null) startBpm + (endBpm - startBpm) * restoreFrac else startBpm ?: endBpm,
                    pitchSemitones = startPitch * (1f - restoreFrac),
                    speedMultiplier = curSpeed,
                    phase = if (!blendDone) "Blend" else "Restore",
                )
            }
        } else {
            emptyList()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "autoMixGraphPulse")
    val previewSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "autoMixPreviewSweep",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "autoMixPulse",
    )

    val activePlayheadProgress = when {
        autoMixState.isTransitionActive -> autoMixState.liveProgress.coerceIn(0f, 1f)
        isPreview -> previewSweep
        else -> (points.lastOrNull()?.progress ?: 1f).coerceIn(0f, 1f)
    }

    val bpmValues = points.mapNotNull { it.bpm }
    val minBpm = bpmValues.minOrNull()?.let { it - 4f } ?: 80f
    val maxBpm = bpmValues.maxOrNull()?.let { it + 4f } ?: 140f
    val bpmSpan = (maxBpm - minBpm).coerceAtLeast(6f)

    val maxAbsPitch = (points.maxOfOrNull { abs(it.pitchSemitones) } ?: 1f).coerceAtLeast(1f)
    val pitchBound = (maxAbsPitch + 0.5f).coerceAtLeast(1.5f)

    val playheadPoint = remember(points, activePlayheadProgress) {
        if (points.isEmpty()) null
        else if (points.size == 1) points.first()
        else {
            val idx = points.indexOfLast { it.progress <= activePlayheadProgress }.coerceIn(0, points.lastIndex)
            val nextIdx = (idx + 1).coerceAtMost(points.lastIndex)
            val a = points[idx]
            val b = points[nextIdx]
            val segSpan = (b.progress - a.progress).takeIf { it > 0.0001f } ?: 1f
            val localT = ((activePlayheadProgress - a.progress) / segSpan).coerceIn(0f, 1f)
            AutoMixTransitionPoint(
                progress = activePlayheadProgress,
                bpm = if (a.bpm != null && b.bpm != null) a.bpm + (b.bpm - a.bpm) * localT else a.bpm ?: b.bpm,
                pitchSemitones = a.pitchSemitones + (b.pitchSemitones - a.pitchSemitones) * localT,
                speedMultiplier = a.speedMultiplier + (b.speedMultiplier - a.speedMultiplier) * localT,
                phase = if (localT < 0.5f) a.phase else b.phase,
            )
        }
    }

    val latestBpm = playheadPoint?.bpm ?: bpmValues.lastOrNull()
    val firstBpm = bpmValues.firstOrNull()
    val livePitchDisplay = if (autoMixState.isTransitionActive) {
        autoMixState.livePitchSemitones
    } else {
        playheadPoint?.pitchSemitones ?: points.lastOrNull()?.pitchSemitones ?: 0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("automix_transition_graph"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.auto_mix_graph_title).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp,
                ),
                color = colors.secondaryContent,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (autoMixState.isTransitionActive || isPreview) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                (if (autoMixState.isTransitionActive) IosGreen else colors.accent).copy(alpha = pulseAlpha)
                            )
                    )
                }
                Text(
                    text = when {
                        autoMixState.isTransitionActive -> "${autoMixState.livePhase} · ${(activePlayheadProgress * 100).roundToInt()}%"
                        isPreview -> "${stringResource(R.string.auto_mix_graph_preview)} · ${(activePlayheadProgress * 100).roundToInt()}%"
                        recorded.size >= 2 -> stringResource(R.string.auto_mix_graph_live)
                        else -> stringResource(R.string.auto_mix_graph_waiting)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (autoMixState.isTransitionActive) IosGreen else colors.accent,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.elevatedBackground)
                .border(0.5.dp, colors.separator.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Legend row with live interpolated BPM and Pitch values
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                GraphLegendPill(
                    color = IosBlue,
                    label = if (firstBpm != null && latestBpm != null) {
                        String.format(Locale.US, "BPM %.1f", latestBpm)
                    } else {
                        "BPM"
                    },
                )
                GraphLegendPill(
                    color = IosOrange,
                    label = String.format(Locale.US, "Pitch %+.2f st", livePitchDisplay),
                )
            }

            if (points.size < 2) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.groupedBackground),
                ) {
                    Text(
                        text = stringResource(R.string.auto_mix_graph_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryContent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Left Y-axis labels (BPM)
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .height(118.dp)
                            .width(34.dp),
                    ) {
                        Text(
                            text = "${maxBpm.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosBlue,
                        )
                        Text(
                            text = "${((maxBpm + minBpm) / 2f).roundToInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosBlue.copy(alpha = 0.72f),
                        )
                        Text(
                            text = "${minBpm.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosBlue,
                        )
                    }

                    val gridColor = colors.separator.copy(alpha = 0.45f)
                    val zeroPitchColor = IosOrange.copy(alpha = 0.35f)
                    val playheadLineColor = if (autoMixState.isTransitionActive) IosGreen else colors.content.copy(alpha = 0.45f)
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(118.dp)
                            .padding(horizontal = 4.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val padY = 8f
                        val usableH = (h - padY * 2f).coerceAtLeast(1f)

                        // Horizontal subtle grid lines
                        val gridStroke = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (g in 0..2) {
                            val gy = padY + usableH * (g / 2f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1f,
                                pathEffect = gridStroke,
                            )
                        }

                        // Baseline for 0 semitones
                        val zeroY = padY + usableH * 0.5f
                        drawLine(
                            color = zeroPitchColor,
                            start = Offset(0f, zeroY),
                            end = Offset(w, zeroY),
                            strokeWidth = 1.2f,
                        )

                        // BPM Curve + Area Fill
                        val bpmPts = points.mapIndexedNotNull { idx, pt ->
                            val bpm = pt.bpm ?: return@mapIndexedNotNull null
                            val x = w * pt.progress.coerceIn(0f, 1f).let {
                                if (points.size > 1 && points.first().progress == points.last().progress) idx.toFloat() / (points.size - 1) else it
                            }
                            val y = padY + usableH * (1f - ((bpm - minBpm) / bpmSpan).coerceIn(0f, 1f))
                            Offset(x, y)
                        }
                        if (bpmPts.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(bpmPts.first().x, bpmPts.first().y)
                                for (i in 1 until bpmPts.size) {
                                    lineTo(bpmPts[i].x, bpmPts[i].y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(bpmPts.last().x, h - padY)
                                lineTo(bpmPts.first().x, h - padY)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(IosBlue.copy(alpha = 0.24f), Color.Transparent),
                                ),
                            )
                            drawPath(
                                path = linePath,
                                color = IosBlue.copy(alpha = if (isPreview) 0.48f else 1f),
                                style = Stroke(
                                    width = 4f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = if (isPreview) PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f) else null,
                                ),
                            )
                        }

                        // Pitch/Key Curve (semitones)
                        val pitchPts = points.mapIndexed { idx, pt ->
                            val x = w * pt.progress.coerceIn(0f, 1f).let {
                                if (points.size > 1 && points.first().progress == points.last().progress) idx.toFloat() / (points.size - 1) else it
                            }
                            val norm = ((pt.pitchSemitones + pitchBound) / (pitchBound * 2f)).coerceIn(0f, 1f)
                            val y = padY + usableH * (1f - norm)
                            Offset(x, y)
                        }
                        if (pitchPts.size >= 2) {
                            val pitchPath = Path().apply {
                                moveTo(pitchPts.first().x, pitchPts.first().y)
                                for (i in 1 until pitchPts.size) {
                                    lineTo(pitchPts[i].x, pitchPts[i].y)
                                }
                            }
                            drawPath(
                                path = pitchPath,
                                color = IosOrange.copy(alpha = if (isPreview) 0.52f else 1f),
                                style = Stroke(
                                    width = 3.5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = if (isPreview) PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) else null,
                                ),
                            )
                        }

                        // Animated vertical playhead cursor + active BPM/Pitch dots
                        val playheadX = (w * activePlayheadProgress).coerceIn(0f, w)
                        drawLine(
                            color = playheadLineColor,
                            start = Offset(playheadX, padY),
                            end = Offset(playheadX, h - padY),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
                        )

                        playheadPoint?.let { hp ->
                            hp.bpm?.let { bpm ->
                                val by = padY + usableH * (1f - ((bpm - minBpm) / bpmSpan).coerceIn(0f, 1f))
                                drawCircle(color = IosBlue.copy(alpha = pulseAlpha * 0.45f), radius = 12f, center = Offset(playheadX, by))
                                drawCircle(color = IosBlue, radius = 6f, center = Offset(playheadX, by))
                            }
                            val pNorm = ((hp.pitchSemitones + pitchBound) / (pitchBound * 2f)).coerceIn(0f, 1f)
                            val py = padY + usableH * (1f - pNorm)
                            drawCircle(color = IosOrange.copy(alpha = pulseAlpha * 0.45f), radius = 12f, center = Offset(playheadX, py))
                            drawCircle(color = IosOrange, radius = 6f, center = Offset(playheadX, py))
                        }
                    }

                    // Right Y-axis labels (Pitch semitones)
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .height(118.dp)
                            .width(36.dp),
                    ) {
                        Text(
                            text = String.format(Locale.US, "+%.1f", pitchBound),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosOrange,
                        )
                        Text(
                            text = "0 st",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosOrange.copy(alpha = 0.72f),
                        )
                        Text(
                            text = String.format(Locale.US, "-%.1f", pitchBound),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = IosOrange,
                        )
                    }
                }

                // X-axis key & timeline labels
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp),
                ) {
                    Text(
                        text = plan?.sourceKey?.let { "Blend · $it" } ?: "Blend (0%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.secondaryContent,
                    )
                    Text(
                        text = plan?.keyShiftLabel ?: "Restore",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.content.copy(alpha = 0.72f),
                    )
                    Text(
                        text = plan?.targetKey?.let { "$it · 100%" } ?: "Target (100%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.secondaryContent,
                    )
                }
            }
        }
    }
}

@Composable
private fun GraphLegendPill(
    color: Color,
    label: String,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun IosStatSection(
    title: String,
    rows: List<Pair<String, String>>,
    onCopy: (String, String) -> Unit,
) {
    val colors = FresnelTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
            ),
            color = colors.secondaryContent,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.elevatedBackground)
                .border(0.5.dp, colors.separator.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
        ) {
            rows.forEachIndexed { index, (label, value) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopy(label, value) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.content,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.secondaryContent,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (index < rows.lastIndex) {
                    FresnelHairlineDivider(insetStart = 14.dp)
                }
            }
        }
    }
}
