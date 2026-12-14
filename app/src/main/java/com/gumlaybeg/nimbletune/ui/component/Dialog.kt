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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioEditableText
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTextSelectionHost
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.ui.glasmio.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioAlertDialog
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButtonSize
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioIconButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioModalBottomSheet
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioSlider
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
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
    GlasmioAlertDialog(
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
    GlasmioModalBottomSheet(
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
            GlasmioButton(
                onClick = onDismiss,
                size = GlasmioButtonSize.Medium,
            ) {
                Text(text = stringResource(android.R.string.cancel))
            }

            GlasmioButton(
                enabled = isInputValid(textFieldValue.text),
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Medium,
                onClick = {
                    onDismiss()
                    onDone(textFieldValue.text)
                }
            ) {
                Text(text = stringResource(android.R.string.ok))
            }
        }
    ) {
        GlasmioTextSelectionHost(
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f, fill = false)
        ) {
            GlasmioEditableText(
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
        }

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
    content: @Composable ColumnScope.() -> Unit = {}
) {
    GlasmioAlertDialog(
        onDismissRequest = onDismiss,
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
                GlasmioButton(onClick = onReset, size = GlasmioButtonSize.Medium) {
                    Text(stringResource(R.string.reset))
                }
            }
            if (onCancel != null) {
                GlasmioButton(onClick = onCancel, size = GlasmioButtonSize.Medium) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
            GlasmioButton(
                onClick = onConfirm,
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Medium,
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
    val colors = GlasmioTheme.colors
    GlasmioAlertDialog(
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
                GlasmioButton(onClick = onReset, size = GlasmioButtonSize.Medium) {
                    Text(stringResource(R.string.reset))
                }
            }
            if (onCancel != null) {
                GlasmioButton(onClick = onCancel, size = GlasmioButtonSize.Medium) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
            GlasmioButton(
                onClick = { onConfirm(tempValue.intValue) },
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Medium,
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
                    GlasmioIconButton(
                        onClick = {
                            if (tempValue.intValue > lowerBound) {
                                tempValue.intValue -= 1
                            }
                        },
                        enabled = tempValue.intValue > lowerBound,
                        size = 36.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    GlasmioIconButton(
                        onClick = {
                            if (tempValue.intValue < upperBound) {
                                tempValue.intValue += 1
                            }
                        },
                        enabled = tempValue.intValue < upperBound,
                        size = 36.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            GlasmioSlider(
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
    val colors = GlasmioTheme.colors

    GlasmioAlertDialog(
        onDismissRequest = { setVisibility(false) },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        },
        buttons = {
            GlasmioButton(
                onClick = { setVisibility(false) },
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Medium,
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .sizeIn(minWidth = 260.dp, maxWidth = 520.dp, maxHeight = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            val details = mutableListOf<Pair<String, String?>>(
                stringResource(R.string.song_title) to mediaMetadata.title,
                stringResource(R.string.song_artists) to mediaMetadata.artists.joinToString { it.name },
                stringResource(R.string.media_id) to mediaMetadata.id,
                stringResource(R.string.play_count) to currentPlayCount.toString()
            )

            if (!mediaMetadata.isLocal) {
                details.add("Itag" to currentFormat?.itag?.toString())
            } else {
                details.add(stringResource(R.string.sort_by_date_released) to mediaMetadata.getDateString())
                details.add(stringResource(R.string.sort_by_date_modified) to mediaMetadata.getDateModifiedString())
            }

            details.addAll(
                listOf<Pair<String, String?>>(
                    stringResource(R.string.mime_type) to currentFormat?.mimeType,
                    stringResource(R.string.codecs) to currentFormat?.codecs,
                    stringResource(R.string.bitrate) to currentFormat?.bitrate?.let { "${it / 1000} Kbps" },
                    stringResource(R.string.sample_rate) to currentFormat?.sampleRate?.let { "$it Hz" },
                )
            )

            if (!mediaMetadata.isLocal) {
                details.add(stringResource(R.string.loudness) to currentFormat?.loudnessDb?.let { "$it dB" })
            }

            details.addAll(
                listOf<Pair<String, String?>>(
                    stringResource(R.string.volume) to "${(volume * 100).toInt()}%",
                    stringResource(R.string.file_size) to currentFormat?.contentLength?.let {
                        if (mediaMetadata.isLocal && mediaMetadata.localPath != null && File(mediaMetadata.localPath).exists()) {
                            Formatter.formatShortFileSize(context, File(mediaMetadata.localPath).length())
                        } else {
                            Formatter.formatShortFileSize(context, it)
                        }
                    }
                )
            )

            if (mediaMetadata.isLocal) {
                details.add("Path" to mediaMetadata.localPath)
            }

            details.forEach { (label, text) ->
                val displayText = text ?: stringResource(R.string.unknown)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryContent,
                )
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.content,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            val clipData = ClipData.newPlainText(label, AnnotatedString(displayText))
                            clipboardManager.nativeClipboard.setPrimaryClip(clipData)
                            Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                        }
                    )
                )
                Spacer(Modifier.height(10.dp))
            }
        }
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
        Icons.Outlined.Info,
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