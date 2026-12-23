package com.v4x1.tawba.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

internal const val ACTION_WIDGET_REFRESH = "com.v4x1.tawba.WIDGET_REFRESH"

/** Redraws the home screen widgets and sets the alarm for the next time they have to change. */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val places: PlaceRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    suspend fun update() {
        // Some devices have no home screen widgets at all.
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidget::class.java))
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val refresh = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, PrayerWidget::class.java).setAction(ACTION_WIDGET_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (ids.isEmpty()) {
            alarms.cancel(refresh)
            return
        }

        val widget = buildWidget(
            ContextCompat.getContextForLanguage(context),
            places.active.first(),
            settings.settings.first(),
            clock.instant(),
        )
        manager.updateAppWidget(ids, widget.views)

        // RTC does not wake a sleeping phone: the widget is redrawn when the screen comes on.
        val at = widget.changesAt?.toEpochMilli() ?: return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        try {
            if (exact) alarms.setExact(AlarmManager.RTC, at, refresh) else alarms.set(AlarmManager.RTC, at, refresh)
        } catch (_: SecurityException) {
            alarms.set(AlarmManager.RTC, at, refresh)
        }
    }
}
