package com.bisheed.nexuana.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    /** MediaStore audio id. */
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val uri: String,
    val folder: String,
    val dateAdded: Long,
    val isFavorite: Boolean = false,
)
