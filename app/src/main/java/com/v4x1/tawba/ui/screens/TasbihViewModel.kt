package com.v4x1.tawba.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.Cue
import com.v4x1.tawba.data.Feedback
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.data.TasbihRepository
import com.v4x1.tawba.domain.Tasbih
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TasbihViewModel @Inject constructor(
    private val repository: SettingsRepository,
    tasbih: TasbihRepository,
    private val feedback: Feedback,
) : ViewModel() {

    val dhikr = tasbih.dhikr

    val settings = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val ids get() = dhikr.map { it.id }

    fun count() {
        viewModelScope.launch {
            repository.countBead(ids)
            val current = repository.settings.first()
            val done = current.tasbih.count >= Tasbih.ROUND
            feedback.play(if (done) Cue.TARGET else Cue.BEAD, current.soundEffects, current.vibration)
            if (done) {
                // The full round stays visible for a moment before the next phrase appears.
                delay(1_200)
                repository.finishRound(ids)
            }
        }
    }

    fun reset() {
        viewModelScope.launch { repository.setTasbihCount(0) }
    }

    fun restore(count: Int) {
        viewModelScope.launch { repository.setTasbihCount(count) }
    }

    /** Goes to the phrase [steps] away and starts its round. */
    fun move(steps: Int) {
        val chosen = settings.value.tasbih.dhikrId
        choose(Tasbih.step(ids, chosen, steps))
    }

    fun choose(id: String) {
        viewModelScope.launch { repository.setTasbihDhikr(id) }
    }
}
