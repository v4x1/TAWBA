package com.v4x1.tawba.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.CityRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.SkyTimes
import com.v4x1.tawba.domain.skyTimes
import com.v4x1.tawba.ui.components.Heavens
import com.v4x1.tawba.ui.components.heavensAt
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/**
 * The sky of this moment, by today's real times of the chosen city. Until one is chosen, by those
 * of the largest city that keeps the phone's time.
 */
@HiltViewModel
class SkyViewModel @Inject constructor(
    places: PlaceRepository,
    settings: SettingsRepository,
    private val cities: CityRepository,
    private val clock: Clock,
) : ViewModel() {

    private val ticker = flow {
        while (true) {
            emit(clock.instant())
            delay(20_000)
        }
    }

    private var cache: Pair<Any, SkyTimes>? = null
    private var guessed: Pair<ZoneId, Place?>? = null

    val heavens = combine(places.active, settings.settings, ticker, ::build)
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            heavensAt(clock.instant(), ZoneId.systemDefault(), SkyTimes()),
        )

    private suspend fun build(chosen: Place?, settings: AppSettings, now: Instant): Heavens {
        val place = chosen ?: likelyPlace(ZoneId.systemDefault())
        val zone = place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrNull() } ?: ZoneId.systemDefault()
        if (place == null) return heavensAt(now, zone, SkyTimes())
        val date = now.atZone(zone).toLocalDate()
        val key = Triple(place, settings.calculation, date)
        val times = cache?.takeIf { it.first == key }?.second
            ?: skyTimes(place, date, settings.calculation, zone).also { cache = key to it }
        return heavensAt(now, zone, times)
    }

    private suspend fun likelyPlace(zone: ZoneId): Place? {
        guessed?.takeIf { it.first == zone }?.let { return it.second }
        return cities.guess(zone).also { guessed = zone to it }
    }
}
