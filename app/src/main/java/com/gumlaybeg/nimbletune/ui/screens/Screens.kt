package com.gumlaybeg.nimbletune.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.gumlaybeg.nimbletune.R

@Immutable
sealed class Screens(
    @StringRes val titleId: Int,
    val route: String,
    @DrawableRes val iconLinearRes: Int,
    @DrawableRes val iconSelectedRes: Int,
) {
    data object Home : Screens(R.string.home, "home", R.drawable.home_2_linear, R.drawable.home_2_bold_duotone)
    data object Songs : Screens(R.string.songs, "songs", R.drawable.music_note_2_linear, R.drawable.music_note_2_bold_duotone)
    data object Folders : Screens(R.string.folders, "folders", R.drawable.folder_linear, R.drawable.folder_bold_duotone)
    data object Artists : Screens(R.string.artists, "artists", R.drawable.user_rounded_linear, R.drawable.user_rounded_bold_duotone)
    data object Albums : Screens(R.string.albums, "albums", R.drawable.vinyl_record_linear, R.drawable.vinyl_record_bold_duotone)
    data object Playlists : Screens(R.string.playlists, "playlists", R.drawable.playlist_2_linear, R.drawable.playlist_2_bold_duotone)
    data object Library : Screens(R.string.library, "library", R.drawable.music_library_2_linear, R.drawable.music_library_2_bold_duotone)

    companion object {
        val MainScreens = listOf(Home, Songs, Folders, Artists, Albums, Playlists)
        val MainScreensNew = listOf(Home, Library)

        fun getScreens(screens: String): List<Screens> {
            val result = ArrayList<Screens>()

            screens.toCharArray().forEach {
                result.add(
                when (it) {
                    'H' -> Home
                    'S' -> Songs
                    'F' -> Folders
                    'A' -> Artists
                    'B' -> Albums
                    'L' -> Playlists
                    else -> Home
                })
            }

            return result
        }
    }
}
