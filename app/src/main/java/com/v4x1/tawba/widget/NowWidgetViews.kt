package com.v4x1.tawba.widget

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.widget.RemoteViews
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.Schedule
import com.v4x1.tawba.notifications.openAppIntent
import com.v4x1.tawba.ui.arabicPrayerName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.use24Hour
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.Duration
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The "now" widget (2×2): the current prayer in English and Arabic, a live countdown to the next
 * prayer, a thin progress bar through the current prayer, and the next prayer's time.
 */
fun buildNowWidget(
    context: Context,
    place: Place?,
    settings: AppSettings,
    now: Instant,
    widthDp: Float = 180f,
    heightDp: Float = 180f,
): Widget {
    val views = RemoteViews(context.packageName, R.layout.widget_now)
    views.setInt(R.id.widget_root, "setLayoutDirection", context.resources.configuration.layoutDirection)
    views.setOnClickPendingIntent(R.id.widget_root, context.openAppIntent())
    val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL

    val zone = place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrDefault(ZoneId.systemDefault()) }
    val date = zone?.let { now.atZone(it).toLocalDate() }
    val today = if (place != null && date != null) {
        PrayerCalculator.calculate(place, date, settings.calculation)
    } else {
        null
    }
    val tomorrow = if (place != null && date != null) {
        PrayerCalculator.calculate(place, date.plusDays(1), settings.calculation)
    } else {
        null
    }

    val density = context.resources.displayMetrics.density
    // Render at the launcher's size instead of stretching a fixed bitmap when the widget resizes.
    val cardWidth = (widthDp * density).roundToInt().coerceAtLeast(1)
    val cardHeight = (heightDp * density).roundToInt().coerceAtLeast(1)
    if (place == null || zone == null || today == null || tomorrow == null) {
        views.setViewVisibility(R.id.widget_now_content, View.GONE)
        views.setViewVisibility(R.id.widget_now_empty, View.VISIBLE)
        views.setTextViewText(R.id.widget_now_empty, context.getString(R.string.widget_no_place))
        views.setImageViewBitmap(
            R.id.widget_now_bg,
            roundedGradient(
                cardWidth,
                cardHeight,
                0xFF17122E.toInt(),
                0xFF2A2150.toInt(),
                28f * density,
            ),
        )
        return Widget(views, null)
    }

    val locale = context.resources.configuration.locales[0]
    val moment = Schedule.momentAt(now, today, tomorrow)
    val friday = moment.nextAt.atZone(zone).dayOfWeek == DayOfWeek.FRIDAY
    val palette = paletteAt(now, today, tomorrow)

    views.setImageViewBitmap(
        R.id.widget_now_bg,
        roundedGradient(cardWidth, cardHeight, palette.top, palette.bottom, 28f * density),
    )

    val currentPrayer = widgetCurrentPrayer(moment)
    val englishContext = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) },
    )
    val currentName = englishContext.getString(prayerName(currentPrayer, friday))
    val currentAr = context.getString(arabicPrayerName(currentPrayer, friday))
    val nextName = context.getString(prayerName(moment.next, friday))
    val use24 = use24Hour(context, settings.clockFormat)
    val timeFmt = DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", locale)

    views.setTextViewText(R.id.widget_now_name, currentName)
    views.setImageViewBitmap(
        R.id.widget_now_name_ar,
        arabicTextBitmap(context, currentAr, palette.text, 17.3f),
    )
    views.setContentDescription(R.id.widget_now_name_ar, currentAr)
    views.setTextColor(R.id.widget_now_name, palette.text)
    views.setTextColor(R.id.widget_now_next, palette.text)
    views.setTextColor(R.id.widget_now_countdown, palette.text)
    views.setTextViewText(R.id.widget_now_countdown, formatCountdown(now, moment.nextAt))

    views.setTextViewText(
        R.id.widget_now_next,
        context.getString(R.string.widget_now_next, nextName, timeFmt.format(moment.nextAt.atZone(zone))),
    )

    val currentStart = today.at(currentPrayer)
    val span = Duration.between(currentStart, moment.nextAt).seconds.toFloat().coerceAtLeast(1f)
    val elapsed = Duration.between(currentStart, now).seconds.toFloat().coerceIn(0f, span)
    val progress = progressBar(
        // The XML view has 18 dp margins on both sides and fills the remaining width.
        ((widthDp - 36f) * density).roundToInt().coerceAtLeast(1),
        (3 * density).roundToInt().coerceAtLeast(1),
        elapsed / span,
        palette.text,
        rtl,
    )
    views.setImageViewBitmap(R.id.widget_now_progress, progress)

    return Widget(views, nextRedraw(now, moment.nextAt))
}
