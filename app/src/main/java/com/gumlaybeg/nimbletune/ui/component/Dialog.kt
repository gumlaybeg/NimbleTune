package com.gumlaybeg.nimbletune.ui.component

import android.content.ClipData
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelEditableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelAlertDialog
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelCascadingMenu
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelMenuItem
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.utils.RichSongDetails
import com.gumlaybeg.nimbletune.utils.SongDetailsFetcher
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSlider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun DefaultDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FresnelAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = icon,
        title = title,
        buttons = buttons,
        content = content,
    )
}

@Composable
fun ListDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    FresnelModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        LazyColumn(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp, max = 560.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            content = content,
        )
    }
}

@Composable
fun TextFieldDialog(
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    initialTextFieldValue: TextFieldValue = TextFieldValue(),
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 10,
    isInputValid: (String) -> Boolean = { it.isNotEmpty() },
    keyboardType: KeyboardType = KeyboardType.Text,
    onDone: (String) -> Unit,
    onDismiss: () -> Unit,
    extraContent: (@Composable () -> Unit)? = null,
) {
    val (textFieldValue, onTextFieldValueChange) = remember {
        mutableStateOf(initialTextFieldValue)
    }

    val focusRequester = remember {
        FocusRequester()
    }

    LaunchedEffect(Unit) {
        delay(300)
        focusRequester.requestFocus()
    }

    DefaultDialog(
        onDismiss = onDismiss,
        modifier = modifier,
        icon = icon,
        title = title,
        buttons = {
            FresnelButton(
                onClick = onDismiss,
                size = FresnelButtonSize.Medium,
            ) {
                Text(text = stringResource(android.R.string.cancel))
            }

            FresnelButton(
                enabled = isInputValid(textFieldValue.text),
                emphasis = GlassEmphasis.Prominent,
                size = FresnelButtonSize.Medium,
                onClick = {
                    onDismiss()
                    onDone(textFieldValue.text)
                }
            ) {
                Text(text = stringResource(android.R.string.ok))
            }
        }
    ) {
        FresnelEditableText(
            value = textFieldValue,
            onValueChange = onTextFieldValueChange,
            placeholderContent = placeholder,
            singleLine = singleLine,
            maxLines = maxLines,
            keyboardOptions = KeyboardOptions(
                imeAction = if (singleLine) ImeAction.Done else ImeAction.None,
                keyboardType = keyboardType
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    onDone(textFieldValue.text)
                    onDismiss()
                }
            ),
            focusRequester = focusRequester,
            modifier = Modifier.fillMaxWidth(),
        )

        extraContent?.invoke()
    }
}

