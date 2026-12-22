package com.v4x1.tawba

import android.app.Application
import androidx.core.content.ContextCompat
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.notifications.AlarmScheduler
import com.v4x1.tawba.notifications.Channels
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@HiltAndroidApp
class TawbaApp : Application() {
    @Inject lateinit var places: PlaceRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var scheduler: AlarmScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        Channels.create(ContextCompat.getContextForLanguage(this))
        // Any change of place or settings sets the alarms again.
        scope.launch {
            combine(places.active, settings.settings) { place, current -> place to current }
                .distinctUntilChanged()
                .debounce(500)
                .collect { runCatching { scheduler.reschedule() } }
        }
    }
}
