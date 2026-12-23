package com.bisheed.nexuana.features.settings.presentation

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bisheed.nexuana.NexuanaApplication
import com.bisheed.nexuana.core.permissions.AudioPermissionManager
import com.bisheed.nexuana.features.home.presentation.UNSUPPORTED_FOLDER
import com.bisheed.nexuana.features.home.presentation.folderKeyFromTreeUri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexuanaApplication

    val folders = app.preferences.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun addFolder(uri: Uri) {
        val key = folderKeyFromTreeUri(uri)
        if (key == null) {
            _message.value = UNSUPPORTED_FOLDER
            return
        }
        viewModelScope.launch {
            app.preferences.addFolder(key)
            scan()
        }
    }

    fun removeFolder(folder: String) {
        viewModelScope.launch {
            app.preferences.removeFolder(folder)
            scan()
        }
    }

    fun rescan() {
        viewModelScope.launch { scan() }
    }

    private suspend fun scan() {
        if (!AudioPermissionManager.isGranted(app)) {
            _message.value = "Allow access to audio files first."
            return
        }
        _message.value = "Scanning…"
        _message.value = try {
            val count = app.libraryRepository.rescan(app.preferences.folders.first())
            "Found $count songs."
        } catch (e: IllegalStateException) {
            "Scan failed. Try again."
        }
    }
}
