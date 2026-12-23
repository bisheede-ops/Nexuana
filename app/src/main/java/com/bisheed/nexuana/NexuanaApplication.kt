package com.bisheed.nexuana

import android.app.Application
import android.os.SystemClock
import com.bisheed.nexuana.core.datastore.UserPreferencesStore
import com.bisheed.nexuana.core.database.NexuanaDatabase
import com.bisheed.nexuana.features.library.data.MediaStoreScanner
import com.bisheed.nexuana.features.library.data.LibraryRepository
import com.bisheed.nexuana.features.playlists.data.PlaylistRepository
import com.bisheed.nexuana.core.media.PlaybackController
import com.bisheed.nexuana.core.media.SleepTimerManager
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
