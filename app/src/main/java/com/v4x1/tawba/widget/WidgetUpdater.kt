package com.v4x1.tawba.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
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
        val ids = manager.getAppWidgetIds(ComponentName(context, NowWidget::class.java))
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val refresh = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, NowWidget::class.java).setAction(ACTION_WIDGET_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (ids.isEmpty()) {
            alarms.cancel(refresh)
            return
        }

        val localized = ContextCompat.getContextForLanguage(context)
        val state = nowState(localized, places.active.first(), settings.settings.first(), clock.instant())
        ids.forEach { id ->
            manager.updateAppWidget(id, sized(manager.getAppWidgetOptions(id)) { nowViews(localized, state, it.width, it.height) })
        }

        // RTC does not wake a sleeping phone: the widget is redrawn when the screen comes on.
        val at = state?.changesAt?.toEpochMilli() ?: return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        try {
            if (exact) alarms.setExact(AlarmManager.RTC, at, refresh) else alarms.set(AlarmManager.RTC, at, refresh)
        } catch (_: SecurityException) {
            alarms.set(AlarmManager.RTC, at, refresh)
        }
    }

    /** Draws the widget at the size, or sizes, that the home screen says it has. */
    private fun sized(options: Bundle, draw: (SizeF) -> RemoteViews): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizes = BundleCompat.getParcelableArrayList(
                options,
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                SizeF::class.java,
            ).orEmpty().filter { it.width > 0 && it.height > 0 }.distinct().take(4)
            if (sizes.isNotEmpty()) return RemoteViews(sizes.associateWith(draw))
        }
        // Older versions give the upright size as the smallest width and the largest height.
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 180
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 180
        return draw(SizeF(width.toFloat(), height.toFloat()))
    }
}
