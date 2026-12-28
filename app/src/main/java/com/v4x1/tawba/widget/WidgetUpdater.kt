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
import androidx.core.os.BundleCompat
import com.v4x1.tawba.data.Dua
import com.v4x1.tawba.data.DuaRepository
import com.v4x1.tawba.data.EventRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.ui.AppLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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

    /** How many times each dua widget was tapped. */
    private val chosen by lazy { context.getSharedPreferences("widget_dua", Context.MODE_PRIVATE) }

    /** A tap on a dua widget. */
    suspend fun nextDua(widgetId: Int) {
        lock.withLock {
            chosen.edit().putInt("taps_$widgetId", chosen.getInt("taps_$widgetId", 0) + 1).apply()
        }
        update()
    }

    /** Painting the pictures takes long enough to make the screen stutter, so never on the main thread. */
    suspend fun update() = withContext(Dispatchers.Default) { redraw() }

    private suspend fun redraw() = lock.withLock {
        // Some devices have no home screen widgets at all.
        val manager = AppWidgetManager.getInstance(context) ?: return@withLock
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return@withLock
        val refresh = refresh(0)
        // The moment a prayer time comes, also when the screen is off.
        val atPrayer = refresh(1)
        // In case the countdown service is stopped by the phone.
        val watch = refresh(2)
        val placed = WidgetKind.entries
            .associateWith { manager.getAppWidgetIds(ComponentName(context, it.provider)) }
            .filterValues { it.isNotEmpty() }
        if (placed.isEmpty()) {
            alarms.cancel(refresh)
            alarms.cancel(atPrayer)
            alarms.cancel(watch)
            CountdownService.stop(context)
            return@withLock
        }

        val place = places.active.first()
        val current = settings.settings.first()
        val counting = place != null && current.widgetAppFont &&
            placed.keys.any { it == WidgetKind.NOW || it == WidgetKind.PRAYERS }
        if (!counting) {
            CountdownService.stop(context)
        } else if (!CountdownService.running) {
            // Refused in some background moments; the alarm below then tries again.
            CountdownService.start(context)
        }
        val data = WidgetData(
            AppLanguage.context(context),
            place,
            current,
            clock.instant(),
            events.events,
            // Until the service runs, the home screen counts, so that nothing stands still.
            appFont = counting && CountdownService.running,
        )
        placed.forEach { (kind, ids) ->
            // One widget that cannot be drawn must not stop the others.
            ids.forEach { id -> runCatching { manager.updateAppWidget(id, draw(data, kind, manager, id)) } }
        }

        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

        // A countdown that has reached zero must give way at once: this alarm may wake the phone.
        data.day?.period?.nextAt?.plusMillis(100)?.toEpochMilli()?.let { at ->
            try {
                if (exact) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, atPrayer)
                } else {
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, atPrayer)
                }
            } catch (_: SecurityException) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, atPrayer)
            }
        }

        if (counting) {
            // Five seconds after the next minute. While the service runs it moves this on every
            // minute, so it only goes off when the service is gone, and then starts it again.
            val late = (clock.millis() / 60_000 + 1) * 60_000 + 5_000
            try {
                if (exact) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC, late, watch)
                } else {
                    alarms.set(AlarmManager.RTC, late, watch)
                }
            } catch (_: SecurityException) {
                alarms.set(AlarmManager.RTC, late, watch)
            }
        } else {
            alarms.cancel(watch)
        }

        val next: Instant = placed.keys.mapNotNull { data.changesAt(it) }.minOrNull() ?: return@withLock
        // RTC does not wake a sleeping phone: the widgets are redrawn when the screen comes on.
        val at = next.toEpochMilli()
        try {
            if (exact) alarms.setExact(AlarmManager.RTC, at, refresh) else alarms.set(AlarmManager.RTC, at, refresh)
        } catch (_: SecurityException) {
            alarms.set(AlarmManager.RTC, at, refresh)
        }
    }

    /** Asks for the widgets to be redrawn. It is sent ahead of background work. */
    private fun refresh(code: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        code,
        Intent(context, NowWidget::class.java)
            .setAction(ACTION_WIDGET_REFRESH)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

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

    private fun pick(data: WidgetData, id: Int, sizes: List<SizeF>): Dua? =
        data.chooseDua(duas.duas, sizes.map { it.width to it.height }, chosen.getInt("taps_$id", 0))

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
