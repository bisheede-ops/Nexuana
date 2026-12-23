package com.bisheed.nexuana.features.search.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bisheed.nexuana.NexuanaApplication
import com.bisheed.nexuana.features.library.data.searchTracks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexuanaApplication

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    val results = combine(app.libraryRepository.tracks, _query, ::searchTracks)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) {
        _query.value = value
    }
}
