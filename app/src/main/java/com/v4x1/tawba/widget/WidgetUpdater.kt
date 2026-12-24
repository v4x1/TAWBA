package com.v4x1.tawba.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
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
private const val DEFAULT_WIDGET_SIZE_DP = 180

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
            Intent(context, NowWidget::class.java).setAction(ACTION_WIDGET_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val localized = ContextCompat.getContextForLanguage(context)
        val place = places.active.first()
        val appSettings = settings.settings.first()
        val now = clock.instant()

        // Every widget provider we ship, and how to build its RemoteViews.
        val builders = listOf<
            Pair<Class<*>, (Context, Place?, AppSettings, Instant, Float, Float) -> Widget>
            >(
            NowWidget::class.java to { ctx, p, s, n, width, height ->
                buildNowWidget(ctx, p, s, n, width, height)
            },
        )

        var any = false
        var nextChange: Instant? = null
        for ((clazz, build) in builders) {
            val ids = manager.getAppWidgetIds(ComponentName(context, clazz))
            if (ids.isEmpty()) continue
            any = true
            for (id in ids) {
                val rendered = widgetSizes(manager, id).map { size ->
                    size to build(localized, place, appSettings, now, size.width, size.height)
                }
                val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Android 12+ can select the bitmap rendered for the exact current size.
                    RemoteViews(rendered.associate { (size, widget) -> size to widget.views })
                } else {
                    rendered.first().second.views
                }
                manager.updateAppWidget(id, views)
                val at = rendered.first().second.changesAt
                if (at != null && (nextChange == null || at < nextChange)) nextChange = at
            }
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

    /** Exact sizes on Android 12+, with the legacy orientation estimate as a fallback. */
    private fun widgetSizes(manager: AppWidgetManager, id: Int): List<SizeF> {
        val options = manager.getAppWidgetOptions(id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizes = BundleCompat.getParcelableArrayList(
                options,
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                SizeF::class.java,
            )
            val valid = sizes.orEmpty().filter { it.width > 0f && it.height > 0f }
            if (valid.isNotEmpty()) return valid.distinct()
        }

        val minWidth = options.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
            DEFAULT_WIDGET_SIZE_DP,
        )
        val maxWidth = options.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,
            DEFAULT_WIDGET_SIZE_DP,
        )
        val minHeight = options.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,
            DEFAULT_WIDGET_SIZE_DP,
        )
        val maxHeight = options.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
            DEFAULT_WIDGET_SIZE_DP,
        )
        val portrait = SizeF(minWidth.coerceAtLeast(1).toFloat(), maxHeight.coerceAtLeast(1).toFloat())
        val landscape = SizeF(maxWidth.coerceAtLeast(1).toFloat(), minHeight.coerceAtLeast(1).toFloat())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return listOf(portrait, landscape).distinct()
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        return listOf(if (isLandscape) landscape else portrait)
    }
}
