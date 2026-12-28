package com.v4x1.tawba.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.CityRepository
import com.v4x1.tawba.data.DeviceLocation
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Place
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class GpsStatus { IDLE, SEARCHING, DENIED, DISABLED, FAILED }

@HiltViewModel
class LocationViewModel @Inject constructor(
    private val cities: CityRepository,
    private val places: PlaceRepository,
    private val device: DeviceLocation,
    private val settings: SettingsRepository,
    private val handle: SavedStateHandle,
) : ViewModel() {

    val query = handle.getStateFlow("query", "")

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val results = query
        .debounce(150)
        .mapLatest { cities.search(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val saved = places.saved.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val active = places.active.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _gps = MutableStateFlow(GpsStatus.IDLE)
    val gps = _gps.asStateFlow()

    /** The city the phone's time zone points to, offered before or instead of a position. */
    val guess = flow { emit(cities.guess(ZoneId.systemDefault())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _done = Channel<Unit>(Channel.CONFLATED)

    /** Emits once a place has been chosen, so the screen can close. */
    val done = _done.receiveAsFlow()

    fun search(text: String) {
        handle["query"] = text
    }

    fun select(place: Place) {
        viewModelScope.launch {
            places.select(place)
            _done.send(Unit)
        }
    }

    private var finishing = false

    /** Ends the first setup. Without a chosen place, the time zone's city shows times at once. */
    fun finishSetup(then: () -> Unit) {
        if (finishing) return
        finishing = true
        viewModelScope.launch {
            if (places.active.first() == null) {
                cities.guess(ZoneId.systemDefault())?.let { places.select(it) }
            }
            settings.setOnboarded()
            then()
        }
    }

    fun delete(place: Place) {
        viewModelScope.launch { places.delete(place) }
    }

    fun permissionDenied() {
        _gps.value = GpsStatus.DENIED
    }

    /** Call after the location permission has been granted. */
    fun useGps() {
        if (_gps.value == GpsStatus.SEARCHING) return
        if (!device.isEnabled()) {
            _gps.value = GpsStatus.DISABLED
            return
        }
        _gps.value = GpsStatus.SEARCHING
        viewModelScope.launch {
            val place = runCatching {
                device.current()?.let { cities.placeAt(it.latitude, it.longitude, ZoneId.systemDefault()) }
            }.getOrNull()
            if (place == null) {
                _gps.value = GpsStatus.FAILED
            } else {
                _gps.value = GpsStatus.IDLE
                select(place)
            }
        }
    }
}
