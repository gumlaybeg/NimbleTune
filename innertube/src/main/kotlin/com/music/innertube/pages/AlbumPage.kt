/**
 * NimbleTune (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.innertube.pages

import com.music.innertube.models.Album
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.MusicResponsiveHeaderRenderer
import com.music.innertube.models.MusicResponsiveListItemRenderer
import com.music.innertube.models.SongItem
import com.music.innertube.models.getItems
import com.music.innertube.models.oddElements
import com.music.innertube.models.response.BrowseResponse
import com.music.innertube.models.splitBySeparator
import com.music.innertube.utils.parseTime

data class AlbumPage(
    val album: AlbumItem,
    val songs: List<SongItem>,
    val otherVersions: List<AlbumItem>,
    val releasesForYou: List<AlbumItem> = emptyList(),
    val description: String? = null,
    val descriptionRuns: List<com.music.innertube.models.Run>? = null,
) {
    companion object {
        fun getPlaylistId(response: BrowseResponse): String? {
            var playlistId = response.microformat?.microformatDataRenderer?.urlCanonical?.substringAfterLast('=')
            if (playlistId == null)
            {
                playlistId = response.header?.musicDetailHeaderRenderer?.menu?.menuRenderer?.topLevelButtons?.firstOrNull()
                    ?.buttonRenderer?.navigationEndpoint?.watchPlaylistEndpoint?.playlistId
            }
            return playlistId
        }

        fun getTitle(response: BrowseResponse): String? {
            val title = getHeader(response)?.title ?: response.header?.musicDetailHeaderRenderer?.title
            return title?.runs?.firstOrNull()?.text
        }

        fun getYear(response: BrowseResponse): Int? {
            val title = getHeader(response)?.subtitle ?: response.header?.musicDetailHeaderRenderer?.subtitle
            return title?.runs?.lastOrNull()?.text?.toIntOrNull()
        }

        fun getThumbnail(response: BrowseResponse): String? {
            val headerThumbnail = getHeader(response)?.thumbnail
            return headerThumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: headerThumbnail?.croppedSquareThumbnailRenderer?.getThumbnailUrl()
                ?: headerThumbnail?.musicAnimatedThumbnailRenderer?.backupRenderer?.getThumbnailUrl()
                ?: response.background?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: response.header?.musicDetailHeaderRenderer?.thumbnail?.croppedSquareThumbnailRenderer?.getThumbnailUrl()
        }

        fun getArtists(response: BrowseResponse): List<Artist> {
            val artists = getHeader(response)?.straplineTextOne?.runs?.oddElements()?.map {
                Artist(
                    name = it.text,
                    id = it.navigationEndpoint?.browseEndpoint?.browseId
                )
            } ?: response.header?.musicDetailHeaderRenderer?.subtitle?.runs?.splitBySeparator()?.getOrNull(1)?.oddElements()?.map {
                Artist(
                    name = it.text,
                    id = it.navigationEndpoint?.browseEndpoint?.browseId
                )
            } ?: emptyList()

            return artists
        }

        private fun getHeader(response: BrowseResponse): MusicResponsiveHeaderRenderer? {
            val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs
            val section =
                tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
            val header = section?.musicResponsiveHeaderRenderer
            return header
        }

        fun getSongs(response: BrowseResponse, album: AlbumItem): List<SongItem> {
            val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs
            val tabSectionContents = tabs.orEmpty().flatMap {
                it?.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty()
            }
            val secondaryContents = response.contents?.twoColumnBrowseResultsRenderer
                ?.secondaryContents?.sectionListRenderer?.contents.orEmpty()

            val primaryItems = tabSectionContents.flatMap { content ->
                content.musicShelfRenderer?.contents?.getItems()
                    ?: content.musicPlaylistShelfRenderer?.contents?.getItems()
                    ?: content.itemSectionRenderer?.contents?.mapNotNull { it.musicResponsiveListItemRenderer }
                    ?: emptyList()
            }
            val secondaryItems = secondaryContents.flatMap { content ->
                content.musicShelfRenderer?.contents?.getItems()
                    ?: content.musicPlaylistShelfRenderer?.contents?.getItems()
                    ?: content.itemSectionRenderer?.contents?.mapNotNull { it.musicResponsiveListItemRenderer }
                    ?: emptyList()
            }

            val items = (primaryItems + secondaryItems)
            if (items.isEmpty()) return emptyList()

            return items.mapNotNull { getSong(it, album) }
        }

        fun getSong(renderer: MusicResponsiveListItemRenderer, album: AlbumItem? = null): SongItem? {
            // Extract library tokens using the new method that properly handles multiple toggle items
            val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)

            val title = PageHelper.extractRuns(renderer.flexColumns, "MUSIC_VIDEO")
                .joinToString("") { it.text }
                .takeIf { it.isNotBlank() }
                ?: renderer.flexColumns.firstOrNull()?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                    ?.joinToString("") { it.text }
                    ?.takeIf { it.isNotBlank() }
                ?: return null

            val artists = PageHelper.extractRuns(renderer.flexColumns, "MUSIC_PAGE_TYPE_ARTIST").map {
                Artist(
                    name = it.text,
                    id = it.navigationEndpoint?.browseEndpoint?.browseId
                )
            }.ifEmpty {
                // Fallback to album artists if no artists found in song data
                album?.artists ?: emptyList()
            }
            val isHardUnplayable = renderer.musicItemRendererDisplayPolicy?.contains("GREY_OUT", ignoreCase = true) == true ||
                renderer.musicItemRendererDisplayPolicy?.contains("UNPLAYABLE", ignoreCase = true) == true
            val songId = if (isHardUnplayable) {
                MusicResponsiveListItemRenderer.generateSyntheticId(title, artists.firstOrNull()?.name.orEmpty())
            } else {
                renderer.resolvedOrSyntheticId(title, artists.firstOrNull()?.name.orEmpty())
            }

            return SongItem(
                id = songId,
                title = title,
                artists = artists,
                album = album?.let {
                    Album(it.title, it.browseId)
                } ?: renderer.flexColumns.getOrNull(2)?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()?.let {
                    it.navigationEndpoint?.browseEndpoint?.browseId?.let { id ->
                        Album(
                            name = it.text,
                            id = id
                        )
                    }
                },
                duration = renderer.fixedColumns?.firstOrNull()
                    ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()
                    ?.text?.parseTime(),
                musicVideoType = renderer.musicVideoType,
                thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: album?.thumbnail.orEmpty(),
                explicit = renderer.badges?.find {
                    it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                } != null,
                endpoint = renderer.overlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint
                    ?: renderer.navigationEndpoint?.watchEndpoint,
                libraryAddToken = libraryTokens.addToken,
                libraryRemoveToken = libraryTokens.removeToken,
                isPremiumOnly = renderer.isPremiumOnly,
            )
        }
    }
}
