package com.gumlaybeg.nimbletune.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gumlaybeg.nimbletune.db.MusicDatabase
import com.gumlaybeg.nimbletune.utils.reportException
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumViewModel @Inject constructor(
    database: MusicDatabase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val albumId = savedStateHandle.get<String>("albumId")!!
    val albumWithSongs = database.albumWithSongs(albumId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val otherVersions = MutableStateFlow<List<AlbumItem>>(emptyList())
    val description = MutableStateFlow<String?>(null)
    val explicitSongIds = MutableStateFlow<Set<String>>(emptySet())
    val releaseType = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            val existing = database.albumWithSongs(albumId).first()
            YouTube.album(albumId).onSuccess {
                val fetchedThumb = it.album.thumbnail
                val existingSongIds = existing?.songs?.map { s -> s.id }.orEmpty()
                val fetchedSongIds = it.songs.map { s -> s.id }
                if (existing == null ||
                    existing.album.songCount == 0 ||
                    existingSongIds != fetchedSongIds ||
                    (!fetchedThumb.isNullOrBlank() && existing.album.thumbnailUrl != fetchedThumb)
                ) {
                    database.transaction {
                        if (existing == null) insert(it)
                        else update(existing.album, it)
                    }
                }
                otherVersions.value = it.otherVersions
                description.value = it.description?.takeIf { d -> d.isNotBlank() }
                explicitSongIds.value = it.songs.filter { s -> s.explicit }.map { s -> s.id }.toSet()
                releaseType.value = it.type
            }.onFailure {
                reportException(it)
                if (it.message?.contains("NOT_FOUND") == true) {
                    // This album no longer exists in YouTube Music
                    database.query {
                        existing?.album?.let(::delete)
                    }
                }
            }
        }
    }
}
