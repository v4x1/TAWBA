package com.v4x1.tawba.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.EventRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.IslamicEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class CalendarState(
    val today: LocalDate,
    val month: YearMonth,
    val selected: LocalDate?,
    val hijriAdjustment: Int,
    val events: List<IslamicEvent>,
    val country: String,
    val suggestMondayThursday: Boolean,
    val suggestShawwalSix: Boolean,
)

private const val MONTH = "month"
private const val SELECTED = "selected"

@HiltViewModel
class CalendarViewModel @Inject constructor(
    places: PlaceRepository,
    settings: SettingsRepository,
    events: EventRepository,
    private val clock: Clock,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val minutes = flow {
        while (true) {
            emit(clock.instant())
            delay(30_000)
        }
    }

    // What the user is looking at; null means "follow today".
    private val month = saved.getStateFlow<String?>(MONTH, null)
    private val selected = saved.getStateFlow<String?>(SELECTED, null)

    val state = combine(places.active, settings.settings, minutes, month, selected) { place, current, now, m, s ->
        val zone = place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrNull() } ?: ZoneId.systemDefault()
        val today = now.atZone(zone).toLocalDate()
        CalendarState(
            today = today,
            month = m?.let(YearMonth::parse) ?: YearMonth.from(today),
            selected = s?.let(LocalDate::parse),
            hijriAdjustment = current.hijriAdjustment,
            events = events.events,
            country = place?.country.orEmpty(),
            suggestMondayThursday = current.reminders.mondayThursday,
            suggestShawwalSix = current.reminders.shawwalSix,
        )
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun move(months: Long) {
        val current = state.value?.month ?: return
        val next = current.plusMonths(months)
        // The Hijri calendar tables cover a limited range.
        if (next.year !in 1940..2070) return
        saved[MONTH] = next.toString()
        saved[SELECTED] = null
    }

    fun today() {
        saved[MONTH] = null
        saved[SELECTED] = null
    }

    fun select(date: LocalDate) {
        saved[MONTH] = YearMonth.from(date).toString()
        saved[SELECTED] = date.toString()
    }
}
