package com.v4x1.tawba.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    places: PlaceRepository,
) : ViewModel() {

    /** Null until read, so that a switch never shows a wrong state for a moment. */
    val settings = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val place = places.active.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun update(change: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch { repository.change() }
    }
}
