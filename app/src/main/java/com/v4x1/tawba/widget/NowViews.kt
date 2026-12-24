package com.v4x1.tawba.widget

import android.content.Context
import android.widget.RemoteViews
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.domain.Period
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.Skies
import com.v4x1.tawba.notifications.openAppIntent
import com.v4x1.tawba.ui.arabicPrayerName
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.use24Hour
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** What the widget shows now, and when it has to be drawn again. */
class NowState(val content: NowContent, val changesAt: Instant)

/**
 * Null while no city is chosen, or where prayer times cannot be computed.
 * [context] must already use the app language.
 */
fun nowState(context: Context, place: Place?, settings: AppSettings, now: Instant): NowState? {
    if (place == null) return null
    val zone = runCatching { ZoneId.of(place.zoneId) }.getOrDefault(ZoneId.systemDefault())
    val date = now.atZone(zone).toLocalDate()
    fun day(offset: Long) = PrayerCalculator.calculate(place, date.plusDays(offset), settings.calculation)
    val period = Period.at(now, day(-1) ?: return null, day(0) ?: return null, day(1) ?: return null)

    val locale = context.resources.configuration.locales[0]
    fun friday(at: Instant) = at.atZone(zone).dayOfWeek == DayOfWeek.FRIDAY
    val current = period.current
    val name = context.getString(prayerName(current, friday(period.startedAt)))
    val arabicName = context.getString(arabicPrayerName(current, friday(period.startedAt)))

    val pattern = if (use24Hour(context, settings.clockFormat)) "HH:mm" else "h:mm a"
    val until = context.getString(
        R.string.widget_until,
        context.getString(prayerName(period.next, friday(period.nextAt))),
        DateTimeFormatter.ofPattern(pattern, locale).format(period.nextAt.atZone(zone)),
    )
    val minutes = period.minutesLeft(now)
    val countdown = String.format(Locale.ROOT, "%d:%02d", minutes / 60, minutes % 60)
    val inArabic = locale.language == "ar"

    val content = NowContent(
        name = name.takeUnless { inArabic },
        arabicName = arabicName,
        countdown = countdown,
        until = until,
        progress = period.progress(now),
        sky = Skies.at(current, period.next, minutes),
        description = listOf(name, countdown, until, place.displayName(locale.language)).joinToString(". "),
    )
    return NowState(content, period.nextChange(now))
}

/** The widget at a size in dp. */
fun nowViews(context: Context, state: NowState?, widthDp: Float, heightDp: Float): RemoteViews {
    val density = context.resources.displayMetrics.density
    // A very large widget is drawn a little smaller and stretched, to save memory.
    val scale = density * minOf(1f, 1080f / (maxOf(widthDp, heightDp) * density))
    val width = (widthDp * scale).roundToInt().coerceAtLeast(1)
    // Many home screens give two rows much more height than two columns have width. The card
    // stays close to the square of the design there and sits in the middle of its place.
    val height = (minOf(heightDp, widthDp * 1.15f) * scale).roundToInt().coerceAtLeast(1)

    val painter = NowPainter(context)
    val text = context.getString(R.string.widget_no_place)
    val picture = if (state != null) {
        painter.draw(state.content, width, height, scale)
    } else {
        painter.message(text, Skies.at(Prayer.ISHA, Prayer.FAJR, Long.MAX_VALUE), width, height, scale)
    }
    return RemoteViews(context.packageName, R.layout.widget_now).apply {
        setImageViewBitmap(R.id.widget_image, picture)
        setContentDescription(R.id.widget_image, state?.content?.description ?: text)
        setOnClickPendingIntent(android.R.id.background, context.openAppIntent())
    }
}