@Composable
fun ActionPromptDialog(
    title: String? = null,
    titleBar: @Composable (RowScope.() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onReset: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    scrollableContent: Boolean = true,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    FresnelAlertDialog(
        onDismissRequest = onDismiss,
        scrollableContent = scrollableContent,
        title = when {
            titleBar != null -> { { Row { titleBar() } } }
            title != null -> {
                {
                    Text(
                        text = title,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            else -> null
        },
        buttons = {
            if (onReset != null) {
                FresnelButton(onClick = onReset, size = FresnelButtonSize.Medium) {
                    Text(stringResource(R.string.reset))
                }
            }
            if (onCancel != null) {
                FresnelButton(onClick = onCancel, size = FresnelButtonSize.Medium) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
            FresnelButton(
                onClick = onConfirm,
                emphasis = GlassEmphasis.Prominent,
                size = FresnelButtonSize.Medium,
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun CounterDialog(
    title: String,
    description: String? = null,
    initialValue: Int,
    upperBound: Int = 100,
    lowerBound: Int = 0,
    unitDisplay: String = "",
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onReset: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
) {
    val tempValue = rememberSaveable {
        mutableIntStateOf(initialValue)
    }
    val colors = FresnelTheme.colors
    FresnelAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        buttons = {
            if (onReset != null) {
                FresnelButton(onClick = onReset, size = FresnelButtonSize.Medium) {
                    Text(stringResource(R.string.reset))
                }
            }
            if (onCancel != null) {
                FresnelButton(onClick = onCancel, size = FresnelButtonSize.Medium) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
            FresnelButton(
                onClick = { onConfirm(tempValue.intValue) },
                emphasis = GlassEmphasis.Prominent,
                size = FresnelButtonSize.Medium,
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryContent,
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${tempValue.intValue}$unitDisplay",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.accent,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FresnelIconButton(
                        onClick = {
                            if (tempValue.intValue > lowerBound) {
                                tempValue.intValue -= 1
                            }
                        },
                        enabled = tempValue.intValue > lowerBound,
                        size = 36.dp,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_minus),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    FresnelIconButton(
                        onClick = {
                            if (tempValue.intValue < upperBound) {
                                tempValue.intValue += 1
                            }
                        },
                        enabled = tempValue.intValue < upperBound,
                        size = 36.dp,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            FresnelSlider(
                value = tempValue.intValue.toFloat(),
                onValueChange = { tempValue.intValue = it.toInt() },
                valueRange = lowerBound.toFloat()..upperBound.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun DetailsDialog(
    mediaMetadata: MediaMetadata,
    currentFormat: FormatEntity?,
    currentPlayCount: Int?,
    volume: Float,
    clipboardManager: Clipboard,
    setVisibility: (newState: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val colors = FresnelTheme.colors

    var richDetails by remember(mediaMetadata.id) { mutableStateOf<RichSongDetails?>(null) }
    var isLoading by remember(mediaMetadata.id) { mutableStateOf(true) }

    LaunchedEffect(mediaMetadata.id) {
        isLoading = true
        richDetails = runCatching { SongDetailsFetcher.fetch(mediaMetadata) }.getOrNull()
        isLoading = false
    }

    fun copyValue(label: String, value: String) {
        val clipData = ClipData.newPlainText(label, AnnotatedString(value))
        clipboardManager.nativeClipboard.setPrimaryClip(clipData)
        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    val unknownLabel = stringResource(R.string.unknown)
    val artistsDisplay = richDetails?.artist
        ?.takeIf { it.isNotBlank() }
        ?: mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { unknownLabel }

    val albumDisplay = richDetails?.albumName
        ?.takeIf { it.isNotBlank() }
        ?: mediaMetadata.album?.title
    val releaseTypeLabel = richDetails?.releaseType ?: "Release"
    val albumMeta = buildString {
        if (!albumDisplay.isNullOrBlank()) {
            append(albumDisplay)
        }
        val extra = buildList {
            richDetails?.releaseType?.let { add(it) }
            richDetails?.trackCount?.takeIf { it > 0 }?.let { count ->
                add(if (count == 1) "1 track" else "$count tracks")
            }
        }.joinToString(" · ")
        if (isNotEmpty() && extra.isNotEmpty()) append(" ($extra)")
        else if (isEmpty() && extra.isNotEmpty()) append(extra)
    }.ifBlank { null }

    val headerSubtitle = buildList {
        add(artistsDisplay)
        richDetails?.releaseType?.let { add(it) }
        richDetails?.releaseDate?.let { add(it.substringAfterLast(", ").takeIf { y -> y.length == 4 } ?: it) }
    }.distinct().joinToString(" · ")

    val creditsSubItems = buildList {
        richDetails?.composers?.takeIf { it.isNotEmpty() }?.let { list ->
            val value = list.joinToString(", ")
            add(
                FresnelMenuItem(
                    id = "credit_composers",
                    title = "Composers",
                    secondaryText = value,
                    iconRes = R.drawable.music_note_2_linear,
                    onClick = { copyValue("Composers", value) },
                )
            )
        }
        richDetails?.lyricists?.takeIf { it.isNotEmpty() }?.let { list ->
            val value = list.joinToString(", ")
            add(
                FresnelMenuItem(
                    id = "credit_lyricists",
                    title = "Lyricists",
                    secondaryText = value,
                    iconRes = R.drawable.solar_text,
                    onClick = { copyValue("Lyricists", value) },
                )
            )
        }
        richDetails?.producers?.takeIf { it.isNotEmpty() }?.let { list ->
            val value = list.joinToString(", ")
            add(
                FresnelMenuItem(
                    id = "credit_producers",
                    title = "Producers",
                    secondaryText = value,
                    iconRes = R.drawable.solar_sort,
                    onClick = { copyValue("Producers", value) },
                )
            )
        }
        richDetails?.label?.takeIf { it.isNotBlank() }?.let { value ->
            add(
                FresnelMenuItem(
                    id = "credit_label",
                    title = "Record Label",
                    secondaryText = value,
                    iconRes = R.drawable.solar_folder,
                    onClick = { copyValue("Record Label", value) },
                )
            )
        }
        richDetails?.copyright?.takeIf { it.isNotBlank() }?.let { value ->
            add(
                FresnelMenuItem(
                    id = "credit_copyright",
                    title = "Copyright",
                    secondaryText = value,
                    iconRes = R.drawable.solar_info,
                    onClick = { copyValue("Copyright", value) },
                )
            )
        }
    }

    val descriptionSubItems = buildList {
        val desc = richDetails?.description
        if (!desc.isNullOrBlank()) {
            add(
                FresnelMenuItem(
                    id = "copy_description",
                    title = "Copy full description",
                    iconRes = R.drawable.solar_copy,
                    onClick = { copyValue("Description", desc) },
                )
            )
            desc.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(18)
                .forEachIndexed { idx, line ->
                    add(
                        FresnelMenuItem(
                            id = "desc_line_$idx",
                            title = line,
                            isDividerBefore = idx == 0,
                            onClick = { copyValue("Description", line) },
                        )
                    )
                }
        }
    }

    val technicalDetails = buildList<Pair<String, String?>> {
        add(stringResource(R.string.media_id) to mediaMetadata.id)
        add(stringResource(R.string.play_count) to (currentPlayCount ?: 0).toString())
        if (!mediaMetadata.isLocal) {
            add("Itag" to currentFormat?.itag?.toString())
        } else {
            add(stringResource(R.string.sort_by_date_released) to mediaMetadata.getDateString())
            add(stringResource(R.string.sort_by_date_modified) to mediaMetadata.getDateModifiedString())
        }
        add(stringResource(R.string.mime_type) to currentFormat?.mimeType)
        add(stringResource(R.string.codecs) to currentFormat?.codecs)
        add(stringResource(R.string.bitrate) to currentFormat?.bitrate?.let { "${it / 1000} Kbps" })
        add(stringResource(R.string.sample_rate) to currentFormat?.sampleRate?.let { "$it Hz" })
        if (!mediaMetadata.isLocal) {
            add(stringResource(R.string.loudness) to currentFormat?.loudnessDb?.let { "$it dB" })
        }
        add(stringResource(R.string.volume) to "${(volume * 100).toInt()}%")
        add(
            stringResource(R.string.file_size) to currentFormat?.contentLength?.let {
                if (mediaMetadata.isLocal && mediaMetadata.localPath != null && File(mediaMetadata.localPath).exists()) {
                    Formatter.formatShortFileSize(context, File(mediaMetadata.localPath).length())
                } else {
                    Formatter.formatShortFileSize(context, it)
                }
            }
        )
        if (mediaMetadata.isLocal) {
            add("Path" to mediaMetadata.localPath)
        }
    }

    val technicalSubItems = technicalDetails.mapIndexed { idx, (label, raw) ->
        val display = raw ?: unknownLabel
        FresnelMenuItem(
            id = "tech_$idx",
            title = label,
            secondaryText = display,
            onClick = { copyValue(label, display) },
        )
    }

    val rootItems = buildList {
        add(
            FresnelMenuItem(
                id = "song_artist",
                title = stringResource(R.string.song_artists),
                secondaryText = artistsDisplay,
                iconRes = R.drawable.user_rounded_linear,
                onClick = { copyValue("Artist", artistsDisplay) },
            )
        )
        if (!albumMeta.isNullOrBlank()) {
            add(
                FresnelMenuItem(
                    id = "song_release",
                    title = releaseTypeLabel,
                    secondaryText = albumMeta,
                    iconRes = R.drawable.vinyl_record_linear,
                    onClick = { copyValue(releaseTypeLabel, albumMeta) },
                )
            )
        }
        richDetails?.releaseDate?.takeIf { it.isNotBlank() }?.let { date ->
            add(
                FresnelMenuItem(
                    id = "song_release_date",
                    title = "Release Date",
                    secondaryText = date,
                    iconRes = R.drawable.solar_info,
                    onClick = { copyValue("Release Date", date) },
                )
            )
        }
        richDetails?.genre?.takeIf { it.isNotBlank() }?.let { genre ->
            add(
                FresnelMenuItem(
                    id = "song_genre",
                    title = "Genre",
                    secondaryText = genre,
                    iconRes = R.drawable.music_library_2_linear,
                    onClick = { copyValue("Genre", genre) },
                )
            )
        }
        val trackNum = richDetails?.trackNumber
        if (trackNum != null && trackNum > 0) {
            val total = richDetails?.trackCount
            val label = if (total != null && total > 0) "$trackNum of $total" else "$trackNum"
            add(
                FresnelMenuItem(
                    id = "song_track_number",
                    title = "Track",
                    secondaryText = label,
                    iconRes = R.drawable.solar_list,
                    onClick = { copyValue("Track", label) },
                )
            )
        }
        richDetails?.explicitness?.takeIf { it.isNotBlank() }?.let { exp ->
            add(
                FresnelMenuItem(
                    id = "song_explicitness",
                    title = "Content Rating",
                    secondaryText = exp,
                    iconRes = R.drawable.solar_warning,
                    onClick = { copyValue("Content Rating", exp) },
                )
            )
        }
        if (creditsSubItems.isNotEmpty()) {
            add(
                FresnelMenuItem(
                    id = "submenu_credits",
                    title = "Composers & Credits",
                    secondaryText = richDetails?.composers?.takeIf { it.isNotEmpty() }?.joinToString(", ")
                        ?: richDetails?.label,
                    iconRes = R.drawable.music_note_2_linear,
                    isDividerBefore = true,
                    subItems = creditsSubItems,
                )
            )
        }
        if (descriptionSubItems.isNotEmpty()) {
            add(
                FresnelMenuItem(
                    id = "submenu_description",
                    title = "YouTube Music Description",
                    secondaryText = richDetails?.description?.lineSequence()?.firstOrNull(),
                    iconRes = R.drawable.solar_text,
                    isDividerBefore = creditsSubItems.isEmpty(),
                    subItems = descriptionSubItems,
                )
            )
        }
        add(
            FresnelMenuItem(
                id = "submenu_technical",
                title = "Audio & Stream Details",
                secondaryText = listOfNotNull(
                    currentFormat?.codecs,
                    currentFormat?.bitrate?.let { "${it / 1000} kbps" },
                ).joinToString(" · ").ifBlank { null },
                iconRes = R.drawable.solar_sort,
                isDividerBefore = true,
                subItems = technicalSubItems,
            )
        )
        add(
            FresnelMenuItem(
                id = "details_done",
                title = stringResource(android.R.string.ok),
                iconRes = R.drawable.solar_check,
                isDividerBefore = true,
                onClick = { setVisibility(false) },
            )
        )
    }

    Dialog(
        onDismissRequest = { setVisibility(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        FresnelCascadingMenu(
            items = rootItems,
            title = "Song Details",
            onDismissRequest = { setVisibility(false) },
            dismissOnLeafClick = false,
            maxHeight = 560.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            headerContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.systemGray5)
                                .border(0.5.dp, colors.separator.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = mediaMetadata.thumbnailUrl,
                                contentDescription = mediaMetadata.title,
                                contentScale = ContentScale.Crop,
                                placeholder = painterResource(R.drawable.music_note_2_linear),
                                error = painterResource(R.drawable.music_note_2_linear),
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { copyValue("Title", mediaMetadata.title) },
                                ),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = mediaMetadata.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.content,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.separator.copy(alpha = 0.45f),
                    )
                }
            },
        )
    }
}

@Composable
fun InfoLabel(
    text: String
) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.padding(horizontal = 8.dp)
) {
    Icon(
        painter = painterResource(R.drawable.solar_info),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(4.dp)
    )
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}