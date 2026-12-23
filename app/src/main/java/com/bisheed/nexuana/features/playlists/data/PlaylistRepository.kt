package com.bisheed.nexuana.features.playlists.data

import com.bisheed.nexuana.core.database.dao.PlaylistDao
import com.bisheed.nexuana.core.database.entity.PlaylistEntity

class PlaylistRepository(private val dao: PlaylistDao) {
    val playlists = dao.observePlaylists()

    fun tracks(playlistId: Long) = dao.observeTracks(playlistId)

    suspend fun create(name: String, firstTrackId: Long? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val id = dao.insert(PlaylistEntity(name = clean, createdAt = System.currentTimeMillis()))
        if (firstTrackId != null) dao.replaceTracks(id, listOf(firstTrackId))
    }

    suspend fun rename(id: Long, name: String) {
        if (name.isNotBlank()) dao.rename(id, name.trim())
    }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun add(playlistId: Long, trackId: Long) {
        val ids = ids(playlistId)
        if (trackId !in ids) dao.replaceTracks(playlistId, ids + trackId)
    }

    suspend fun remove(playlistId: Long, trackId: Long) =
        dao.replaceTracks(playlistId, ids(playlistId) - trackId)

    /** Swaps a song with its visible neighbour. */
    suspend fun swap(playlistId: Long, first: Long, second: Long) {
        val ids = ids(playlistId).toMutableList()
        val a = ids.indexOf(first)
        val b = ids.indexOf(second)
        if (a < 0 || b < 0) return
        ids[a] = second
        ids[b] = first
        dao.replaceTracks(playlistId, ids)
    }

    private suspend fun ids(playlistId: Long) = dao.entries(playlistId).map { it.trackId }
}
