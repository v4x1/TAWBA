package com.v4x1.tawba.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.SkyTimes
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

/** The sky of this moment, by the real prayer times of the chosen city. */
@HiltViewModel
class SkyViewModel @Inject constructor(
    places: PlaceRepository,
    settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val ticker = flow {
        while (true) {
            emit(clock.instant())
            delay(20_000)
        }
    }

    private var cache: Pair<Any, SkyTimes>? = null

    val heavens = combine(places.active, settings.settings, ticker, ::build)
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            heavensAt(clock.instant(), ZoneId.systemDefault(), SkyTimes()),
        )

    private fun build(place: Place?, settings: AppSettings, now: Instant): Heavens {
        val zone = place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrNull() } ?: ZoneId.systemDefault()
        if (place == null) return heavensAt(now, zone, SkyTimes())
        val date = now.atZone(zone).toLocalDate()
        val key = Triple(place, settings.calculation, date)
        val times = cache?.takeIf { it.first == key }?.second ?: timesOf(place, settings, now, zone)
            .also { cache = key to it }
        return heavensAt(now, zone, times)
    }

    private fun timesOf(place: Place, settings: AppSettings, now: Instant, zone: ZoneId): SkyTimes {
        val day = PrayerCalculator.calculate(place, now.atZone(zone).toLocalDate(), settings.calculation)
            ?: return SkyTimes()
        fun minute(prayer: Prayer) = day.at(prayer).atZone(zone).toLocalTime().toSecondOfDay() / 60
        return SkyTimes(
            fajr = minute(Prayer.FAJR),
            sunrise = minute(Prayer.SUNRISE),
            asr = minute(Prayer.ASR),
            maghrib = minute(Prayer.MAGHRIB),
            isha = minute(Prayer.ISHA),
        )
    }
}
