package com.gumlaybeg.nimbletune.ui.component

import android.content.Context
import android.os.PowerManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditOff
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.gumlaybeg.nimbletune.ui.component.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.Download.STATE_COMPLETED
import androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING
import androidx.media3.exoplayer.offline.Download.STATE_QUEUED
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.BuildConfig
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalDownloadUtil
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.GridThumbnailHeight
import com.gumlaybeg.nimbletune.constants.ListItemHeight
import com.gumlaybeg.nimbletune.constants.ListThumbnailSize
import com.gumlaybeg.nimbletune.constants.ThumbnailCornerRadius
import com.gumlaybeg.nimbletune.db.entities.Album
import com.gumlaybeg.nimbletune.db.entities.Artist
import com.gumlaybeg.nimbletune.db.entities.Playlist
import com.gumlaybeg.nimbletune.db.entities.PlaylistEntity
import com.gumlaybeg.nimbletune.db.entities.PlaylistSong
import com.gumlaybeg.nimbletune.db.entities.RecentActivityItem
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.models.DirectoryTree
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.MultiQueueObject
import com.gumlaybeg.nimbletune.ui.component.Icon.FolderCopy
import com.gumlaybeg.nimbletune.ui.menu.FolderMenu
import com.gumlaybeg.nimbletune.ui.menu.SongMenu
import com.gumlaybeg.nimbletune.ui.utils.getNSongsString
import com.gumlaybeg.nimbletune.ui.utils.imageCache
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.joinByBullet
import com.gumlaybeg.nimbletune.utils.makeTimeString
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import kotlinx.coroutines.CoroutineScope

const val ActiveBoxAlpha = 0.6f
private val ClassicGridCornerRadius = 10.dp

@Composable
private fun gridCornerRadius(): Dp =
    if (LocalClassicItemsDesign.current) ClassicGridCornerRadius else 12.dp

@Composable
private fun listThumbCornerRadius(): Dp =
    if (LocalClassicItemsDesign.current) ThumbnailCornerRadius else 7.dp

@Composable
private fun Modifier.bitChordThumbnailFrame(shape: Shape): Modifier =
    if (LocalClassicItemsDesign.current) {
        this
    } else {
        this
            .clip(shape)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f), shape)
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
    }

// Basic list item
@Composable
fun ListItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: (@Composable RowScope.() -> Unit)? = null,
    thumbnailContent: @Composable () -> Unit,
    trailingContent: @Composable RowScope.() -> Unit = {},
    isSelected: Boolean? = false,
    isActive: Boolean = false,
    isAvailable: Boolean = true,
    badges: (@Composable RowScope.() -> Unit)? = null,
    titleColor: Color = Color.Unspecified,
    activeContainerColor: Color = Color.Unspecified,
) {
    val classicDesign = LocalClassicItemsDesign.current
    val useGlass = LocalLiquidGlassEnabled.current
    val rowCorner = if (classicDesign) 10.dp else 12.dp
    val rowShape = RoundedCornerShape(rowCorner)
    val thumbShape = RoundedCornerShape(listThumbCornerRadius())
    val highlightedTint = when {
        activeContainerColor != Color.Unspecified -> activeContainerColor
        isSelected == true -> {
            if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
            else MaterialTheme.colorScheme.inversePrimary.copy(alpha = 0.36f)
        }
        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (useGlass) 0.72f else 1f)
    }

    val resolvedTitleColor = when {
        titleColor != Color.Unspecified -> titleColor
        else -> LocalContentColor.current.takeIf { it != Color.Unspecified } ?: MaterialTheme.colorScheme.onSurface
    }

    val containerModifier = when {
        (isActive || isSelected == true) && highlightedTint.alpha > 0f -> {
            if (useGlass && !classicDesign) {
                Modifier
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .interactiveGlassSurface(
                        shape = rowShape,
                        selected = true,
                        surfaceTint = highlightedTint,
                        fallbackColor = highlightedTint,
                    )
                    .padding(horizontal = 4.dp)
            } else {
                Modifier
                    .padding(horizontal = 8.dp)
                    .clip(rowShape)
                    .background(color = highlightedTint)
            }
        }
        else -> Modifier.padding(horizontal = if (classicDesign) 8.dp else 12.dp)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .pointerGlassLiftSquash(
                selected = isActive || isSelected == true,
                enabled = useGlass,
                liftScale = 1.024f,
                pressScale = 0.972f,
                squashStrength = 0.03f,
            )
            .then(modifier)
            .height(if (classicDesign) ListItemHeight else 60.dp)
            .then(containerModifier)
    ) {
        Box(
            modifier = Modifier.padding(if (classicDesign) 6.dp else 4.dp),
            contentAlignment = Alignment.Center
        ) {
            thumbnailContent()
            if (!isAvailable) {
                Box(
                    modifier = Modifier
                        .size(ListThumbnailSize)
                        .align(Alignment.Center)
                        .background(
                            Color.Black.copy(alpha = 0.25f),
                            thumbShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(ListThumbnailSize / 2)
                            .align(Alignment.Center)
                            .graphicsLayer { alpha = 1f }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = if (classicDesign) 6.dp else 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = if (classicDesign) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = resolvedTitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (badges != null) {
                            badges()
                        }
                    }

                    if (subtitle != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            subtitle()
                        }
                    }
                }

                trailingContent()
            }

            if (classicDesign && !isActive && isSelected != true) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
            }
        }
    }
}

