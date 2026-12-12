package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.GridThumbnailHeight
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.NavigationTitle
import com.gumlaybeg.nimbletune.ui.component.YouTubeGridItem
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.viewmodels.AccountViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun AccountScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val coroutineScope = rememberCoroutineScope()

    val playlists by viewModel.playlists.collectAsState()
    val albums by viewModel.albums.collectAsState()
    val artists by viewModel.artists.collectAsState()

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val screenBackdrop = rememberLayerBackdrop()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = awareInsets.calculateTopPadding() + 8.dp,
                bottom = awareInsets.calculateBottomPadding() + 24.dp,
            ),
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop)
        ) {
            if (playlists == null) {
                item(
                    key = "loading",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    val loadingShape = RoundedCornerShape(32.dp)
                    Surface(
                        shape = loadingShape,
                        color = glassContainerColor(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .interactiveGlassSurface(shape = loadingShape)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp, horizontal = 24.dp)
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
                            Text(
                                text = stringResource(R.string.please_wait),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!playlists.isNullOrEmpty()) {
                item(
                    key = "playlists_title",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    NavigationTitle(title = stringResource(R.string.playlists))
                }
            }

            items(
                items = playlists.orEmpty(),
                key = { "playlist_${it.id}" }
            ) { item ->
                val cardShape = RoundedCornerShape(22.dp)
                Surface(
                    shape = cardShape,
                    color = glassContainerColor(),
                    modifier = Modifier
                        .pointerGlassLiftSquash(enabled = !item.isPremiumLocked)
                        .interactiveGlassSurface(shape = cardShape)
                        .animateItem()
                ) {
                    YouTubeGridItem(
                        item = item,
                        fillMaxWidth = true,
                        modifier = Modifier
                            .combinedClickable(
                                enabled = !item.isPremiumLocked,
                                onClick = {
                                    navController.navigate("online_playlist/${item.id}")
                                },
                                onLongClick = {
                                    menuState.show {
                                        YouTubePlaylistMenu(
                                            playlist = item,
                                            coroutineScope = coroutineScope,
                                            onDismiss = menuState::dismiss
                                        )
                                    }
                                }
                            )
                    )
                }
            }

            if (!albums.isNullOrEmpty()) {
                item(
                    key = "albums_title",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    NavigationTitle(title = stringResource(R.string.albums))
                }
            }

            items(
                items = albums.orEmpty(),
                key = { "album_${it.id}" }
            ) { item ->
                val cardShape = RoundedCornerShape(22.dp)
                Surface(
                    shape = cardShape,
                    color = glassContainerColor(),
                    modifier = Modifier
                        .pointerGlassLiftSquash(enabled = !item.isPremiumLocked)
                        .interactiveGlassSurface(shape = cardShape)
                        .animateItem()
                ) {
                    YouTubeGridItem(
                        item = item,
                        fillMaxWidth = true,
                        modifier = Modifier
                            .combinedClickable(
                                enabled = !item.isPremiumLocked,
                                onClick = {
                                    navController.navigate("album/${item.id}")
                                },
                                onLongClick = {
                                    menuState.show {
                                        YouTubeAlbumMenu(
                                            albumItem = item,
                                            navController = navController,
                                            onDismiss = menuState::dismiss
                                        )
                                    }
                                }
                            )
                    )
                }
            }

            if (!artists.isNullOrEmpty()) {
                item(
                    key = "artists_title",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    NavigationTitle(title = stringResource(R.string.artists))
                }
            }

            items(
                items = artists.orEmpty(),
                key = { "artist_${it.id}" }
            ) { item ->
                val cardShape = RoundedCornerShape(22.dp)
                Surface(
                    shape = cardShape,
                    color = glassContainerColor(),
                    modifier = Modifier
                        .pointerGlassLiftSquash(enabled = !item.isPremiumLocked)
                        .interactiveGlassSurface(shape = cardShape)
                        .animateItem()
                ) {
                    YouTubeGridItem(
                        item = item,
                        fillMaxWidth = true,
                        modifier = Modifier
                            .combinedClickable(
                                enabled = !item.isPremiumLocked,
                                onClick = {
                                    navController.navigate("artist/${item.id}")
                                },
                                onLongClick = {
                                    menuState.show {
                                        YouTubeArtistMenu(
                                            artist = item,
                                            onDismiss = menuState::dismiss
                                        )
                                    }
                                }
                            )
                    )
                }
            }
        }

        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.account),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain,
                    modifier = Modifier.testTag("account_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            },
            colors = glassTopAppBarColors(
                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                scrolledFallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            ),
            scrollBehavior = scrollBehavior,
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
        )
    }
}
