package com.bisheed.nexuana

import com.bisheed.nexuana.core.media.SleepTimerManager
import com.bisheed.nexuana.core.media.SleepTimerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerManagerTest {
    @Test
    fun expiresOnceWhenTimeIsUp() = runTest {
        var expired = 0
        val timer = SleepTimerManager(backgroundScope) { testScheduler.currentTime }
        timer.onExpire = { expired++ }

        timer.start(1)
        advanceTimeBy(59_000)
        runCurrent()
        assertEquals(0, expired)

        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(1, expired)
        assertEquals(SleepTimerState.Off, timer.state.value)
    }

    @Test
    fun cancelStopsTheCountdown() = runTest {
        var expired = 0
        val timer = SleepTimerManager(backgroundScope) { testScheduler.currentTime }
        timer.onExpire = { expired++ }

        timer.start(1)
        timer.cancel()
        advanceTimeBy(120_000)
        runCurrent()

        assertEquals(0, expired)
        assertEquals(SleepTimerState.Off, timer.state.value)
    }

    @Test
    fun endOfTrackClearsWhenTheSongEnds() = runTest {
        val timer = SleepTimerManager(backgroundScope) { testScheduler.currentTime }
        timer.stopAtEndOfTrack()
        assertEquals(SleepTimerState.EndOfTrack, timer.state.value)
        timer.onTrackEnded()
        assertEquals(SleepTimerState.Off, timer.state.value)
    }
}
