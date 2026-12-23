package com.v4x1.tawba.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.ClockFormat
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.PrayerCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TimetableState(
    val place: Place,
    val zone: ZoneId,
    val month: YearMonth,
    val today: LocalDate,
    /** One entry per day; days whose times cannot be computed are left out. */
    val days: List<DayTimes>,
    val clockFormat: ClockFormat,
)

@HiltViewModel
class TimetableViewModel @Inject constructor(
    places: PlaceRepository,
    settings: SettingsRepository,
    private val saved: SavedStateHandle,
    private val clock: Clock,
) : ViewModel() {

    /** Months away from the current one. */
    private val offset = saved.getStateFlow(OFFSET, 0)

    val state = combine(places.active, settings.settings, offset) { place, current, months ->
        place?.let {
            val zone = runCatching { ZoneId.of(it.zoneId) }.getOrDefault(ZoneId.systemDefault())
            val today = clock.instant().atZone(zone).toLocalDate()
            val month = YearMonth.from(today).plusMonths(months.toLong())
            TimetableState(
                place = it,
                zone = zone,
                month = month,
                today = today,
                days = (1..month.lengthOfMonth()).mapNotNull { day ->
                    PrayerCalculator.calculate(it, month.atDay(day), current.calculation)
                },
                clockFormat = current.clockFormat,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun move(months: Int) {
        saved[OFFSET] = offset.value + months
    }

    private companion object {
        const val OFFSET = "month_offset"
    }
}
