package com.bisheed.nexuana.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.bisheed.nexuana.core.database.entity.PlaylistEntity
import com.bisheed.nexuana.core.database.entity.PlaylistTrackCrossRef
import com.bisheed.nexuana.core.database.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

data class PlaylistWithCount(val id: Long, val name: String, val trackCount: Int)

@Dao
interface PlaylistDao {
    @Query(
        """
        SELECT p.id AS id, p.name AS name, COUNT(t.id) AS trackCount
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON pt.playlistId = p.id
        LEFT JOIN tracks t ON t.id = pt.trackId
        GROUP BY p.id
        ORDER BY p.name COLLATE NOCASE
        """,
    )
    fun observePlaylists(): Flow<List<PlaylistWithCount>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN playlist_tracks pt ON pt.trackId = t.id
        WHERE pt.playlistId = :playlistId
        ORDER BY pt.position
        """,
    )
    fun observeTracks(playlistId: Long): Flow<List<TrackEntity>>

    @Insert
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position")
    suspend fun entries(playlistId: Long): List<PlaylistTrackCrossRef>

    @Insert
    suspend fun insertEntries(entries: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clear(playlistId: Long)

    /** Rewrites a playlist in the given order so positions stay contiguous. */
    @Transaction
    suspend fun replaceTracks(playlistId: Long, trackIds: List<Long>) {
        clear(playlistId)
        insertEntries(trackIds.mapIndexed { index, id -> PlaylistTrackCrossRef(playlistId, id, index) })
    }
}
