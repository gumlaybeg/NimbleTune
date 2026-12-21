package com.gumlaybeg.nimbletune.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import com.gumlaybeg.nimbletune.db.daos.AlbumsDao
import com.gumlaybeg.nimbletune.db.daos.ArtistsDao
import com.gumlaybeg.nimbletune.db.daos.PlaylistsDao
import com.gumlaybeg.nimbletune.db.daos.QueueDao
import com.gumlaybeg.nimbletune.db.daos.SongsDao
import com.gumlaybeg.nimbletune.db.entities.AlbumArtistMap
import com.gumlaybeg.nimbletune.db.entities.AlbumEntity
import com.gumlaybeg.nimbletune.db.entities.ArtistEntity
import com.gumlaybeg.nimbletune.db.entities.Event
import com.gumlaybeg.nimbletune.db.entities.EventWithSong
import com.gumlaybeg.nimbletune.db.entities.FormatEntity
import com.gumlaybeg.nimbletune.db.entities.GenreEntity
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.db.entities.QueueEntity
import com.gumlaybeg.nimbletune.db.entities.QueueSongMap
import com.gumlaybeg.nimbletune.db.entities.RecentActivityItem
import com.gumlaybeg.nimbletune.db.entities.RecentActivityType
import com.gumlaybeg.nimbletune.db.entities.RelatedSongMap
import com.gumlaybeg.nimbletune.db.entities.SearchHistory
import com.gumlaybeg.nimbletune.db.entities.Song
import com.gumlaybeg.nimbletune.db.entities.SongAlbumMap
import com.gumlaybeg.nimbletune.db.entities.SongArtistMap
import com.gumlaybeg.nimbletune.db.entities.SongEntity
import com.gumlaybeg.nimbletune.db.entities.SongGenreMap
import com.gumlaybeg.nimbletune.extensions.toSQLiteQuery
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.MultiQueueObject
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import com.music.innertube.pages.AlbumPage
import kotlinx.coroutines.flow.Flow

@Dao
interface DatabaseDao : SongsDao, AlbumsDao, ArtistsDao, PlaylistsDao, QueueDao {

    @Transaction
    @Query("""
        SELECT song.*
        FROM (SELECT *, COUNT(1) AS referredCount
              FROM related_song_map
              GROUP BY relatedSongId) map
                 JOIN song ON song.id = map.relatedSongId
        WHERE songId IN (SELECT songId
                         FROM (SELECT songId
                               FROM event
                               ORDER BY ROWID DESC
                               LIMIT 5)
                         UNION
                         SELECT songId
                         FROM (SELECT songId
                               FROM event
                               WHERE timestamp > :now - 86400000 * 7
                               GROUP BY songId
                               ORDER BY SUM(playTime) DESC
                               LIMIT 5)
                         UNION
                         SELECT id
                         FROM (SELECT id
                               FROM song
                               ORDER BY totalPlayTime DESC
                               LIMIT 10))
        ORDER BY referredCount DESC
        LIMIT 100
    """)
    fun quickPicks(now: Long = System.currentTimeMillis()): Flow<List<Song>>

    @Query("SELECT * FROM format WHERE id = :id")
    fun format(id: String?): Flow<FormatEntity?>

    @Query("SELECT * FROM lyrics WHERE id = :id")
    fun lyrics(id: String?): Flow<LyricsEntity?>

    @Transaction
    @Query("SELECT * FROM event ORDER BY rowId DESC")
    fun events(): Flow<List<EventWithSong>>

    @Query("DELETE FROM event")
    fun clearListenHistory()

    @Query("SELECT * FROM search_history WHERE `query` LIKE :query || '%' ORDER BY id DESC")
    fun searchHistory(query: String = ""): Flow<List<SearchHistory>>

    @Query("DELETE FROM search_history")
    fun clearSearchHistory()

    @Query("SELECT COUNT(1) FROM related_song_map WHERE songId = :songId LIMIT 1")
    fun hasRelatedSongs(songId: String): Boolean

    @Transaction
    @Query(
        """
        SELECT song.*
        FROM (SELECT *
              FROM related_song_map
              GROUP BY relatedSongId) map
                 JOIN
             song
             ON song.id = map.relatedSongId
        WHERE songId = :songId
        """
    )
    fun relatedSongs(songId: String): List<Song>

    @Query("SELECT * FROM genre WHERE title = :name")
    fun genreByName(name: String): GenreEntity?

