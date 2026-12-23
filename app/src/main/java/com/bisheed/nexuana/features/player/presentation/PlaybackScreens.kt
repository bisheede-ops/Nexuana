@file:OptIn(ExperimentalMaterial3Api::class)

package com.bisheed.nexuana.features.player.presentation

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.bisheed.nexuana.core.media.SleepTimerState
import com.bisheed.nexuana.features.library.presentation.Artwork
import com.bisheed.nexuana.features.library.presentation.LibraryViewModel

private fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun MiniPlayer(playback: PlaybackViewModel, onOpen: () -> Unit) {
    val state by playback.state.collectAsStateWithLifecycle()
    val current = state.current ?: return

    Surface(tonalElevation = 3.dp) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.clickable(onClick = onOpen),
            leadingContent = { Artwork(current.artworkUri?.let(Uri::parse), 48.dp) },
            headlineContent = { Text(current.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = { Text(current.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingContent = {
                Row {
                    IconButton(onClick = { playback.controller.togglePlay() }) {
                        Icon(
                            if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            if (state.isPlaying) "Pause" else "Play",
                        )
                    }
                    IconButton(onClick = { playback.controller.next() }) {
                        Icon(Icons.Default.SkipNext, "Next")
                    }
                }
            },
        )
    }
}

@Composable
fun NowPlayingScreen(
    library: LibraryViewModel,
    playback: PlaybackViewModel,
    onBack: () -> Unit,
    onQueue: () -> Unit,
) {
    val state by playback.state.collectAsStateWithLifecycle()
    val tracks by library.tracks.collectAsStateWithLifecycle()
    val sleep by playback.sleepTimer.collectAsStateWithLifecycle()
    var showSleep by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val current = state.current
    val track = tracks.firstOrNull { it.id == current?.trackId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Now playing") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                actions = {
                    IconButton(onClick = { showSleep = true }) {
                        Icon(
                            Icons.Default.Bedtime,
                            "Sleep timer",
                            tint = if (sleep == SleepTimerState.Off) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                    IconButton(onClick = onQueue) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, "Queue")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            if (current == null) {
                Text("Nothing is playing.")
                return@Column
            }
            Artwork(current.artworkUri?.let(Uri::parse), 280.dp)
            Text(current.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2)
            Text(current.artist, maxLines = 1)

            Column(Modifier.fillMaxWidth()) {
                val duration = state.durationMs.coerceAtLeast(1).toFloat()
                Slider(
                    value = (dragging ?: state.positionMs.toFloat()).coerceIn(0f, duration),
                    valueRange = 0f..duration,
                    onValueChange = { dragging = it },
                    onValueChangeFinished = {
                        dragging?.let { playback.controller.seekTo(it.toLong()) }
                        dragging = null
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(dragging?.toLong() ?: state.positionMs))
                    Text(formatTime(state.durationMs))
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { playback.controller.toggleShuffle() }) {
                    Icon(
                        Icons.Default.Shuffle,
                        if (state.shuffle) "Shuffle on" else "Shuffle off",
                        tint = if (state.shuffle) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                    )
                }
                IconButton(onClick = { playback.controller.previous() }) {
                    Icon(Icons.Default.SkipPrevious, "Previous", Modifier.size(36.dp))
                }
                FilledIconButton(onClick = { playback.controller.togglePlay() }, Modifier.size(72.dp)) {
                    Icon(
                        if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        if (state.isPlaying) "Pause" else "Play",
                        Modifier.size(40.dp),
                    )
                }
                IconButton(onClick = { playback.controller.next() }) {
                    Icon(Icons.Default.SkipNext, "Next", Modifier.size(36.dp))
                }
                IconButton(onClick = { playback.controller.cycleRepeat() }) {
                    Icon(
                        if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                            Icons.Default.RepeatOne
                        } else {
                            Icons.Default.Repeat
                        },
                        "Repeat",
                        tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) {
                            MaterialTheme.colorScheme.outline
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }

            if (track != null) {
                IconButton(onClick = { library.toggleFavorite(track) }) {
                    Icon(
                        if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        if (track.isFavorite) "Remove from favorites" else "Add to favorites",
                    )
                }
            }
        }
    }
    if (showSleep) {
        SleepTimerDialog(playback, sleep, onDismiss = { showSleep = false })
    }
}

@Composable
private fun SleepTimerDialog(playback: PlaybackViewModel, state: SleepTimerState, onDismiss: () -> Unit) {
    val status = when (state) {
        SleepTimerState.Off -> "Off"
        SleepTimerState.EndOfTrack -> "Stops after this song"
        is SleepTimerState.Countdown -> "Stops in ${formatTime(state.remainingMs)}"
    }
    fun choose(action: () -> Unit) {
        action()
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep timer") },
        text = {
            Column {
                Text(status)
                listOf(15, 30, 45, 60).forEach { minutes ->
                    TextButton(onClick = { choose { playback.startSleepTimer(minutes) } }) {
                        Text("$minutes minutes")
                    }
                }
                TextButton(onClick = { choose(playback::sleepAtEndOfTrack) }) { Text("End of this song") }
                if (state != SleepTimerState.Off) {
                    TextButton(onClick = { choose(playback::cancelSleepTimer) }) { Text("Turn off") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun QueueScreen(playback: PlaybackViewModel, onBack: () -> Unit) {
    val state by playback.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Queue") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            // The index is the key because the same song can be queued twice.
            itemsIndexed(state.queue) { index, entry ->
                ListItem(
                    modifier = Modifier.clickable { playback.controller.jumpTo(index) },
                    headlineContent = {
                        Text(
                            entry.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (index == state.currentIndex) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    supportingContent = { Text(entry.artist, maxLines = 1) },
                    trailingContent = {
                        Row {
                            IconButton(
                                onClick = { playback.controller.move(index, index - 1) },
                                enabled = index > 0,
                            ) { Icon(Icons.Default.KeyboardArrowUp, "Move up") }
                            IconButton(
                                onClick = { playback.controller.move(index, index + 1) },
                                enabled = index < state.queue.lastIndex,
                            ) { Icon(Icons.Default.KeyboardArrowDown, "Move down") }
                            IconButton(onClick = { playback.controller.removeAt(index) }) {
                                Icon(Icons.Default.Close, "Remove from queue")
                            }
                        }
                    },
                )
            }
        }
    }
}
