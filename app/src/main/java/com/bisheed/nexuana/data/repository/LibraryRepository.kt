package com.bisheed.nexuana.data.repository

import com.bisheed.nexuana.data.local.dao.TrackDao
import com.bisheed.nexuana.data.local.entity.TrackEntity
import com.bisheed.nexuana.data.mediastore.TrackSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class Album(val id: Long, val name: String, val artist: String, val trackCount: Int)

data class Artist(val id: Long, val name: String, val trackCount: Int, val albumCount: Int)

fun groupAlbums(tracks: List<TrackEntity>): List<Album> =
    tracks.groupBy { it.albumId }
        .map { (id, songs) ->
            val artists = songs.map { it.artist }.distinct()
            Album(id, songs.first().album, artists.singleOrNull() ?: "Various artists", songs.size)
        }
        .sortedBy { it.name.lowercase() }

fun groupArtists(tracks: List<TrackEntity>): List<Artist> =
    tracks.groupBy { it.artistId }
        .map { (id, songs) ->
            Artist(id, songs.first().artist, songs.size, songs.map { it.albumId }.distinct().size)
        }
        .sortedBy { it.name.lowercase() }

fun searchTracks(tracks: List<TrackEntity>, query: String): List<TrackEntity> {
    val needle = query.trim()
    if (needle.isEmpty()) return emptyList()
    return tracks.filter {
        it.title.contains(needle, ignoreCase = true) ||
            it.artist.contains(needle, ignoreCase = true) ||
            it.album.contains(needle, ignoreCase = true)
    }
}

class LibraryRepository(
    private val dao: TrackDao,
    private val source: TrackSource,
) {
    private val scanLock = Mutex()

    val tracks: Flow<List<TrackEntity>> = dao.observeAll()
    val albums: Flow<List<Album>> = tracks.map(::groupAlbums)
    val artists: Flow<List<Artist>> = tracks.map(::groupArtists)

    /** Syncs the database with the chosen folders, keeping favourites. Returns the song count. */
    suspend fun rescan(folders: Set<String>): Int = scanLock.withLock {
        val scanned = source.scan(folders)
        val existing = dao.getAll()
        val favorites = existing.filter { it.isFavorite }.map { it.id }.toSet()
        val found = scanned.map { it.id }.toSet()

        dao.upsertAll(scanned.map { it.copy(isFavorite = it.id in favorites) })
        // Chunked to stay under SQLite's bound-parameter limit.
        existing.map { it.id }.filterNot { it in found }.chunked(500).forEach { dao.deleteByIds(it) }
        scanned.size
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)
}
