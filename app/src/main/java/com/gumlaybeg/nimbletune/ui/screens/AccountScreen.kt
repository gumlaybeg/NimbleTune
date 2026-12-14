package com.gumlaybeg.nimbletune.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.GridThumbnailHeight
import com.gumlaybeg.nimbletune.ui.component.LocalMenuState
import com.gumlaybeg.nimbletune.ui.component.NavigationTitle
import com.gumlaybeg.nimbletune.ui.component.YouTubeGridItem
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTopBar
import com.gumlaybeg.nimbletune.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.nimbletune.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.viewmodels.AccountViewModel

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun AccountScreen(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val coroutineScope = rememberCoroutineScope()

    val playlists by viewModel.playlists.collectAsState()
    val albums by viewModel.albums.collectAsState()
    val artists by viewModel.artists.collectAsState()

    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val colors = GlasmioTheme.colors
    val cardBorder = BorderStroke(
        width = 0.5.dp,
        color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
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
            modifier = Modifier.fillMaxSize()
        ) {
            if (playlists == null) {
                item(
                    key = "loading",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.elevatedBackground,
                        border = cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp, horizontal = 24.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = colors.accent,
                            )
                            Text(
                                text = stringResource(R.string.please_wait),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.secondaryContent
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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.elevatedBackground,
                    border = cardBorder,
                    modifier = Modifier.animateItem()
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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.elevatedBackground,
                    border = cardBorder,
                    modifier = Modifier.animateItem()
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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.elevatedBackground,
                    border = cardBorder,
                    modifier = Modifier.animateItem()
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

        GlasmioTopBar(
            onBack = navController::navigateUp,
            onBackLongClick = navController::backToMain,
            backButtonModifier = Modifier.testTag("account_back"),
            title = stringResource(R.string.account),
            titleAlpha = 1f,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}
