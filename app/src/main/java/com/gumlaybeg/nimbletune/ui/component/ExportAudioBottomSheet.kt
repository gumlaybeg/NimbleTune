package com.gumlaybeg.nimbletune.ui.component

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.playback.ExportAudioService
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelGroupedSection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils.ExportQuality

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportAudioBottomSheet(
    mediaMetadata: MediaMetadata,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val fresnelColors = FresnelTheme.colors

    var selectedQuality by remember(mediaMetadata.id) { mutableStateOf(ExportQuality.ORIGINAL) }
    val exportStates by ExportAudioService.exportStates.collectAsState()
    val currentJobState = exportStates[mediaMetadata.id]
    val activeDownloading = currentJobState as? ExportAudioService.ExportJobState.Downloading
    val completedState = currentJobState as? ExportAudioService.ExportJobState.Completed
    val failedState = currentJobState as? ExportAudioService.ExportJobState.Failed

    FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = fresnelColors.groupedBackground,
        modifier = Modifier.testTag("export_audio_sheet"),
    ) { dismissSheet ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Apple Music header row with 56dp rounded artwork
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(fresnelColors.systemGray5)
                        .border(
                            width = 0.5.dp,
                            color = fresnelColors.separator.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = mediaMetadata.thumbnailUrl,
                        contentDescription = mediaMetadata.title,
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.music_note_2_linear),
                        error = painterResource(R.drawable.music_note_2_linear),
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.export_audio),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = fresnelColors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = mediaMetadata.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fresnelColors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val artistsLabel = mediaMetadata.artists.joinToString(", ") { it.name }
                    if (artistsLabel.isNotBlank()) {
                        Text(
                            text = artistsLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = fresnelColors.tertiaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Status banner when downloading / completed / failed
            if (activeDownloading != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = fresnelColors.elevatedBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            0.5.dp,
                            fresnelColors.accent.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp),
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.solar_download),
                                contentDescription = null,
                                tint = fresnelColors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.export_started, mediaMetadata.title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = fresnelColors.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (activeDownloading.progressFraction >= 0f) {
                            LinearProgressIndicator(
                                progress = { activeDownloading.progressFraction },
                                color = fresnelColors.accent,
                                trackColor = fresnelColors.systemGray5,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = fresnelColors.accent,
                                trackColor = fresnelColors.systemGray5,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }
            } else if (completedState != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = fresnelColors.elevatedBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            0.5.dp,
                            fresnelColors.accent.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp),
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.check_circle_bold_duotone),
                            contentDescription = null,
                            tint = fresnelColors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.export_completed_path,
                                completedState.title,
                                completedState.displayPath,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = fresnelColors.content,
                        )
                    }
                }
            } else if (failedState != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.export_failed, failedState.title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = failedState.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Grouped Apple Music quality picker
            FresnelGroupedSection(
                title = stringResource(R.string.export_quality),
                cornerRadius = 18.dp,
            ) {
                val entries = ExportQuality.entries
                entries.forEachIndexed { index, quality ->
                    val isSelected = selectedQuality == quality
                    val (labelRes, descRes) = when (quality) {
                        ExportQuality.ORIGINAL -> R.string.export_quality_original to R.string.export_quality_original_desc
                        ExportQuality.HIGH -> R.string.export_quality_high to R.string.export_quality_high_desc
                        ExportQuality.MEDIUM -> R.string.export_quality_medium to R.string.export_quality_medium_desc
                        ExportQuality.LOW -> R.string.export_quality_low to R.string.export_quality_low_desc
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_quality_${quality.name.lowercase()}")
                            .clickable { selectedQuality = quality }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isSelected) {
                                    R.drawable.check_circle_bold_duotone
                                } else {
                                    R.drawable.solar_radio_unchecked
                                }
                            ),
                            contentDescription = null,
                            tint = if (isSelected) fresnelColors.accent else fresnelColors.tertiaryContent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = fresnelColors.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(descRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = fresnelColors.secondaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (index < entries.lastIndex) {
                        FresnelHairlineDivider(insetStart = 50.dp)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_info),
                    contentDescription = null,
                    tint = fresnelColors.tertiaryContent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.export_destination_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = fresnelColors.tertiaryContent,
                )
            }

            // Equal-width Apple Music Cancel / Export buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FresnelButton(
                    onClick = dismissSheet,
                    emphasis = FresnelEmphasis.Regular,
                    size = FresnelButtonSize.Large,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_audio_cancel_button"),
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                FresnelButton(
                    onClick = {
                        ExportAudioService.enqueue(context, mediaMetadata, selectedQuality)
                        Toast.makeText(
                            context,
                            context.getString(R.string.export_started, mediaMetadata.title),
                            Toast.LENGTH_SHORT,
                        ).show()
                        dismissSheet()
                    },
                    enabled = activeDownloading == null,
                    emphasis = FresnelEmphasis.Prominent,
                    size = FresnelButtonSize.Large,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_audio_confirm_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.solar_download),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.export_start),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
