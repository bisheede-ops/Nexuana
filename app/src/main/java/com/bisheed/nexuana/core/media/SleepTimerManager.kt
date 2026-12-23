package com.bisheed.nexuana.core.media

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SleepTimerState {
    data object Off : SleepTimerState
    data class Countdown(val remainingMs: Long) : SleepTimerState
    data object EndOfTrack : SleepTimerState
}

class SleepTimerManager(
    private val scope: CoroutineScope,
    private val now: () -> Long,
) {
    private val _state = MutableStateFlow<SleepTimerState>(SleepTimerState.Off)
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    /** Set by the playback service; pauses the player. */
    var onExpire: (() -> Unit)? = null

    private var job: Job? = null

    fun start(minutes: Int) {
        require(minutes > 0)
        job?.cancel()
        val end = now() + minutes * 60_000L
        _state.value = SleepTimerState.Countdown(end - now())
        job = scope.launch {
            var remaining = end - now()
            while (remaining > 0) {
                _state.value = SleepTimerState.Countdown(remaining)
                delay(minOf(remaining, 1_000L))
                remaining = end - now()
            }
            _state.value = SleepTimerState.Off
            onExpire?.invoke()
        }
    }

    fun stopAtEndOfTrack() {
        job?.cancel()
        _state.value = SleepTimerState.EndOfTrack
    }

    /** The player has already paused itself at the end of the song. */
    fun onTrackEnded() {
        if (_state.value == SleepTimerState.EndOfTrack) _state.value = SleepTimerState.Off
    }

    fun cancel() {
        job?.cancel()
        _state.value = SleepTimerState.Off
    }
}