// merge badges and subtitle text and pass to basic list item
@Composable
fun ListItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String?,
    badges: @Composable RowScope.() -> Unit = {},
    thumbnailContent: @Composable () -> Unit,
    trailingContent: @Composable RowScope.() -> Unit = {},
    isSelected: Boolean? = false,
    isActive: Boolean = false,
    isLocalSong: Boolean? = null,
    titleColor: Color = Color.Unspecified,
    subtitleColor: Color = Color.Unspecified,
    activeContainerColor: Color = Color.Unspecified,
) {
    val classicDesign = LocalClassicItemsDesign.current
    val resolvedSubtitleColor = when {
        subtitleColor != Color.Unspecified -> subtitleColor
        titleColor != Color.Unspecified -> titleColor.copy(alpha = 0.72f)
        LocalContentColor.current != Color.Unspecified &&
            LocalContentColor.current != MaterialTheme.colorScheme.onSurface -> LocalContentColor.current.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    ListItem(
        title = title,
        badges = badges,
        subtitle = {
            if (isLocalSong == true) {
                FolderCopy()
            }

            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    color = resolvedSubtitleColor,
                    style = if (classicDesign) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        thumbnailContent = thumbnailContent,
        trailingContent = trailingContent,
        modifier = modifier,
        isSelected = isSelected,
        isActive = isActive,
        titleColor = titleColor,
        activeContainerColor = activeContainerColor,
    )
}

@Composable
fun GridItem(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    subtitle: @Composable () -> Unit,
    badges: @Composable RowScope.() -> Unit = {},
    thumbnailContent: @Composable BoxWithConstraintsScope.() -> Unit,
    thumbnailRatio: Float = 1f,
    fillMaxWidth: Boolean = false,
) {
    val classicDesign = LocalClassicItemsDesign.current
    val useGlass = LocalLiquidGlassEnabled.current
    Column(
        modifier = Modifier
            .pointerGlassLiftSquash(
                enabled = useGlass,
                liftScale = 1.035f,
                pressScale = 0.945f,
                squashStrength = 0.045f,
            )
            .then(
                if (fillMaxWidth) {
                    modifier
                        .padding(horizontal = if (classicDesign) 6.dp else 7.dp, vertical = 8.dp)
                        .fillMaxWidth()
                } else {
                    modifier
                        .padding(horizontal = if (classicDesign) 6.dp else 7.dp, vertical = 8.dp)
                        .width(GridThumbnailHeight * thumbnailRatio)
                }
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                )
            )
    ) {
        BoxWithConstraints(
            modifier = (if (fillMaxWidth) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.height(GridThumbnailHeight)
            })
                .aspectRatio(thumbnailRatio)
        ) {
            thumbnailContent()
        }

        Spacer(modifier = Modifier.height(if (classicDesign) 6.dp else 10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                title()
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 2.dp)
            ) {
                badges()
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            subtitle()
        }
    }
}

