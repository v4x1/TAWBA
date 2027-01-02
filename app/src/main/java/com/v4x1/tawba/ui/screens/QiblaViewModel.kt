package com.v4x1.tawba.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.Compass
import com.v4x1.tawba.data.Cue
import com.v4x1.tawba.data.Feedback
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Qibla
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class QiblaState(
    val loading: Boolean = false,
    val place: Place? = null,
    val bearing: Double = 0.0,
    val hasCompass: Boolean = true,
    /** Smoothed heading. It is not limited to 0..360, so animations never spin the long way round. */
    val heading: Double? = null,
    val aligned: Boolean = false,
    val needsCalibration: Boolean = false,
)

@HiltViewModel
class QiblaViewModel @Inject constructor(
    places: PlaceRepository,
    private val settings: SettingsRepository,
    private val compass: Compass,
    private val feedback: Feedback,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = places.active
        .flatMapLatest { place -> if (place == null) flowOf(QiblaState()) else track(place) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), QiblaState(loading = true))

    /** The dial without the compass, ready for a page that waits beside another. */
    val still = places.active
        .map { place -> place?.let(::start) ?: QiblaState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), QiblaState(loading = true))

    /** What was last shown, for a screen that is not listening to the compass. */
    val latest: QiblaState get() = state.value

    private fun start(place: Place) = QiblaState(
        place = place,
        bearing = Qibla.bearing(place.latitude, place.longitude),
        hasCompass = compass.available,
    )

    private fun track(place: Place): Flow<QiblaState> = flow {
        val start = start(place)
        emit(start)
        if (!compass.available) return@flow

        var heading: Double? = null
        var aligned = false
        compass.readings(place).collect { reading ->
            val previous = heading
            val smoothed = if (previous == null) {
                reading.heading
            } else {
                previous + 0.15 * Qibla.turn(previous, reading.heading)
            }
            heading = smoothed

            val off = abs(Qibla.turn(smoothed, start.bearing))
            // A wider margin to leave than to enter avoids repeated buzzing at the edge.
            val now = if (aligned) off <= 6 else off <= 3
            if (now && !aligned && !reading.needsCalibration) {
                val current = settings.settings.first()
                feedback.play(Cue.ALIGNED, current.soundEffects, current.vibration)
            }
            aligned = now
            // To a tenth of a degree, so that a phone lying still redraws nothing.
            val shown = (smoothed * 10).roundToLong() / 10.0
            emit(start.copy(heading = shown, aligned = aligned, needsCalibration = reading.needsCalibration))
        }
    }
}
