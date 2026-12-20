package com.gumlaybeg.nimbletune.ui.menu

import android.app.SearchManager
import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.TextButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelAlertButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelAlertButtonRole
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelEditableText
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.gumlaybeg.nimbletune.lyrics.LyricsUtils
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.ui.component.DefaultDialog
import com.gumlaybeg.nimbletune.ui.component.GridMenu
import com.gumlaybeg.nimbletune.ui.component.GridMenuItem
import com.gumlaybeg.nimbletune.ui.component.ListDialog
import com.gumlaybeg.nimbletune.ui.component.TextFieldDialog
import com.gumlaybeg.nimbletune.ui.screens.LyricsTimingDialog
import com.gumlaybeg.nimbletune.viewmodels.LyricsMenuViewModel

@Composable
fun LyricsMenu(
    lyricsProvider: () -> LyricsEntity?,
    mediaMetadataProvider: () -> MediaMetadata,
    onDismiss: () -> Unit,
    viewModel: LyricsMenuViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current

    var showEditDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showTimingStudio by rememberSaveable {
        mutableStateOf(false)
    }

    if (showTimingStudio) {
        LyricsTimingDialog(
            mediaMetadata = mediaMetadataProvider(),
            initialLyrics = lyricsProvider()?.lyrics?.takeIf { it != LYRICS_NOT_FOUND }.orEmpty(),
            onDismiss = {
                showTimingStudio = false
                onDismiss()
            }
        )
    }

    if (showEditDialog) {
        TextFieldDialog(
            onDismiss = { showEditDialog = false },
            icon = { Icon(painter = painterResource(R.drawable.solar_edit), contentDescription = null) },
            title = { Text(text = mediaMetadataProvider().title) },
            initialTextFieldValue = TextFieldValue(
                lyricsProvider()?.lyrics?.takeIf { it != LYRICS_NOT_FOUND }.orEmpty()
            ),
            singleLine = false,
            onDone = {
                database.query {
                    upsert(
                        LyricsEntity(
                            id = mediaMetadataProvider().id,
                            lyrics = it
                        )
                    )
                }
                onDismiss()
            }
        )
    }

    var showSearchDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showSearchResultDialog by rememberSaveable {
        mutableStateOf(false)
    }

    val searchMediaMetadata = remember(showSearchDialog) {
        mediaMetadataProvider()
    }
    val (titleField, onTitleFieldChange) = rememberSaveable(showSearchDialog, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = mediaMetadataProvider().title
            )
        )
    }
    val (artistField, onArtistFieldChange) = rememberSaveable(showSearchDialog, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = mediaMetadataProvider().artists.joinToString { it.name }
            )
        )
    }

    if (showSearchDialog) {
        DefaultDialog(
            onDismiss = { showSearchDialog = false },
            icon = { Icon(painter = painterResource(R.drawable.magnifier_linear), contentDescription = null) },
            title = { Text(stringResource(R.string.search_lyrics)) },
            buttons = {
                FresnelAlertButton(
                    label = stringResource(android.R.string.cancel),
                    role = FresnelAlertButtonRole.Cancel,
                    onClick = { showSearchDialog = false }
                )

                FresnelAlertButton(
                    label = stringResource(R.string.search_online),
                    role = FresnelAlertButtonRole.Cancel,
                    onClick = {
                        showSearchDialog = false
                        onDismiss()
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_WEB_SEARCH).apply {
                                    putExtra(SearchManager.QUERY, "${artistField.text} ${titleField.text} lyrics")
                                }
                            )
                        } catch (_: Exception) {
                        }
                    }
                )

                FresnelAlertButton(
                    label = stringResource(android.R.string.ok),
                    onClick = {
                        viewModel.search(
                            searchMediaMetadata.id,
                            titleField.text,
                            artistField.text,
                            searchMediaMetadata.duration
                        )
                        showSearchResultDialog = true
                    }
                )
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = stringResource(R.string.song_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = FresnelTheme.colors.secondaryContent,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                FresnelEditableText(
                    value = titleField,
                    onValueChange = onTitleFieldChange,
                    placeholder = stringResource(R.string.song_title),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.song_artists),
                    style = MaterialTheme.typography.labelMedium,
                    color = FresnelTheme.colors.secondaryContent,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                FresnelEditableText(
                    value = artistField,
                    onValueChange = onArtistFieldChange,
                    placeholder = stringResource(R.string.song_artists),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showSearchResultDialog) {
        val results by viewModel.results.collectAsState()
        val isLoading by viewModel.isLoading.collectAsState()

        var expandedItemIndex by rememberSaveable {
            mutableIntStateOf(-1)
        }

        ListDialog(
            onDismiss = { showSearchResultDialog = false }
        ) {
            itemsIndexed(results) { index, result ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            viewModel.cancelSearch()
                            database.query {
                                upsert(
                                    LyricsEntity(
                                        id = searchMediaMetadata.id,
                                        lyrics = result.lyrics
                                    )
                                )
                            }
                        }
                        .padding(12.dp)
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = result.lyrics,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = if (index == expandedItemIndex) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.providerName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1
                            )
                            if (LyricsUtils.getSyncType(result.lyrics) != LyricsUtils.SyncType.NONE) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_refresh),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(18.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            expandedItemIndex = if (expandedItemIndex == index) -1 else index
                        }
                    ) {
                        Icon(
                            painter = painterResource(if (index == expandedItemIndex) R.drawable.solar_chevron_up else R.drawable.solar_chevron_down),
                            contentDescription = null
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (!isLoading && results.isEmpty()) {
                item {
                    Text(
                        text = context.getString(R.string.lyrics_not_found),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    var showDeleteLyric by remember {
        mutableStateOf(false)
    }

    if (showDeleteLyric) {
        DefaultDialog(
            onDismiss = { showDeleteLyric = false },
            content = {
                Text(
                    text = stringResource(R.string.delete_lyric_confirm, mediaMetadataProvider().title),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            },
            buttons = {
                TextButton(
                    onClick = {
                        showDeleteLyric = false
                    }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }

                TextButton(
                    onClick = {
                        showDeleteLyric = false
                        onDismiss()

                        lyricsProvider()?.let {
                            database.query {
                                delete(it)
                            }
                        }
                    }
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        )
    }

    GridMenu(
        contentPadding = PaddingValues(
            start = 8.dp,
            top = 8.dp,
            end = 8.dp,
            bottom = 16.dp
        )
    ) {
        GridMenuItem(
            icon = R.drawable.solar_edit,
            title = R.string.edit
        ) {
            showEditDialog = true
        }
        GridMenuItem(
            icon = R.drawable.solar_speed,
            title = R.string.lyrics_timing_menu
        ) {
            showTimingStudio = true
        }
        GridMenuItem(
            icon = R.drawable.solar_sync_alt,
            title = R.string.refetch
        ) {
            onDismiss()
            viewModel.refetchLyrics(mediaMetadataProvider(), lyricsProvider())
        }
        GridMenuItem(
            icon = R.drawable.magnifier_linear,
            title = R.string.search,
        ) {
            showSearchDialog = true
        }
        if (lyricsProvider() != null && lyricsProvider()?.lyrics != LYRICS_NOT_FOUND) {
            GridMenuItem(
                icon = R.drawable.solar_trash,
                title = R.string.delete,
            ) {
                showDeleteLyric = true
            }
        }
    }
}
