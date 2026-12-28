package com.v4x1.tawba.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.ClockFormat
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Hijri
import com.v4x1.tawba.domain.HijriDay
import com.v4x1.tawba.domain.Method
import com.v4x1.tawba.domain.Moment
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.Schedule
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A calculation method proposed after the user moved to another country. */
data class MethodSuggestion(val method: Method, val country: String)

sealed interface PrayerUiState {
    data object Loading : PrayerUiState

    data object NoPlace : PrayerUiState

    data class Ready(
        val place: Place,
        val zone: ZoneId,
        val now: Instant,
        val date: LocalDate,
        val hijri: HijriDay,
        /** Null where the times cannot be computed, near the poles. */
        val day: DayTimes?,
        val moment: Moment?,
        val tomorrow: DayTimes?,
        val clockFormat: ClockFormat,
        val suggestion: MethodSuggestion?,
    ) : PrayerUiState
}

@HiltViewModel
class PrayerViewModel @Inject constructor(
    places: PlaceRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val ticker = flow {
        while (true) {
            val now = clock.instant()
            emit(now)
            // Wake up right after the next whole second.
            delay(1000 - now.toEpochMilli() % 1000)
        }
    }

    val state = combine(places.active, settings.settings, ticker, ::build)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrayerUiState.Loading)

    private var cache: Triple<Any, DayTimes?, DayTimes?>? = null

    private fun build(place: Place?, settings: AppSettings, now: Instant): PrayerUiState {
        if (place == null) return PrayerUiState.NoPlace
        val zone = runCatching { ZoneId.of(place.zoneId) }.getOrDefault(ZoneId.systemDefault())
        val date = now.atZone(zone).toLocalDate()

        // The times only change with the day, the place or the settings, not every second.
        val key = Triple(place, settings.calculation, date)
        val (_, today, tomorrow) = cache?.takeIf { it.first == key }
            ?: Triple<Any, DayTimes?, DayTimes?>(
                key,
                PrayerCalculator.calculate(place, date, settings.calculation),
                PrayerCalculator.calculate(place, date.plusDays(1), settings.calculation),
            ).also { cache = it }

        val suggested = Method.suggestedFor(place.country)
        val suggestion = MethodSuggestion(suggested, place.country).takeIf {
            settings.methodCountry != null &&
                settings.methodCountry != place.country &&
                settings.calculation.method != suggested
        }

        return PrayerUiState.Ready(
            place = place,
            zone = zone,
            now = now,
            date = date,
            hijri = Hijri.of(date, settings.hijriAdjustment),
            day = today,
            moment = if (today != null && tomorrow != null) Schedule.momentAt(now, today, tomorrow) else null,
            tomorrow = tomorrow,
            clockFormat = settings.clockFormat,
            suggestion = suggestion,
        )
    }

    fun answer(suggestion: MethodSuggestion, accept: Boolean) {
        viewModelScope.launch {
            if (accept) {
                settings.setMethod(suggestion.method, suggestion.country)
            } else {
                settings.setMethodCountry(suggestion.country)
            }
        }
    }
}
