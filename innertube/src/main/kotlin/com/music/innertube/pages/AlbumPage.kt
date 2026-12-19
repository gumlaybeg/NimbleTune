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
    val type: String? = null,
) {
    companion object {
        fun getPlaylistId(response: BrowseResponse): String? {
            val canonicalUrl = response.microformat?.microformatDataRenderer?.urlCanonical
            var playlistId = if (canonicalUrl != null && "list=" in canonicalUrl) {
                canonicalUrl.substringAfter("list=").substringBefore('&')
            } else null

            if (playlistId == null) {
                playlistId = response.header?.musicDetailHeaderRenderer?.menu?.menuRenderer?.topLevelButtons?.firstOrNull()
                    ?.buttonRenderer?.navigationEndpoint?.watchPlaylistEndpoint?.playlistId
            }
            if (playlistId == null) {
                val header = getHeader(response)
                playlistId = header?.buttons?.firstNotNullOfOrNull { button ->
                    button.musicPlayButtonRenderer?.playNavigationEndpoint?.watchPlaylistEndpoint?.playlistId
                        ?: button.menuRenderer?.items?.firstNotNullOfOrNull { item ->
                            item.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint?.playlistId
                        }
                }
            }
            return playlistId?.takeIf { it.isNotBlank() }
        }

        fun getTitle(response: BrowseResponse): String? {
            val header = getHeader(response)
            return header?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicDetailHeaderRenderer?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicImmersiveHeaderRenderer?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicVisualHeaderRenderer?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicHeaderRenderer?.title?.runs?.firstOrNull()?.text
        }

        fun getYear(response: BrowseResponse): Int? {
            val header = getHeader(response)
            return header?.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull()
                ?: header?.secondSubtitle?.runs?.lastOrNull()?.text?.toIntOrNull()
                ?: response.header?.musicDetailHeaderRenderer?.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull()
                ?: response.header?.musicHeaderRenderer?.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull()
        }

        fun getType(response: BrowseResponse): String? {
            val header = getHeader(response)
            val candidateRuns = listOfNotNull(
                header?.subtitle?.runs,
                response.header?.musicDetailHeaderRenderer?.subtitle?.runs,
                response.header?.musicHeaderRenderer?.subtitle?.runs,
            )
            for (runs in candidateRuns) {
                for (run in runs) {
                    val text = run.text.trim()
                    if (text.equals("Single", ignoreCase = true)) return "Single"
                    if (text.equals("EP", ignoreCase = true)) return "EP"
                    if (text.equals("Album", ignoreCase = true)) return "Album"
                    if (text.equals("Compilation", ignoreCase = true)) return "Compilation"
                    if (text.equals("Soundtrack", ignoreCase = true)) return "Soundtrack"
                }
            }
            return header?.subtitle?.runs?.firstOrNull()?.text?.trim()
                ?.takeIf { it.isNotBlank() && it.toIntOrNull() == null && it != "•" && it != "·" }
        }

        fun getThumbnail(response: BrowseResponse): String? {
            val headerThumbnail = getHeader(response)?.thumbnail
            return headerThumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: headerThumbnail?.croppedSquareThumbnailRenderer?.getThumbnailUrl()
                ?: headerThumbnail?.musicAnimatedThumbnailRenderer?.backupRenderer?.getThumbnailUrl()
                ?: response.background?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: response.header?.musicDetailHeaderRenderer?.thumbnail?.croppedSquareThumbnailRenderer?.getThumbnailUrl()
                ?: response.header?.musicDetailHeaderRenderer?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: response.header?.musicVisualHeaderRenderer?.foregroundThumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: response.header?.musicImmersiveHeaderRenderer?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                ?: response.header?.musicHeaderRenderer?.thumbnail?.thumbnails?.lastOrNull()?.url
        }

        fun getArtists(response: BrowseResponse): List<Artist> {
            val header = getHeader(response)
            return header?.straplineTextOne?.runs?.oddElements()?.map {
                Artist(
                    name = it.text,
                    id = it.navigationEndpoint?.browseEndpoint?.browseId
                )
            } ?: header?.subtitle?.runs?.splitBySeparator()?.firstOrNull()?.oddElements()?.map {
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
        }

        private fun getHeader(response: BrowseResponse): MusicResponsiveHeaderRenderer? {
            val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs
            val section =
                tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
            return section?.musicResponsiveHeaderRenderer
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.mapNotNull { it.musicResponsiveHeaderRenderer }?.firstOrNull()
                ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.mapNotNull { it.musicResponsiveHeaderRenderer }?.firstOrNull()
                ?: response.header?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer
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

            val items = primaryItems + secondaryItems
            if (items.isEmpty()) return emptyList()

            return items.mapIndexedNotNull { index, item ->
                getSong(item, album, index)
            }
        }

        fun getSong(
            renderer: MusicResponsiveListItemRenderer,
            album: AlbumItem? = null,
            trackIndex: Int? = null,
        ): SongItem? {
            // Extract library tokens using the new method that properly handles multiple toggle items
            val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)

            // Read the full first flex column first so unlinked version suffixes like "(Original Version)" are preserved.
            val title = renderer.flexColumns.firstOrNull()?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                ?.joinToString("") { it.text }
                ?.takeIf { it.isNotBlank() }
                ?: PageHelper.extractRuns(renderer.flexColumns, "MUSIC_VIDEO")
                    .joinToString("") { it.text }
                    .takeIf { it.isNotBlank() }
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

            val duration = renderer.fixedColumns?.firstOrNull()
                ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()
                ?.text?.parseTime()

            val variantHint = buildString {
                if (!album?.browseId.isNullOrBlank()) append(album?.browseId).append(':')
                if (duration != null) append(duration).append(':')
                if (trackIndex != null) append(trackIndex)
            }

            val isHardUnplayable = renderer.musicItemRendererDisplayPolicy?.contains("GREY_OUT", ignoreCase = true) == true ||
                renderer.musicItemRendererDisplayPolicy?.contains("UNPLAYABLE", ignoreCase = true) == true
            val rawVideoId = renderer.videoId
            val songId = when {
                isHardUnplayable -> MusicResponsiveListItemRenderer.generateSyntheticId(
                    title,
                    artists.firstOrNull()?.name.orEmpty(),
                    variantHint = rawVideoId ?: variantHint,
                )
                else -> renderer.resolvedOrSyntheticId(
                    title,
                    artists.firstOrNull()?.name.orEmpty(),
                    variantHint = variantHint,
                )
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
                duration = duration,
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
