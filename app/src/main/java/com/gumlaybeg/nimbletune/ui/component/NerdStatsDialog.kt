@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.gumlaybeg.nimbletune.ui.component

import android.content.ClipData
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Format
import androidx.media3.common.Player
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AudioNormalizationKey
import com.gumlaybeg.nimbletune.constants.AudioOffload
import com.gumlaybeg.nimbletune.constants.PlaybackClient
import com.gumlaybeg.nimbletune.constants.PlaybackClientKey
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.playback.PlayerConnection
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils.displayName
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import com.gumlaybeg.nimbletune.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ln
import kotlin.math.round
import kotlin.math.roundToInt

@Composable
fun NerdStatsDialog(
    playerConnection: PlayerConnection,
    mediaMetadata: MediaMetadata,
    currentFormat: FormatEntity?,
    clipboardManager: Clipboard,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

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

    LaunchedEffect(playerConnection) {
        while (isActive) {
            bufferedPercentage = playerConnection.player.bufferedPercentage
            volume = playerConnection.player.volume
            delay(400L)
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

    val stateAccentColor: Color = when {
        playerError != null -> MaterialTheme.colorScheme.error
        playbackState == Player.STATE_READY && isPlaying -> Color(0xFF34C759)
        playbackState == Player.STATE_BUFFERING || isLoading -> MaterialTheme.colorScheme.tertiary
        playbackState == Player.STATE_READY -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                    append(" (")
                    append(info.clientName)
                    if (!info.clientVersion.isNullOrBlank()) {
                        append(" ")
                        append(info.clientVersion)
                    }
                    append(")")
                } else if (!info.clientVersion.isNullOrBlank()) {
                    append(" v")
                    append(info.clientVersion)
                }
                if (info.isCached) {
                    append(" · Cached")
                }
                if (!info.fallbackReason.isNullOrBlank() && !info.requestedClientName.isNullOrBlank()) {
                    append(" [Fallback from ")
                    append(info.requestedClientName)
                    append(": ")
                    append(info.fallbackReason)
                    append("]")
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
            1 -> "1 ch (Mono)"
            2 -> "2 ch (Stereo)"
            else -> "$ch ch"
        }
    } ?: unknownLabel

    val bitrateValue = currentFormat?.bitrate?.takeIf { it > 0 }
        ?: activeAudioFormat?.bitrate?.takeIf { it != Format.NO_VALUE && it > 0 }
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

    val speedText = String.format(Locale.US, "%.2fx", playbackParameters.speed)
    val semitones = round(12.0 * ln(playbackParameters.pitch.toDouble().coerceAtLeast(0.01)) / ln(2.0)).toInt()
    val semitoneSign = if (semitones > 0) "+" else ""
    val pitchText = String.format(Locale.US, "%.2fx (%s%d st)", playbackParameters.pitch, semitoneSign, semitones)

    val loudnessText = currentFormat?.loudnessDb?.let {
        String.format(Locale.US, "%.2f dB", it)
    } ?: unknownLabel

    val bufferText = if (mediaMetadata.isLocal) "100% (Local)" else "$bufferedPercentage%"
    val volumeText = "${(volume * 100).roundToInt()}%"
    val offloadText = if (audioOffload) "Enabled" else "Disabled"
    val normText = if (audioNormalization) "Enabled" else "Disabled"
    val videoStreamText = if (mediaMetadata.isVideo) {
        playbackClientInfo?.videoQualityLabel ?: unknownLabel
    } else {
        stringResource(R.string.nerd_stats_video_none)
    }

    val statRows = buildList {
        add(stringResource(R.string.nerd_stats_state) to if (isLoading && playbackState == Player.STATE_READY) "$stateText · ${stringResource(R.string.nerd_stats_loading_ahead)}" else stateText)
        add(stringResource(R.string.nerd_stats_client) to clientText)
        add(stringResource(R.string.nerd_stats_video_quality) to videoStreamText)
        add(stringResource(R.string.nerd_stats_codec) to codecDisplay)
        add(stringResource(R.string.nerd_stats_sample_rate) to sampleRateText)
        add(stringResource(R.string.nerd_stats_channels) to channelsText)
        add(stringResource(R.string.bitrate) to bitrateText)
        add(stringResource(R.string.file_size) to sizeText)
        add(stringResource(R.string.nerd_stats_speed) to speedText)
        add(stringResource(R.string.nerd_stats_pitch) to pitchText)
        add(stringResource(R.string.nerd_stats_buffer) to bufferText)
        add(stringResource(R.string.volume) to volumeText)
        if (!mediaMetadata.isLocal) {
            add(stringResource(R.string.loudness) to loudnessText)
            add("Itag" to (currentFormat?.itag?.toString() ?: unknownLabel))
        }
        add(stringResource(R.string.nerd_stats_offload) to offloadText)
        add(stringResource(R.string.nerd_stats_normalization) to normText)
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
        }
        val formatAnalysisSource: (String) -> String = { source ->
            if (source == "api") "ReccoBeats API" else "Phone ($source)"
        }
        if (autoMixState.enabled && autoMixState.currentAnalysis != null) {
            val cur = autoMixState.currentAnalysis!!
            add(
                stringResource(R.string.auto_mix_current_track) to
                    "${cur.bpm?.let { "${it.roundToInt()} BPM" } ?: "?"} · ${cur.keyLabel ?: "?"} (${(cur.confidence * 100).roundToInt()}%) · ${formatAnalysisSource(cur.source)}"
            )
        }
        if (autoMixState.enabled && autoMixState.nextAnalysis != null) {
            val nxt = autoMixState.nextAnalysis!!
            add(
                stringResource(R.string.auto_mix_next_track) to
                    "${nxt.bpm?.let { "${it.roundToInt()} BPM" } ?: "?"} · ${nxt.keyLabel ?: "?"} (${(nxt.confidence * 100).roundToInt()}%) · ${formatAnalysisSource(nxt.source)}"
            )
        }
        if (!autoMixState.lastTransitionSummary.isNullOrBlank()) {
            add(stringResource(R.string.auto_mix_last_blend) to autoMixState.lastTransitionSummary!!)
        }
        add(stringResource(R.string.media_id) to mediaMetadata.id)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val isDismissing = remember { androidx.compose.runtime.mutableStateOf(false) }

    val animateDismiss: () -> Unit = {
        if (!isDismissing.value) {
            isDismissing.value = true
            coroutineScope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                onDismiss()
            }
        }
    }

    com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag("nerd_stats_dialog"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.graph_up_bold_duotone),
                            contentDescription = stringResource(R.string.nerd_stats),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nerd_stats),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = mediaMetadata.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Live status banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = stateAccentColor.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(stateAccentColor)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stateText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = bufferText,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick highlight row for Speed & Pitch
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HighlightStatPill(
                    label = stringResource(R.string.nerd_stats_speed),
                    value = speedText,
                    modifier = Modifier.weight(1f)
                )
                HighlightStatPill(
                    label = stringResource(R.string.nerd_stats_pitch),
                    value = pitchText,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                statRows.forEach { (label, value) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                clipboardManager.nativeClipboard.setPrimaryClip(
                                    ClipData.newPlainText(label, AnnotatedString(value))
                                )
                                Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                MorphingTextButton(
                    onClick = {
                        val dump = buildString {
                            appendLine("Track: ${mediaMetadata.title} — ${mediaMetadata.artists.joinToString { it.name }}")
                            statRows.forEach { (k, v) -> appendLine("$k: $v") }
                        }
                        clipboardManager.nativeClipboard.setPrimaryClip(
                            ClipData.newPlainText("Nerd Stats", AnnotatedString(dump))
                        )
                        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("nerd_stats_copy_all_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.solar_copy),
                        contentDescription = stringResource(R.string.nerd_stats_copy_all),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.nerd_stats_copy_all))
                }

                MorphingTextButton(
                    onClick = animateDismiss,
                    modifier = Modifier.testTag("nerd_stats_close_button")
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
private fun HighlightStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
