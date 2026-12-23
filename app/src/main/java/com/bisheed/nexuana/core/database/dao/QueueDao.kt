package com.bisheed.nexuana.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.bisheed.nexuana.core.database.entity.QueueItemEntity
import com.bisheed.nexuana.core.database.entity.TrackEntity

@Dao
interface QueueDao {
    @Query("SELECT t.* FROM queue q INNER JOIN tracks t ON t.id = q.trackId ORDER BY q.position")
    suspend fun queuedTracks(): List<TrackEntity>

    @Insert
    suspend fun insert(items: List<QueueItemEntity>)

    @Query("DELETE FROM queue")
    suspend fun clear()

    @Transaction
    suspend fun replace(trackIds: List<Long>) {
        clear()
        insert(trackIds.mapIndexed { index, id -> QueueItemEntity(index, id) })
    }
}
