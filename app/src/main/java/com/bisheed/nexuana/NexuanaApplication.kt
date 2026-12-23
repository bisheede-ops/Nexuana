package com.bisheed.nexuana

import android.app.Application
import android.os.SystemClock
import com.bisheed.nexuana.core.preferences.UserPreferencesStore
import com.bisheed.nexuana.data.local.NexuanaDatabase
import com.bisheed.nexuana.data.mediastore.MediaStoreScanner
import com.bisheed.nexuana.data.repository.LibraryRepository
import com.bisheed.nexuana.data.repository.PlaylistRepository
import com.bisheed.nexuana.playback.PlaybackController
import com.bisheed.nexuana.playback.SleepTimerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Holds the app-wide singletons. Small enough that a DI library is not needed. */
class NexuanaApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database by lazy { NexuanaDatabase.create(this) }
    val preferences by lazy { UserPreferencesStore(this) }
    val libraryRepository by lazy {
        LibraryRepository(database.trackDao(), MediaStoreScanner(contentResolver))
    }
    val playlistRepository by lazy { PlaylistRepository(database.playlistDao()) }
    val sleepTimer by lazy { SleepTimerManager(appScope) { SystemClock.elapsedRealtime() } }
    val playbackController by lazy { PlaybackController(this, appScope) }
}
