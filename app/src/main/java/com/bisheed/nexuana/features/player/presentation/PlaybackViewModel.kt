package com.bisheed.nexuana.features.player.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.bisheed.nexuana.NexuanaApplication

class PlaybackViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexuanaApplication

    val controller = app.playbackController
    val state = controller.state
    val sleepTimer = app.sleepTimer.state

    fun connect() = controller.connect()

    fun startSleepTimer(minutes: Int) = app.sleepTimer.start(minutes)
    fun sleepAtEndOfTrack() = app.sleepTimer.stopAtEndOfTrack()
    fun cancelSleepTimer() = app.sleepTimer.cancel()
}
