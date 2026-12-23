package com.bisheed.nexuana.core.media

import androidx.media3.common.Player

data class QueueEntry(
    val trackId: Long,
    val title: String,
    val artist: String,
    val artworkUri: String?,
)

data class PlaybackState(
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
) {
    val current: QueueEntry? get() = queue.getOrNull(currentIndex)
}
