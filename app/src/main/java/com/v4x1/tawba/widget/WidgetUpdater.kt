package com.v4x1.tawba.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Place
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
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
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val refresh = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, PrayerWidget::class.java).setAction(ACTION_WIDGET_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val localized = ContextCompat.getContextForLanguage(context)
        val place = places.active.first()
        val appSettings = settings.settings.first()
        val now = clock.instant()

        // Every widget provider we ship, and how to build its RemoteViews.
        val builders = listOf<Pair<Class<*>, (Context, Place?, AppSettings, Instant) -> Widget>>(
            PrayerWidget::class.java to { ctx, p, s, n -> buildWidget(ctx, p, s, n) },
            NowWidget::class.java to { ctx, p, s, n -> buildNowWidget(ctx, p, s, n) },
        )

        var any = false
        var nextChange: Instant? = null
        for ((clazz, build) in builders) {
            val ids = manager.getAppWidgetIds(ComponentName(context, clazz))
            if (ids.isEmpty()) continue
            any = true
            val widget = build(localized, place, appSettings, now)
            manager.updateAppWidget(ids, widget.views)
            val at = widget.changesAt
            if (at != null && (nextChange == null || at < nextChange)) nextChange = at
        }

        if (!any) {
            alarms.cancel(refresh)
            return
        }

        // RTC does not wake a sleeping phone: the widget is redrawn when the screen comes on.
        val at = nextChange?.toEpochMilli() ?: return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        try {
            if (exact) alarms.setExact(AlarmManager.RTC, at, refresh) else alarms.set(AlarmManager.RTC, at, refresh)
        } catch (_: SecurityException) {
            alarms.set(AlarmManager.RTC, at, refresh)
        }
    }
}
