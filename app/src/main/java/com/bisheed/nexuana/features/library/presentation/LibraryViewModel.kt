package com.bisheed.nexuana.features.library.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bisheed.nexuana.NexuanaApplication
import com.bisheed.nexuana.core.permissions.AudioPermissionManager
import com.bisheed.nexuana.core.database.entity.TrackEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexuanaApplication
    private val library = app.libraryRepository
    private val playlistRepository = app.playlistRepository
    private val sharing = SharingStarted.WhileSubscribed(5_000)

    val tracks = library.tracks.stateIn(viewModelScope, sharing, emptyList())
    val albums = library.albums.stateIn(viewModelScope, sharing, emptyList())
    val artists = library.artists.stateIn(viewModelScope, sharing, emptyList())
    val playlists = playlistRepository.playlists.stateIn(viewModelScope, sharing, emptyList())

    private val _scanning = MutableStateFlow(false)
    val scanning = _scanning.asStateFlow()

    fun rescan() {
        if (!AudioPermissionManager.isGranted(app) || _scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            try {
                library.rescan(app.preferences.folders.first())
            } catch (e: IllegalStateException) {
                // MediaStore unavailable: keep the last known library.
            } finally {
                _scanning.value = false
            }
        }
    }

    fun playlistTracks(id: Long) = playlistRepository.tracks(id)

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch { library.setFavorite(track.id, !track.isFavorite) }
    }

    fun createPlaylist(name: String, firstTrackId: Long? = null) {
        viewModelScope.launch { playlistRepository.create(name, firstTrackId) }
    }

    fun renamePlaylist(id: Long, name: String) {
        viewModelScope.launch { playlistRepository.rename(id, name) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { playlistRepository.delete(id) }
    }

    fun addToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch { playlistRepository.add(playlistId, trackId) }
    }

    fun removeFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch { playlistRepository.remove(playlistId, trackId) }
    }

    fun swapInPlaylist(playlistId: Long, first: Long, second: Long) {
        viewModelScope.launch { playlistRepository.swap(playlistId, first, second) }
    }
}
