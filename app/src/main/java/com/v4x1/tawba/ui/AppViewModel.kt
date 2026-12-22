package com.v4x1.tawba.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Hijri
import com.v4x1.tawba.domain.Season
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** What the whole app needs: whether the welcome steps were done, and the season's look. */
data class AppState(val onboarded: Boolean, val season: Season)

@HiltViewModel
class AppViewModel @Inject constructor(
    settings: SettingsRepository,
    places: PlaceRepository,
    clock: Clock,
) : ViewModel() {

    private val minutes = flow {
        while (true) {
            emit(clock.instant())
            delay(60_000)
        }
    }

    /** Null until the saved settings have been read. */
    val state = combine(settings.onboarded, settings.settings, places.active, minutes) { done, current, place, now ->
        val zone = place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrNull() } ?: ZoneId.systemDefault()
        val hijri = Hijri.of(now.atZone(zone).toLocalDate(), current.hijriAdjustment)
        AppState(done, if (current.seasonalThemes) Season.of(hijri) else Season.NONE)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