    @Query("SELECT * FROM genre WHERE title LIKE '%' || :query || '%' LIMIT :previewSize")
    fun genreByAproxName(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<GenreEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(genre: GenreEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(map: SongGenreMap)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(searchHistory: SearchHistory)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(event: Event)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(map: RelatedSongMap)

    @Query("SELECT COUNT(1) FROM song_artist_map WHERE songId = :songId")
    fun songArtistCount(songId: String): Int

    @Query("SELECT COUNT(1) FROM song_genre_map WHERE songId = :songId")
    fun songGenreCount(songId: String): Int

    @Transaction
    fun insert(mediaMetadata: MediaMetadata, block: (SongEntity) -> SongEntity = { it }) {
        val inserted = insert(mediaMetadata.toSongEntity().let(block)) != -1L
        if ((inserted || songArtistCount(mediaMetadata.id) == 0) && mediaMetadata.artists.isNotEmpty()) {
            mediaMetadata.artists.forEachIndexed { index, artist ->
                val artistId = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId()
                insert(
                    ArtistEntity(
                        id = artistId,
                        name = artist.name,
                        isLocal = artist.isLocal
                    )
                )
                insert(
                    SongArtistMap(
                        songId = mediaMetadata.id,
                        artistId = artistId,
                        position = index
                    )
                )
            }
        }
        if (inserted || songGenreCount(mediaMetadata.id) == 0) {
            mediaMetadata.genre?.forEachIndexed { index, genre ->
                val genreId = genreByName(genre.title)?.id ?: GenreEntity.generateGenreId()
                insert(
                    GenreEntity(
                        id = genreId,
                        title = genre.title,
                        isLocal = genre.isLocal
                    )
                )
                insert(
                    SongGenreMap(
                        songId = mediaMetadata.id,
                        genreId = genreId,
                        index = index
                    )
                )
            }
        }
    }

    @Transaction
    fun insert(albumPage: AlbumPage) {
        if (insert(AlbumEntity(
                id = albumPage.album.browseId,
                playlistId = albumPage.album.playlistId,
                title = albumPage.album.title,
                year = albumPage.album.year,
                thumbnailUrl = albumPage.album.thumbnail,
                songCount = albumPage.songs.size,
                duration = albumPage.songs.sumOf { it.duration ?: 0 }
            )) == -1L
        ) return
        albumPage.songs.map(SongItem::toMediaMetadata)
            .map { it.copy(isVideo = false) }
            .onEach(::insert)
            .mapIndexed { index, song ->
                SongAlbumMap(
                    songId = song.id,
                    albumId = albumPage.album.browseId,
                    index = index
                )
            }
            .forEach(::upsert)
        albumPage.album.artists
            ?.map { artist ->
                ArtistEntity(
                    id = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId(),
                    name = artist.name
                )
            }
            ?.onEach(::insert)
            ?.mapIndexed { index, artist ->
                AlbumArtistMap(
                    albumId = albumPage.album.browseId,
                    artistId = artist.id,
                    order = index
                )
            }
            ?.forEach(::insert)
    }

    @Query("DELETE FROM song_album_map WHERE albumId = :albumId")
    fun deleteAlbumSongMap(albumId: String)

    @Transaction
    fun update(album: AlbumEntity, albumPage: AlbumPage) {
        update(
            album.copy(
                id = albumPage.album.browseId,
                playlistId = albumPage.album.playlistId,
                title = albumPage.album.title,
                year = albumPage.album.year,
                thumbnailUrl = albumPage.album.thumbnail,
                songCount = albumPage.songs.size,
                duration = albumPage.songs.sumOf { it.duration ?: 0 }
            )
        )
        deleteAlbumSongMap(albumPage.album.browseId)
        albumPage.songs.map(SongItem::toMediaMetadata)
            .map { it.copy(isVideo = false) }
            .onEach(::insert)
            .mapIndexed { index, song ->
                SongAlbumMap(
                    songId = song.id,
                    albumId = albumPage.album.browseId,
                    index = index
                )
            }
            .forEach(::upsert)
        albumPage.album.artists
            ?.map { artist ->
                ArtistEntity(
                    id = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId(),
                    name = artist.name
                )
            }
            ?.onEach(::insert)
            ?.mapIndexed { index, artist ->
                AlbumArtistMap(
                    albumId = albumPage.album.browseId,
                    artistId = artist.id,
                    order = index
                )
            }
            ?.forEach(::insert)
    }

    @Upsert
    fun upsert(lyrics: LyricsEntity)

    @Upsert
    fun upsert(format: FormatEntity)

    @Delete
    fun delete(lyrics: LyricsEntity)

    @Delete
    fun delete(searchHistory: SearchHistory)

    @Delete
    fun delete(event: Event)

    @Transaction
    @Query("DELETE FROM genre WHERE isLocal = 1")
    fun nukeLocalGenre()

    @Transaction
    @Query("""
DELETE FROM format 
WHERE format.id IS NOT NULL 
AND NOT EXISTS (
    SELECT 1 FROM song WHERE song.id = format.id
);
    """)
    fun nukeDanglingFormatEntities()

    @Transaction
    @Query("DELETE FROM lyrics")
    fun nukeLocalLyrics()

    @Transaction
    @Query("DELETE FROM playlist WHERE isLocal = 0")
    fun nukeRemotePlaylists()

    @Transaction
    fun nukeLocalData() {
        nukeLocalSongs()
        nukeLocalArtists()
        nukeLocalAlbums()
        nukeLocalGenre()
    }

    @RawQuery
    fun raw(supportSQLiteQuery: SupportSQLiteQuery): Int

    fun checkpoint() {
        raw("PRAGMA wal_checkpoint(FULL)".toSQLiteQuery())
    }

    @Transaction
    fun saveQueue(mq: MultiQueueObject) {
        val songsSnapshot = mq.queue.toList()
        if (songsSnapshot.isEmpty()) {
            return
        }

        insert(
            QueueEntity(
                id = mq.id,
                title = mq.title,
                shuffled = mq.shuffled,
                queuePos = mq.queuePos,
                index = mq.index,
                playlistId = mq.playlistId
            )
        )

        deleteAllQueueSongs(mq.id)

        songsSnapshot.forEachIndexed { i, song ->
            insert(song)
            insert(
                QueueSongMap(
                    queueId = mq.id,
                    songId = song.id,
                    index = i.toLong(),
                    shuffledIndex = song.shuffleIndex.toLong()
                )
            )
        }
    }

    @Transaction
    fun rewriteQueue(mq: MultiQueueObject) {
        val snapshot = mq.deepCopy()
        delete(
            QueueEntity(
                id = snapshot.id,
                title = snapshot.title,
                shuffled = snapshot.shuffled,
                queuePos = snapshot.queuePos,
                index = snapshot.index,
                playlistId = snapshot.playlistId
            )
        )

        saveQueue(snapshot)
    }

    @Transaction
    fun rewriteAllQueues(queues: List<MultiQueueObject>) {
        val snapshots = queues.map { it.deepCopy() }
        deleteAllQueues()

        snapshots.forEach { mq ->
            saveQueue(mq)
        }
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(item: RecentActivityItem)

    @Delete
    fun delete(item: RecentActivityItem)

    @Query("DELETE FROM RecentActivityItem")
    fun clearRecentActivity()

    @Transaction
    fun insertRecentActivityItem(item: YTItem) {
        when (item) {
            is AlbumItem -> {
                insert(
                    RecentActivityItem(
                        id = item.browseId,
                        title = item.title,
                        thumbnail = item.thumbnail,
                        explicit = item.explicit,
                        shareLink = item.shareLink,
                        type = RecentActivityType.ALBUM,
                        playlistId = item.playlistId,
                        radioPlaylistId = null,
                        shufflePlaylistId = null
                    )
                )
            }

            is PlaylistItem -> {
                insert(
                    RecentActivityItem(
                        id = item.id,
                        title = item.title,
                        thumbnail = item.thumbnail,
                        explicit = item.explicit,
                        shareLink = item.shareLink,
                        type = RecentActivityType.PLAYLIST,
                        playlistId = item.id,
                        radioPlaylistId = item.radioEndpoint?.playlistId,
                        shufflePlaylistId = item.shuffleEndpoint?.playlistId
                    )
                )
            }

            is ArtistItem -> {
                insert(
                    RecentActivityItem(
                        id = item.id,
                        title = item.title,
                        thumbnail = item.thumbnail,
                        explicit = item.explicit,
                        shareLink = item.shareLink,
                        type = RecentActivityType.ARTIST,
                        playlistId = item.playEndpoint?.playlistId,
                        radioPlaylistId = item.radioEndpoint?.playlistId,
                        shufflePlaylistId = item.shuffleEndpoint?.playlistId
                    )
                )
            }

            else -> {}
        }
    }

    @Query("SELECT * FROM RecentActivityItem ORDER BY date DESC")
    fun recentActivity(): Flow<List<RecentActivityItem>>
}