@Composable
fun GridItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    badges: @Composable RowScope.() -> Unit = {},
    thumbnailContent: @Composable BoxWithConstraintsScope.() -> Unit,
    thumbnailRatio: Float = 1f,
    fillMaxWidth: Boolean = false,
) {
    val classicDesign = LocalClassicItemsDesign.current
    GridItem(
        modifier = modifier,
        title = {
            Text(
                text = title,
                style = if (classicDesign) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 1,
                maxLines = if (classicDesign) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        },
        subtitle = {
            Text(
                text = subtitle,
                style = if (classicDesign) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        badges = badges,
        thumbnailContent = thumbnailContent,
        thumbnailRatio = thumbnailRatio,
        fillMaxWidth = fillMaxWidth
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongListItem(
    song: Song,
    onPlay: () -> Unit,
    onSelectedChange: (Boolean) -> Unit,
    inSelectMode: Boolean?,
    isSelected: Boolean,
    navController: NavController,
    modifier: Modifier = Modifier,
    enableSwipeToQueue: Boolean = true,
    albumIndex: Int? = null,
    showLikedIcon: Boolean = true,
    showInLibraryIcon: Boolean = true,
    showDownloadIcon: Boolean = true,
    showLocalIcon: Boolean = true,
    playlistSong: PlaylistSong? = null,
    playlistBrowseId: String? = null,
    showDragHandle: Boolean = false,
    dragHandleModifier: Modifier? = null,
    disableShowMenu: Boolean = false,
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current

    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val isActive = song.id == mediaMetadata?.id
    val isPremiumTrack = song.id.startsWith("ytp_")

    val snackbarHostState = remember { SnackbarHostState() }

    val listItem: @Composable () -> Unit = {
        ListItem(
            title = song.song.title,
            subtitle = joinByBullet(
                (if (BuildConfig.DEBUG) song.song.id else "") + song.artists.joinToString { it.name },
                makeTimeString(song.song.duration * 1000L)
            ),
            badges = {
                if (isPremiumTrack) {
                    Icon.Premium()
                }
                if (showLikedIcon && song.song.liked) {
                    Icon.Favorite()
                }
                if (showInLibraryIcon && song.song.inLibrary != null) {
                    Icon.Library()
                }
                if (showDownloadIcon) {
                    val download by LocalDownloadUtil.current.getDownload(song.id)
                        .collectAsState(initial = null)
                    Icon.Download(download?.state)
                }
                if (showLocalIcon && song.song.isLocal) {
                    FolderCopy()
                }
            },
            thumbnailContent = {
                ItemThumbnail(
                    thumbnailUrl = if (song.song.isLocal) song.song.localPath else song.song.thumbnailUrl,
                    albumIndex = albumIndex,
                    isActive = isActive,
                    isPlaying = isPlaying,
                    shape = RoundedCornerShape(listThumbCornerRadius()),
                    modifier = Modifier.size(ListThumbnailSize)
                )
            },
            trailingContent = {
                if (isPremiumTrack) {
                    // Unplayable YouTube Music Premium exclusive track
                } else if (inSelectMode == true) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = onSelectedChange
                    )
                } else {
                    IconButton(
                        onClick = {
                            if (!disableShowMenu) {
                                menuState.show {
                                    SongMenu(
                                        originalSong = song,
                                        playlistSong = playlistSong,
                                        playlistBrowseId = playlistBrowseId,
                                        navController = navController,
                                        onDismiss = menuState::dismiss
                                    )
                                }
                            }

                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        }
                    ) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isPremiumTrack && showDragHandle && dragHandleModifier != null) {
                    IconButton(
                        onClick = { },
                        modifier = dragHandleModifier
                    ) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = null
                        )
                    }
                }
            },
            isSelected = inSelectMode == true && isSelected,
            isActive = isActive,
            modifier = modifier
                .alpha(if (isPremiumTrack) 0.42f else 1f)
                .combinedClickable(
                    enabled = !isPremiumTrack,
                    onClick = {
                        if (inSelectMode == true) {
                            onSelectedChange(!isSelected)
                        } else if (song.id == mediaMetadata?.id) {
                            playerConnection.player.togglePlayPause()
                        } else {
                            onPlay()
                        }
                    },
                    onLongClick = {
                        if (inSelectMode == null) {
                            menuState.show {
                                SongMenu(
                                    originalSong = song,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        } else if (!inSelectMode) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectedChange(true)
                        }
                    }
                )
        )
    }

    SwipeToQueueBox(
        item = song.toMediaItem(),
        content = { listItem() },
        snackbarHostState = snackbarHostState,
        enabled = enableSwipeToQueue && !isPremiumTrack
    )
}

@Composable
fun SongFolderItem(
    folderTitle: String,
    modifier: Modifier = Modifier,
) = ListItem(
    title = folderTitle,
    thumbnailContent = {
        Icon(
            Icons.Rounded.Folder,
            contentDescription = null,
            modifier = modifier.size(48.dp)
        )
    },
    modifier = modifier
)

@Composable
fun SongFolderItem(
    folderTitle: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
) = ListItem(
    title = folderTitle,
    subtitle = subtitle,
    thumbnailContent = {
        Icon(
            Icons.Rounded.Folder,
            contentDescription = null,
            modifier = modifier.size(48.dp)
        )
    },
    modifier = modifier
)

@Composable
fun SongFolderItem(
    folder: DirectoryTree,
    modifier: Modifier = Modifier,
    folderTitle: String? = null,
    menuState: MenuState,
    navController: NavController,
    subtitle: String,
) = ListItem(
    title = folderTitle ?: folder.currentDir,
    subtitle = subtitle,
    thumbnailContent = {
        Icon(
            Icons.Rounded.Folder,
            contentDescription = null,
            modifier = modifier.size(48.dp)
        )
    },
    trailingContent = {
        val haptic = LocalHapticFeedback.current
        IconButton(
            onClick = {
                menuState.show {
                    FolderMenu(
                        folder = folder,
                        navController = navController,
                        onDismiss = menuState::dismiss
                    )
                }
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
        ) {
            Icon(
                Icons.Rounded.MoreHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    },
    modifier = modifier
)

@Composable
fun SongGridItem(
    song: Song,
    modifier: Modifier = Modifier,
    showLikedIcon: Boolean = true,
    showInLibraryIcon: Boolean = false,
    showDownloadIcon: Boolean = true,
    badges: @Composable RowScope.() -> Unit = {
        if (showLikedIcon && song.song.liked) {
            Icon.Favorite()
        }
        if (showInLibraryIcon && song.song.inLibrary != null) {
            Icon.Library()
        }
        if (showDownloadIcon) {
            val download by LocalDownloadUtil.current.getDownload(song.id).collectAsState(initial = null)
            Icon.Download(download?.state)
        }
    },
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    fillMaxWidth: Boolean = false,
) = GridItem(
    title = song.song.title,
    subtitle = joinByBullet(
        song.artists.joinToString { it.name },
        makeTimeString(song.song.duration * 1000L)
    ),
    badges = badges,
    thumbnailContent = {
        val gridShape = RoundedCornerShape(gridCornerRadius())
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .bitChordThumbnailFrame(gridShape)
        ) {
            if (song.song.isLocal) {
                AsyncImageLocal(
                    image = { imageCache.getLocalThumbnail(song.song.localPath, true) },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(gridShape)
                )
            } else {
                AsyncImage(
                    model = song.song.thumbnailUrl?.resize(544, 544),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(gridShape)
                )
            }
            PlayingIndicatorBox(
                isActive = isActive,
                playWhenReady = isPlaying,
                color = Color.White,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = Color.Black.copy(alpha = ActiveBoxAlpha),
                        shape = gridShape
                    )
            )
        }
    },
    fillMaxWidth = fillMaxWidth,
    modifier = modifier
)

@Composable
fun ArtistListItem(
    artist: Artist,
    modifier: Modifier = Modifier,
    badges: @Composable RowScope.() -> Unit = {
        if (artist.artist.bookmarkedAt != null) {
            Icon.Favorite()
        }

        if (artist.artist.isLocalArtist) {
            Icon(
                Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }

        if (artist.downloadCount > 0) {
            Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }
    },
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = artist.artist.name,
    subtitle = getNSongsString(artist.songCount, artist.downloadCount),
    badges = badges,
    thumbnailContent = {
        AsyncImage(
            model = artist.artist.thumbnailUrl?.resize(256, 256),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(ListThumbnailSize)
                .bitChordThumbnailFrame(CircleShape)
                .clip(CircleShape)
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun ArtistGridItem(
    artist: Artist,
    modifier: Modifier = Modifier,
    badges: @Composable RowScope.() -> Unit = {
        if (artist.artist.bookmarkedAt != null) {
            Icon.Favorite()
        }

        if (artist.artist.isLocalArtist) {
            Icon(
                Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }

        if (artist.downloadCount > 0) {
            Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }
    },
    fillMaxWidth: Boolean = false,
) = GridItem(
    title = artist.artist.name,
    subtitle = getNSongsString(artist.songCount, artist.downloadCount),
    badges = badges,
    thumbnailContent = {
        AsyncImage(
            model = artist.artist.thumbnailUrl?.resize(544, 544),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .bitChordThumbnailFrame(CircleShape)
                .clip(CircleShape)
        )
    },
    fillMaxWidth = fillMaxWidth,
    modifier = modifier
)

@Composable
fun AlbumListItem(
    album: Album,
    modifier: Modifier = Modifier,
    showLikedIcon: Boolean = true,
    badges: @Composable RowScope.() -> Unit = {
        val database = LocalDatabase.current
        val downloadUtil = LocalDownloadUtil.current
        var songs by remember {
            mutableStateOf(emptyList<Song>())
        }

        LaunchedEffect(Unit) {
            database.albumSongs(album.id).collect {
                songs = it
            }
        }

        var downloadState by remember {
            mutableIntStateOf(Download.STATE_STOPPED)
        }

        LaunchedEffect(songs) {
            if (songs.isEmpty()) return@LaunchedEffect
            downloadUtil.downloads.collect { downloads ->
                downloadState = when {
                    songs.all { downloads[it.id]?.state == STATE_COMPLETED } -> STATE_COMPLETED
                    songs.all {
                        downloads[it.id]?.state in listOf(
                            STATE_QUEUED,
                            STATE_DOWNLOADING,
                            STATE_COMPLETED
                        )
                    } -> STATE_DOWNLOADING

                    else -> Download.STATE_STOPPED
                }
            }
        }

        if (showLikedIcon && album.album.bookmarkedAt != null) {
            Icon.Favorite()
        }

        Icon.Download(downloadState)
    },
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = album.album.title,
    subtitle = joinByBullet(
        album.artists.joinToString { it.name },
        album.takeIf { it.album.songCount != 0 }?.let { album ->
            getNSongsString(album.album.songCount, album.downloadCount)
        },
        album.album.year?.toString()
    ),
    badges = badges,
    thumbnailContent = {
        ItemThumbnail(
            thumbnailUrl = album.album.thumbnailUrl,
            isActive = isActive,
            isPlaying = isPlaying,
            shape = RoundedCornerShape(listThumbCornerRadius()),
            modifier = Modifier.size(ListThumbnailSize)
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun AlbumGridItem(
    album: Album,
    modifier: Modifier = Modifier,
    coroutineScope: CoroutineScope,
    badges: @Composable RowScope.() -> Unit = {
        val database = LocalDatabase.current
        val downloadUtil = LocalDownloadUtil.current
        var songs by remember {
            mutableStateOf(emptyList<Song>())
        }

        LaunchedEffect(Unit) {
            database.albumSongs(album.id).collect {
                songs = it
            }
        }

        var downloadState by remember {
            mutableIntStateOf(Download.STATE_STOPPED)
        }

        LaunchedEffect(songs) {
            if (songs.isEmpty()) return@LaunchedEffect
            downloadUtil.downloads.collect { downloads ->
                downloadState = when {
                    songs.all { downloads[it.id]?.state == STATE_COMPLETED } -> STATE_COMPLETED
                    songs.all {
                        downloads[it.id]?.state in listOf(
                            STATE_QUEUED,
                            STATE_DOWNLOADING,
                            STATE_COMPLETED
                        )
                    } -> STATE_DOWNLOADING

                    else -> Download.STATE_STOPPED
                }
            }
        }

        if (album.album.bookmarkedAt != null) {
            Icon.Favorite()
        }

        Icon.Download(downloadState)
    },
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    fillMaxWidth: Boolean = false,
) = GridItem(
    title = album.album.title,
    subtitle = album.artists.joinToString { it.name },
    badges = badges,
    thumbnailContent = {
        ItemThumbnail(
            thumbnailUrl = album.album.thumbnailUrl,
            isActive = isActive,
            isPlaying = isPlaying,
            shape = RoundedCornerShape(gridCornerRadius()),
        )
    },
    fillMaxWidth = fillMaxWidth,
    modifier = modifier
)

@Composable
fun AutoPlaylistListItem(
    playlist: PlaylistEntity,
    thumbnail: ImageVector,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = playlist.name,
    subtitle = stringResource(id = R.string.auto_playlist),
    thumbnailContent = {
        val thumbShape = RoundedCornerShape(listThumbCornerRadius())
        Box(
            modifier = Modifier
                .size(ListThumbnailSize)
                .bitChordThumbnailFrame(thumbShape)
                .background(
                    MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp),
                    shape = thumbShape
                )
        ) {
            Icon(
                imageVector = thumbnail,
                contentDescription = null,
                modifier = Modifier
                    .size(ListThumbnailSize / 2 + 4.dp)
                    .align(Alignment.Center)
            )
        }
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun AutoPlaylistGridItem(
    playlist: PlaylistEntity,
    thumbnail: ImageVector,
    modifier: Modifier = Modifier,
    fillMaxWidth: Boolean = false,
) = GridItem(
    title = playlist.name,
    subtitle = stringResource(id = R.string.auto_playlist),
    thumbnailContent = {
        val width = maxWidth
        val gridShape = RoundedCornerShape(gridCornerRadius())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .bitChordThumbnailFrame(gridShape)
                .background(
                    MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp),
                    shape = gridShape
                )
        ) {
            Icon(
                imageVector = thumbnail,
                contentDescription = null,
                tint = LocalContentColor.current.copy(alpha = 0.8f),
                modifier = Modifier
                    .size(width / 2 + 10.dp)
                    .align(Alignment.Center)
            )
        }
    },
    fillMaxWidth = fillMaxWidth,
    modifier = modifier
)

@Composable
fun PlaylistListItem(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = playlist.playlist.name,
    subtitle =
    if (playlist.songCount == 0 && playlist.playlist.remoteSongCount != null)
        getNSongsString(playlist.playlist.remoteSongCount)
    else
        getNSongsString(playlist.songCount, playlist.downloadCount),
    badges = {
        Icon(
            imageVector = if (playlist.playlist.isEditable) Icons.Rounded.Edit else Icons.Rounded.EditOff,
            contentDescription = null,
            modifier = Modifier
                .padding(start = 4.dp)
                .size(16.dp)
        )

        if (playlist.playlist.isLocal) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }

        if (playlist.downloadCount > 0) {
            Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }
    },
    thumbnailContent = {
        PlaylistThumbnail(
            thumbnails = playlist.thumbnails,
            size = ListThumbnailSize,
            placeHolder = {
                Icon(
                    painter = painterResource(R.drawable.queue_music),
                    contentDescription = null,
                    modifier = Modifier.size(ListThumbnailSize)
                )
            },
            shape = RoundedCornerShape(listThumbCornerRadius())
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun PlaylistGridItem(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    fillMaxWidth: Boolean = false,
) = GridItem(
    title = playlist.playlist.name,
    subtitle =
    if (playlist.songCount == 0 && playlist.playlist.remoteSongCount != null)
        getNSongsString(playlist.playlist.remoteSongCount)
    else
        getNSongsString(playlist.songCount, playlist.downloadCount),
    badges = {
        if (playlist.downloadCount > 0) {
            Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }
    },
    thumbnailContent = {
        val width = maxWidth
        PlaylistThumbnail(
            thumbnails = playlist.thumbnails,
            size = width,
            placeHolder = {
                Icon(
                    painter = painterResource(R.drawable.queue_music),
                    contentDescription = null,
                    tint = LocalContentColor.current.copy(alpha = 0.8f),
                    modifier = Modifier
                        .size(width / 2)
                        .align(Alignment.Center)
                )
            },
            shape = RoundedCornerShape(gridCornerRadius())
        )
    },
    fillMaxWidth = fillMaxWidth,
    modifier = modifier
)

@Composable
fun MediaMetadataListItem(
    mediaMetadata: MediaMetadata,
    modifier: Modifier,
    isActive: Boolean = false,
    isSelected: Boolean? = false,
    isPlaying: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
    titleColor: Color = Color.Unspecified,
    subtitleColor: Color = Color.Unspecified,
    activeContainerColor: Color = Color.Unspecified,
) = ListItem(
    title = mediaMetadata.title,
    subtitle = joinByBullet(
        mediaMetadata.artists.joinToString { it.name },
        makeTimeString(mediaMetadata.duration * 1000L)
    ),
    thumbnailContent = {
        ItemThumbnail(
            thumbnailUrl = mediaMetadata.thumbnailUrl,
            isActive = isActive,
            isPlaying = isPlaying,
            shape = RoundedCornerShape(listThumbCornerRadius()),
            modifier = Modifier.size(ListThumbnailSize)
        )
    },
    trailingContent = trailingContent,
    modifier = modifier,
    isSelected = isSelected,
    isActive = isActive,
    isLocalSong = mediaMetadata.isLocal,
    titleColor = titleColor,
    subtitleColor = subtitleColor,
    activeContainerColor = activeContainerColor,
)

@Composable
fun QueueListItem(
    queue: MultiQueueObject,
    modifier: Modifier = Modifier,
    number: Int? = null,
) = ListItem(
    title = (if (number != null) "$number. " else "") + (queue.title ?: "Queue"),
    subtitle = joinByBullet(
        pluralStringResource(
            R.plurals.n_song,
            queue.getCurrentQueueShuffled().size,
            queue.getCurrentQueueShuffled().size
        ),
        makeTimeString(queue.getDuration() * 1000L)
    ),
    thumbnailContent = {
        Icon(
            Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = null,
            modifier = Modifier.size(48.dp)
        )
    },
    modifier = modifier
)

@Composable
fun YouTubeListItem(
    item: YTItem,
    modifier: Modifier = Modifier,
    albumIndex: Int? = null,
    isSelected: Boolean = false,
    badges: @Composable RowScope.() -> Unit = {
        val database = LocalDatabase.current
        val song by database.song(item.id).collectAsState(initial = null)
        val album by database.album(item.id).collectAsState(initial = null)

        if (item.isPremiumLocked) {
            Icon.Premium()
        }
        if (item.explicit) {
            Icon.Explicit()
        }
        if (item is SongItem && song?.song?.liked == true ||
            item is AlbumItem && album?.album?.bookmarkedAt != null
        ) {
            Icon.Favorite()
        }
        if (item is SongItem && song?.song?.inLibrary != null) {
            Icon.Library()
        }
        if (item is SongItem) {
            val downloads by LocalDownloadUtil.current.downloads.collectAsState()
            Icon.Download(downloads[item.id]?.state)
        }
    },
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) {
    val isPremiumLocked = item.isPremiumLocked
    ListItem(
        title = item.title,
        subtitle = when (item) {
            is SongItem -> joinByBullet(
                item.artists.joinToString { it.name },
                makeTimeString(item.duration?.times(1000L))
            )

            is AlbumItem -> joinByBullet(
                item.artists?.joinToString { it.name },
                item.year?.toString()
            )

            is ArtistItem -> null
            is PlaylistItem -> joinByBullet(item.author?.name, item.songCountText)
        },
        badges = badges,
        thumbnailContent = {
            ItemThumbnail(
                thumbnailUrl = item.thumbnail,
                albumIndex = albumIndex,
                isActive = isActive,
                isPlaying = isPlaying,
                shape = if (item is ArtistItem) CircleShape else RoundedCornerShape(listThumbCornerRadius()),
                modifier = Modifier.size(ListThumbnailSize)
            )
        },
        trailingContent = {
            if (!isPremiumLocked) {
                trailingContent()
            }
        },
        modifier = modifier.alpha(if (isPremiumLocked) 0.42f else 1f),
        isSelected = isSelected,
        isActive = isActive,
    )
}

@Composable
fun YouTubeGridItem(
    item: YTItem,
    modifier: Modifier = Modifier,
    coroutineScope: CoroutineScope? = null,
    badges: @Composable RowScope.() -> Unit = {
        val database = LocalDatabase.current
        val song by database.song(item.id).collectAsState(initial = null)
        val album by database.album(item.id).collectAsState(initial = null)

        if (item.isPremiumLocked) {
            Icon.Premium()
        }
        if (item.explicit) {
            Icon.Explicit()
        }
        if (item is SongItem && song?.song?.liked == true ||
            item is AlbumItem && album?.album?.bookmarkedAt != null
        ) {
            Icon.Favorite()
        }
        if (item is SongItem && song?.song?.inLibrary != null) {
            Icon.Library()
        }
        if (item is SongItem) {
            val downloads by LocalDownloadUtil.current.downloads.collectAsState()
            Icon.Download(downloads[item.id]?.state)
        }
    },
    thumbnailRatio: Float = if (item is SongItem) 16f / 9 else 1f,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    fillMaxWidth: Boolean = false,
) {
    val classicDesign = LocalClassicItemsDesign.current
    GridItem(
        title = {
            Text(
                text = item.title,
                style = if (classicDesign) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 1,
                maxLines = if (classicDesign) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (item is ArtistItem) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        },
        subtitle = {
            val subtitle = when (item) {
                is SongItem -> joinByBullet(
                    item.artists.joinToString { it.name },
                    makeTimeString(item.duration?.times(1000L))
                )

                is AlbumItem -> joinByBullet(item.artists?.joinToString { it.name }, item.year?.toString())
                is ArtistItem -> null
                is PlaylistItem -> joinByBullet(item.author?.name, item.songCountText)
            }

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = if (classicDesign) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        badges = badges,
        thumbnailContent = {
            ItemThumbnail(
                thumbnailUrl = item.thumbnail,
                isActive = isActive,
                isPlaying = isPlaying,
                shape = if (item is ArtistItem) CircleShape else RoundedCornerShape(gridCornerRadius()),
            )
        },
        thumbnailRatio = thumbnailRatio,
        fillMaxWidth = fillMaxWidth,
        modifier = modifier.alpha(if (item.isPremiumLocked) 0.42f else 1f)
    )
}

@Composable
fun YouTubeCardItem(
    item: RecentActivityItem,
    modifier: Modifier = Modifier,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val classicDesign = LocalClassicItemsDesign.current
    val useGlass = LocalLiquidGlassEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(if (classicDesign) 6.dp else 12.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(60.dp)
            .width((screenWidthDp.dp - 12.dp) / 2)
            .padding(6.dp)
            .then(
                if (useGlass) {
                    Modifier.interactiveGlassSurface(
                        shape = cardShape,
                        interactionSource = interactionSource,
                        selected = isActive,
                        surfaceTint = if (isActive) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp).copy(alpha = 0.78f)
                        },
                        fallbackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp),
                        liftScale = 1.035f,
                        pressScale = 0.945f,
                        squashStrength = 0.045f,
                    )
                } else {
                    Modifier
                        .clip(cardShape)
                        .background(MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp))
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(ListThumbnailSize)
            ) {
                val thumbnailShape = RoundedCornerShape(ThumbnailCornerRadius)
                val thumbnailRatio = 1f

                AsyncImage(
                    model = item.thumbnail?.resize(256, 256),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(thumbnailRatio)
                        .clip(thumbnailShape)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedVisibility(
            visible = isActive,
            enter = fadeIn(tween(500)),
            exit = fadeOut(tween(500))
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(8.dp)
                    .background(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(ThumbnailCornerRadius)
                    )
                    .size(20.dp)
            ) {
                PlayingIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.height(18.dp),
                    barWidth = 3.dp,
                    isPlaying = isPlaying
                )
            }
        }
    }
}

@Composable
fun ItemThumbnail(
    thumbnailUrl: String?,
    isActive: Boolean,
    isPlaying: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    albumIndex: Int? = null,
) {
    val context = LocalContext.current

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        var isRectangularImage by remember { mutableStateOf(false) }

        if (albumIndex != null) {
            AnimatedVisibility(
                visible = !isActive,
                enter = fadeIn() + expandIn(expandFrom = Alignment.Center),
                exit = shrinkOut(shrinkTowards = Alignment.Center) + fadeOut()
            ) {
                Text(
                    text = albumIndex.toString(),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        } else if (thumbnailUrl?.startsWith("/storage") == true) {
            val image = imageCache.getLocalThumbnail(thumbnailUrl, true)
            if (image != null)
                isRectangularImage = image.width.toFloat() / image.height != 1f

            AsyncImageLocal(
                image = { image },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .bitChordThumbnailFrame(shape)
                    .clip(shape)
                    .aspectRatio(ratio = 1f)
            )
        } else {
            val targetPx = if (maxWidth >= 96.dp) 544 else 256
            AsyncImage(
                model = thumbnailUrl?.resize(targetPx, targetPx),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { success ->
                    val width = success.result.drawable.intrinsicWidth
                    val height = success.result.drawable.intrinsicHeight

                    isRectangularImage = width.toFloat() / height != 1f
                },
                modifier = Modifier
                    .fillMaxSize()
                    .bitChordThumbnailFrame(shape)
                    .clip(shape)
            )
        }

        if (isRectangularImage) {
            val radial = Brush.radialGradient(
                0.0f to Color.Black.copy(alpha = 0.5f),
                0.8f to Color.Black.copy(alpha = 0.05f),
                1.0f to Color.Transparent,
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((maxWidth / 3) + 6.dp)
                    .offset(x = -maxWidth / 25)
                    .background(brush = radial, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.OndemandVideo,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(3.dp)
                )
            }
        }

        PlayingIndicatorBox(
            isActive = isActive && !(context.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode,
            playWhenReady = isPlaying,
            color = if (albumIndex != null) MaterialTheme.colorScheme.onBackground else Color.White,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = if (albumIndex != null) Color.Transparent else Color.Black.copy(alpha = ActiveBoxAlpha),
                    shape = shape
                )
        )
    }
}

@Composable
fun PlaylistThumbnail(
    thumbnails: List<String>,
    size: Dp,
    placeHolder: @Composable () -> Unit,
    shape: Shape,
) {
    val targetPx = if (size >= 96.dp) 544 else 256
    when (thumbnails.size) {
        0 -> placeHolder()

        1 -> AsyncImage(
            model = thumbnails[0].resize(targetPx, targetPx),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .bitChordThumbnailFrame(shape)
                .clip(shape)
        )

        else -> Box(
            modifier = Modifier
                .size(size)
                .bitChordThumbnailFrame(shape)
                .clip(shape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            ) {
                listOf(
                    Alignment.TopStart,
                    Alignment.TopEnd,
                    Alignment.BottomStart,
                    Alignment.BottomEnd
                ).fastForEachIndexed { index, alignment ->
                    if (thumbnails.getOrNull(index)?.startsWith("/storage") == true) {
                        AsyncImageLocal(
                            image = { imageCache.getLocalThumbnail(thumbnails[index], true) },
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(alignment)
                                .size(size / 2)
                        )
                    } else {
                        AsyncImage(
                            model = thumbnails.getOrNull(index)?.resize(256, 256),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(alignment)
                                .size(size / 2)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BoxScope.AlbumPlayButton(
    visible: Boolean,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(8.dp)
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val useGlass = LocalLiquidGlassEnabled.current
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .then(
                    if (useGlass) {
                        Modifier.interactiveGlassSurface(
                            shape = CircleShape,
                            interactionSource = interactionSource,
                            surfaceTint = Color.Black.copy(alpha = 0.56f),
                            fallbackColor = Color.Black.copy(alpha = ActiveBoxAlpha),
                            liftScale = 1.08f,
                            pressScale = 0.88f,
                            squashStrength = 0.07f,
                        )
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = ActiveBoxAlpha))
                    }
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick,
                )
        ) {
            Icon(
                painter = painterResource(R.drawable.play),
                contentDescription = null,
                tint = Color.White
            )
        }
    }
}

private object Icon {
    @Composable
    fun Favorite() {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .padding(start = 4.dp)
                .size(16.dp)
        )
    }

    @Composable
    fun FolderCopy() {
        Icon(
            imageVector = Icons.Rounded.FolderCopy,
            contentDescription = null,
            modifier = Modifier
                .padding(end = 4.dp)
                .size(14.dp)
        )
    }

    @Composable
    fun Library() {
        Icon(
            imageVector = Icons.Rounded.LibraryAddCheck,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = 4.dp)
                .size(16.dp)
        )
    }

    @Composable
    fun Download(state: Int?) {
        when (state) {
            STATE_COMPLETED -> Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )

            STATE_QUEUED, STATE_DOWNLOADING -> CircularProgressIndicator(
                strokeWidth = 2.dp,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(14.dp)
            )

            else -> {}
        }
    }

    @Composable
    fun Explicit() {
        Icon(
            imageVector = Icons.Rounded.Explicit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier
                .padding(start = 4.dp)
                .size(16.dp)
        )
    }

    @Composable
    fun Premium() {
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .padding(end = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.premium_only),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}