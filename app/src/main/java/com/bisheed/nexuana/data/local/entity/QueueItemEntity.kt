package com.bisheed.nexuana.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "queue")
data class QueueItemEntity(
    @PrimaryKey val position: Int,
    val trackId: Long,
)
