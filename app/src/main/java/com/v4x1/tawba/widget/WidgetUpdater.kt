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
import com.v4x1.tawba.data.Dua
import com.v4x1.tawba.data.DuaRepository
import com.v4x1.tawba.data.EventRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Redraws the home screen widgets and sets the alarm for the next time they have to change. */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val places: PlaceRepository,
    private val settings: SettingsRepository,
    private val events: EventRepository,
    private val duas: DuaRepository,
    private val clock: Clock,
) {
    private val lock = Mutex()

    /** Which dua each dua widget shows. */
    private val chosen by lazy { context.getSharedPreferences("widget_dua", Context.MODE_PRIVATE) }

    /** A tap on a dua widget. */
    suspend fun nextDua(widgetId: Int) {
        lock.withLock {
            chosen.edit()
                .putString("avoid_$widgetId", chosen.getString("dua_$widgetId", null))
                .remove("dua_$widgetId")
                .apply()
        }
        update()
    }

    suspend fun update() = lock.withLock {
        // Some devices have no home screen widgets at all.
        val manager = AppWidgetManager.getInstance(context) ?: return@withLock
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return@withLock
        val refresh = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, NowWidget::class.java).setAction(ACTION_WIDGET_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val placed = WidgetKind.entries
            .associateWith { manager.getAppWidgetIds(ComponentName(context, it.provider)) }
            .filterValues { it.isNotEmpty() }
        if (placed.isEmpty()) {
            alarms.cancel(refresh)
            return@withLock
        }

        val data = WidgetData(
            ContextCompat.getContextForLanguage(context),
            places.active.first(),
            settings.settings.first(),
            clock.instant(),
            events.events,
        )
        placed.forEach { (kind, ids) ->
            // One widget that cannot be drawn must not stop the others.
            ids.forEach { id -> runCatching { manager.updateAppWidget(id, draw(data, kind, manager, id)) } }
        }

        val next: Instant = placed.keys.mapNotNull { data.changesAt(it) }.minOrNull() ?: return@withLock
        // RTC does not wake a sleeping phone: the widgets are redrawn when the screen comes on.
        val at = next.toEpochMilli()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        try {
            if (exact) alarms.setExact(AlarmManager.RTC, at, refresh) else alarms.set(AlarmManager.RTC, at, refresh)
        } catch (_: SecurityException) {
            alarms.set(AlarmManager.RTC, at, refresh)
        }
    }

    private fun draw(data: WidgetData, kind: WidgetKind, manager: AppWidgetManager, id: Int): RemoteViews {
        val sizes = sizes(manager.getAppWidgetOptions(id), kind)
        val dua = if (kind == WidgetKind.DUA) pick(data, id, sizes) else null
        val any = duas.duas.isNotEmpty()
        fun build(size: SizeF): RemoteViews = when (kind) {
            WidgetKind.NOW -> data.now(size.width, size.height)
            WidgetKind.PRAYERS -> data.prayers(size.width, size.height)
            WidgetKind.SUN_PATH -> data.sunPath(size.width, size.height)
            WidgetKind.HIJRI -> data.hijri(size.width, size.height)
            WidgetKind.DUA -> data.dua(id, dua, any, size.width, size.height)
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && sizes.size > 1) {
            RemoteViews(sizes.associateWith { build(it) })
        } else {
            build(sizes.first())
        }
    }

    /** The dua this widget keeps showing until it is tapped. */
    private fun pick(data: WidgetData, id: Int, sizes: List<SizeF>): Dua? {
        val dua = data.chooseDua(
            duas.duas,
            sizes.map { it.width to it.height },
            chosen.getString("dua_$id", null),
            chosen.getString("avoid_$id", null),
        )
        if (dua != null) chosen.edit().putString("dua_$id", dua.id).apply()
        return dua
    }

    /** The size, or sizes, in dp that the home screen says a widget has. */
    private fun sizes(options: Bundle, kind: WidgetKind): List<SizeF> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizes = BundleCompat.getParcelableArrayList(
                options,
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                SizeF::class.java,
            ).orEmpty().filter { it.width > 0 && it.height > 0 }.distinct().take(4)
            if (sizes.isNotEmpty()) return sizes
        }
        // Older versions give the upright size as the smallest width and the largest height.
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 }
            ?: if (kind.designWidth > 300) 320 else 160
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 160
        return listOf(SizeF(width.toFloat(), height.toFloat()))
    }
}
