package com.bisheed.nexuana.features.home.presentation

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bisheed.nexuana.NexuanaApplication
import com.bisheed.nexuana.features.library.data.folderKeyFromDocumentId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Returns null for folders that are not on device storage or an SD card. */
fun folderKeyFromTreeUri(uri: Uri): String? =
    if (uri.authority == "com.android.externalstorage.documents") {
        folderKeyFromDocumentId(DocumentsContract.getTreeDocumentId(uri))
    } else {
        null
    }

const val UNSUPPORTED_FOLDER = "Pick a folder from internal storage or the SD card."

class SetupViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexuanaApplication

    val setupDone = app.preferences.setupDone
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val folders = app.preferences.folders
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun addFolder(uri: Uri) {
        val key = folderKeyFromTreeUri(uri)
        _error.value = if (key == null) UNSUPPORTED_FOLDER else null
        if (key != null) viewModelScope.launch { app.preferences.addFolder(key) }
    }

    fun removeFolder(folder: String) {
        viewModelScope.launch { app.preferences.removeFolder(folder) }
    }

    /** The library screen runs the first scan as soon as it opens. */
    fun finish() {
        viewModelScope.launch { app.preferences.setSetupDone() }
    }
}
