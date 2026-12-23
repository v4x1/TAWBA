package com.v4x1.tawba.widget

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.Schedule
import com.v4x1.tawba.notifications.openAppIntent
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.use24Hour
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The widget as it looks now, and when it has to be drawn again. */
class Widget(val views: RemoteViews, val changesAt: Instant?)

private class Cell(val prayer: Prayer, val box: Int, val name: Int, val time: Int)

private val cells = listOf(
    Cell(Prayer.FAJR, R.id.widget_cell_fajr, R.id.widget_name_fajr, R.id.widget_time_fajr),
    Cell(Prayer.DHUHR, R.id.widget_cell_dhuhr, R.id.widget_name_dhuhr, R.id.widget_time_dhuhr),
    Cell(Prayer.ASR, R.id.widget_cell_asr, R.id.widget_name_asr, R.id.widget_time_asr),
    Cell(Prayer.MAGHRIB, R.id.widget_cell_maghrib, R.id.widget_name_maghrib, R.id.widget_time_maghrib),
    Cell(Prayer.ISHA, R.id.widget_cell_isha, R.id.widget_name_isha, R.id.widget_time_isha),
)

/** The language of the phone itself, which the home screen uses, whatever language the app has. */
private fun phoneLocale(context: Context): Locale {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val locales = context.getSystemService(LocaleManager::class.java)?.systemLocales
        if (locales != null && !locales.isEmpty) return locales[0]
    }
    return Resources.getSystem().configuration.locales[0]
}

/** [context] must already use the app language. */
fun buildWidget(context: Context, place: Place?, settings: AppSettings, now: Instant): Widget {
    val views = RemoteViews(context.packageName, R.layout.widget_prayer)
    val locale = context.resources.configuration.locales[0]
    views.setOnClickPendingIntent(R.id.widget_root, context.openAppIntent())
    // The home screen may use another language than the app, so the direction is set here.
    views.setInt(R.id.widget_root, "setLayoutDirection", context.resources.configuration.layoutDirection)

    val zone = place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrDefault(ZoneId.systemDefault()) }
    val date = zone?.let { now.atZone(it).toLocalDate() }
    val today = if (place != null && date != null) PrayerCalculator.calculate(place, date, settings.calculation) else null
    val tomorrow = if (place != null && date != null) {
        PrayerCalculator.calculate(place, date.plusDays(1), settings.calculation)
    } else {
        null
    }

    if (place == null || zone == null || today == null || tomorrow == null) {
        views.setTextViewText(R.id.widget_next, context.getString(R.string.widget_no_place))
        views.setViewVisibility(R.id.widget_countdown, View.GONE)
        views.setViewVisibility(R.id.widget_place, View.GONE)
        views.setViewVisibility(R.id.widget_times, View.GONE)
        return Widget(views, null)
    }

    val moment = Schedule.momentAt(now, today, tomorrow)
    val shown = Schedule.dayToShow(now, today, tomorrow)
    val friday = shown.date.dayOfWeek == DayOfWeek.FRIDAY
    val use24 = use24Hour(context, settings.clockFormat)
    val long = DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", locale)
    // The narrow columns leave out AM and PM; the prayer names make the half of the day clear.
    val short = DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", locale)

    val nextFriday = moment.nextAt.atZone(zone).dayOfWeek == DayOfWeek.FRIDAY
    views.setTextViewText(
        R.id.widget_next,
        context.getString(
            R.string.notify_prayer_title,
            context.getString(prayerName(moment.next, nextFriday)),
            long.format(moment.nextAt.atZone(zone)),
        ),
    )
    views.setTextViewText(R.id.widget_place, place.displayName(locale.language))
    views.setViewVisibility(R.id.widget_place, View.VISIBLE)
    views.setViewVisibility(R.id.widget_times, View.VISIBLE)

    // The home screen draws the running countdown with the digits of the phone language. Where
    // those are not 0-9 it is left out; the time of the next prayer is still shown.
    val latinDigits = DecimalFormatSymbols.getInstance(phoneLocale(context)).zeroDigit == '0'
    views.setViewVisibility(R.id.widget_countdown, if (latinDigits) View.VISIBLE else View.GONE)
    val base = SystemClock.elapsedRealtime() + moment.nextAt.toEpochMilli() - now.toEpochMilli()
    views.setChronometerCountDown(R.id.widget_countdown, true)
    views.setChronometer(R.id.widget_countdown, base, null, true)

    val night = ContextCompat.getColor(context, R.color.night)
    val cream = ContextCompat.getColor(context, R.color.cream)
    val gold = ContextCompat.getColor(context, R.color.gold)
    cells.forEach { cell ->
        val next = cell.prayer == moment.next
        views.setTextViewText(cell.name, context.getString(prayerName(cell.prayer, friday)))
        views.setTextViewText(cell.time, short.format(shown.at(cell.prayer).atZone(zone)))
        views.setTextColor(cell.name, if (next) night else gold)
        views.setTextColor(cell.time, if (next) night else cream)
        views.setInt(cell.box, "setBackgroundResource", if (next) R.drawable.widget_highlight else 0)
    }

    return Widget(views, moment.nextAt)
}
