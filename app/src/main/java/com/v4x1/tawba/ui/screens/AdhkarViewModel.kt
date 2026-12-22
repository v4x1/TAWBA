package com.v4x1.tawba.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.AdhkarRepository
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.ArabicTextSize
import com.v4x1.tawba.data.Cue
import com.v4x1.tawba.data.Feedback
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Adhkar
import com.v4x1.tawba.domain.Dhikr
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.Suggestion
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Suggested(val suggestion: Suggestion, val fromPrayerTimes: Boolean)

data class AdhkarState(
    val loading: Boolean = true,
    val all: List<Dhikr> = emptyList(),
    val favourites: Set<String> = emptySet(),
) {
    fun category(name: String): List<Dhikr> =
        if (name == AdhkarRepository.FAVOURITES) {
            all.filter { it.id in favourites }
        } else {
            all.filter { it.category == name }
        }
}

@HiltViewModel
class AdhkarViewModel @Inject constructor(
    private val repository: AdhkarRepository,
    private val settingsRepository: SettingsRepository,
    places: PlaceRepository,
    private val feedback: Feedback,
    private val clock: Clock,
) : ViewModel() {

    val state = combine(repository.own, repository.favourites) { own, favourites ->
        AdhkarState(loading = false, all = repository.builtIn() + own, favourites = favourites)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdhkarState())

    val settings = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val minutes = flow {
        while (true) {
            emit(clock.instant())
            delay(30_000)
        }
    }

    val suggested = combine(places.active, settingsRepository.settings, minutes) { place, settings, now ->
        val zone = place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrNull() } ?: ZoneId.systemDefault()
        val local = now.atZone(zone)
        val day = place?.let { PrayerCalculator.calculate(it, local.toLocalDate(), settings.calculation) }
        if (day != null) {
            Suggested(Adhkar.suggest(now, day), fromPrayerTimes = true)
        } else {
            Suggested(Adhkar.suggest(local.toLocalTime()), fromPrayerTimes = false)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun count(done: Boolean) {
        viewModelScope.launch {
            val current = settings.value
            feedback.play(if (done) Cue.TARGET else Cue.BEAD, current.soundEffects, current.vibration)
        }
    }

    fun setTextSize(size: ArabicTextSize) {
        viewModelScope.launch { settingsRepository.setArabicTextSize(size) }
    }

    fun setFavourite(id: String, favourite: Boolean) {
        viewModelScope.launch { repository.setFavourite(id, favourite) }
    }

    fun save(ownId: Long?, arabic: String, translation: String, repeat: Int, source: String) {
        viewModelScope.launch {
            repository.save(ownId, arabic.trim(), translation.trim(), repeat, source.trim())
        }
    }

    fun delete(dhikr: Dhikr) {
        viewModelScope.launch { repository.delete(dhikr) }
    }
}
