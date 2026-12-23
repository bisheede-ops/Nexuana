package com.bisheed.nexuana.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.bisheed.nexuana.core.database.dao.PlaylistDao
import com.bisheed.nexuana.core.database.dao.QueueDao
import com.bisheed.nexuana.core.database.dao.TrackDao
import com.bisheed.nexuana.core.database.entity.PlaylistEntity
import com.bisheed.nexuana.core.database.entity.PlaylistTrackCrossRef
import com.bisheed.nexuana.core.database.entity.QueueItemEntity
import com.bisheed.nexuana.core.database.entity.TrackEntity

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        QueueItemEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class NexuanaDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun queueDao(): QueueDao

    companion object {
        fun create(context: Context): NexuanaDatabase =
            Room.databaseBuilder(context, NexuanaDatabase::class.java, "nexuana.db").build()
    }
}
