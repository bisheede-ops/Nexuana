package com.bisheed.nexuana.core.media

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.bisheed.nexuana.core.database.entity.TrackEntity
import com.bisheed.nexuana.service.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

fun albumArtUri(albumId: Long): Uri =
    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)

fun TrackEntity.toMediaItem(): MediaItem {
    val fileUri = Uri.parse(uri)
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(fileUri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(fileUri).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(albumArtUri(albumId))
                .build(),
        )
        .build()
}

/** The UI's handle on the player that lives in [PlaybackService]. Call from the main thread. */
class PlaybackController(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var future: ListenableFuture<MediaController>? = null
    private var ticker: Job? = null

    fun connect() = withController { }

    private fun withController(block: (MediaController) -> Unit) {
        val pending = future ?: build().also { future = it }
        pending.addListener(
            {
                runCatching { pending.get() }
                    .onSuccess(block)
                    .onFailure { if (future === pending) future = null }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun build(): ListenableFuture<MediaController> {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val built = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    future = null
                    ticker?.cancel()
                    _state.update { it.copy(isPlaying = false) }
                }
            })
            .buildAsync()
        built.addListener(
            {
                runCatching { built.get() }.onSuccess { controller ->
                    controller.addListener(object : Player.Listener {
                        override fun onEvents(player: Player, events: Player.Events) = publish(player)
                    })
                    publish(controller)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        return built
    }

    private fun publish(player: Player) {
        val queue = (0 until player.mediaItemCount).map {
            val item = player.getMediaItemAt(it)
            QueueEntry(
                trackId = item.mediaId.toLongOrNull() ?: -1,
                title = item.mediaMetadata.title?.toString().orEmpty(),
                artist = item.mediaMetadata.artist?.toString().orEmpty(),
                artworkUri = item.mediaMetadata.artworkUri?.toString(),
            )
        }
        _state.value = PlaybackState(
            queue = queue,
            currentIndex = player.currentMediaItemIndex,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.coerceAtLeast(0),
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
        )
        ticker?.cancel()
        if (player.isPlaying) {
            ticker = scope.launch {
                while (isActive) {
                    delay(500)
                    _state.update { it.copy(positionMs = player.currentPosition.coerceAtLeast(0)) }
                }
            }
        }
    }

    fun play(tracks: List<TrackEntity>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (tracks.isEmpty()) return
        withController {
            if (shuffle != null) it.shuffleModeEnabled = shuffle
            it.setMediaItems(tracks.map { track -> track.toMediaItem() }, startIndex, 0)
            it.prepare()
            it.play()
        }
    }

    fun togglePlay() = withController {
        if (it.isPlaying) {
            it.pause()
        } else {
            if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition(0)
            it.prepare()
            it.play()
        }
    }

    fun next() = withController { it.seekToNext() }
    fun previous() = withController { it.seekToPrevious() }
    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }

    fun playNext(track: TrackEntity) = withController {
        val index = if (it.mediaItemCount == 0) 0 else it.currentMediaItemIndex + 1
        it.addMediaItem(index, track.toMediaItem())
        it.prepare()
    }

    fun addToQueue(track: TrackEntity) = withController {
        it.addMediaItem(track.toMediaItem())
        it.prepare()
    }

    fun jumpTo(index: Int) = withController {
        it.seekToDefaultPosition(index)
        it.play()
    }

    fun removeAt(index: Int) = withController { it.removeMediaItem(index) }
    fun move(from: Int, to: Int) = withController { it.moveMediaItem(from, to) }
    fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    fun cycleRepeat() = withController {
        it.repeatMode = when (it.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
}
