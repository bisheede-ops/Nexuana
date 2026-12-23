package com.bisheed.nexuana.service

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.bisheed.nexuana.MainActivity
import com.bisheed.nexuana.NexuanaApplication
import com.bisheed.nexuana.core.datastore.ResumePoint
import com.bisheed.nexuana.core.media.SleepTimerState
import com.bisheed.nexuana.core.media.toMediaItem
import com.bisheed.nexuana.widget.NexuanaWidget
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private val app get() = application as NexuanaApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var session: MediaSession? = null

    /** Nothing is saved until the saved queue has been read, so it cannot be overwritten. */
    private var restored = false

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(SessionCallback())
            .build()

        player.addListener(PlayerListener(player))
        app.sleepTimer.onExpire = { player.pause() }
        scope.launch {
            app.sleepTimer.state.collect {
                player.pauseAtEndOfMediaItems = it == SleepTimerState.EndOfTrack
            }
        }
        scope.launch {
            restore(player)
            while (isActive) {
                delay(5_000)
                if (player.isPlaying) savePosition(player)
            }
        }
    }

    private suspend fun restore(player: ExoPlayer) {
        val tracks = app.database.queueDao().queuedTracks()
        val point = app.preferences.resumePoint()
        if (player.mediaItemCount == 0 && tracks.isNotEmpty()) {
            val index = point.index.coerceIn(0, tracks.lastIndex)
            player.shuffleModeEnabled = point.shuffle
            player.repeatMode = point.repeatMode
            player.setMediaItems(tracks.map { it.toMediaItem() }, index, point.positionMs)
            player.prepare() // stays paused until the user presses play
        }
        restored = true
    }

    private fun savePosition(player: Player) {
        if (!restored) return
        val point = ResumePoint(
            index = player.currentMediaItemIndex,
            positionMs = player.currentPosition,
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
        )
        app.appScope.launch { app.preferences.saveResumePoint(point) }
    }

    private fun saveQueue(player: Player) {
        if (!restored) return
        val ids = (0 until player.mediaItemCount).mapNotNull {
            player.getMediaItemAt(it).mediaId.toLongOrNull()
        }
        app.appScope.launch { app.database.queueDao().replace(ids) }
    }

    private fun updateWidget(player: Player) {
        val title = player.currentMediaItem?.mediaMetadata?.title?.toString()
        val playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED
        app.appScope.launch { NexuanaWidget.update(app, title, playing) }
    }

    private inner class PlayerListener(private val player: ExoPlayer) : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_TIMELINE_CHANGED)) saveQueue(player)
            if (events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_POSITION_DISCONTINUITY,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                )
            ) {
                savePosition(player)
            }
            if (events.containsAny(
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_MEDIA_METADATA_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                )
            ) {
                updateWidget(player)
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                app.sleepTimer.onTrackEnded()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            // The last song in the queue ends playback instead of pausing.
            if (playbackState == Player.STATE_ENDED) app.sleepTimer.onTrackEnded()
        }
    }

    private class SessionCallback : MediaSession.Callback {
        // Controllers send the file URI in requestMetadata; put it back on the item.
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
            mediaItems.map { it.buildUpon().setUri(it.requestMetadata.mediaUri).build() }.toMutableList(),
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run {
            savePosition(player)
            val title = player.currentMediaItem?.mediaMetadata?.title?.toString()
            app.appScope.launch { NexuanaWidget.update(app, title, false) }
            player.release()
            release()
        }
        session = null
        app.sleepTimer.onExpire = null
        app.sleepTimer.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
