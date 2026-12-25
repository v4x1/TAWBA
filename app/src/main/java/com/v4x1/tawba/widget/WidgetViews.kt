package com.v4x1.tawba.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.Dua
import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Events
import com.v4x1.tawba.domain.Hijri
import com.v4x1.tawba.domain.IslamicEvent
import com.v4x1.tawba.domain.Period
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.Schedule
import com.v4x1.tawba.domain.Skies
import com.v4x1.tawba.domain.Sky
import com.v4x1.tawba.domain.SunPath
import com.v4x1.tawba.notifications.openAppIntent
import com.v4x1.tawba.ui.arabicEventName
import com.v4x1.tawba.ui.arabicPrayerName
import com.v4x1.tawba.ui.countdown
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.eventName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.use24Hour
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

internal const val ACTION_WIDGET_REFRESH = "com.v4x1.tawba.WIDGET_REFRESH"
internal const val ACTION_NEXT_DUA = "com.v4x1.tawba.NEXT_DUA"

/** The five widgets, their designs' sizes and how tall a card may be for its width. */
enum class WidgetKind(
    val provider: Class<out TawbaWidget>,
    val designWidth: Float,
    val designHeight: Float,
    val tallest: Float,
) {
    // Many home screens give two rows much more height than the design has: the card keeps
    // close to the design's shape and sits in the middle of its place. The square ones can
    // be stretched sideways, never made taller than a square.
    NOW(NowWidget::class.java, 180f, 180f, 1f),
    PRAYERS(PrayersWidget::class.java, 390f, 190f, 0.62f),
    SUN_PATH(SunPathWidget::class.java, 390f, 190f, 0.62f),
    DUA(DuaWidget::class.java, 390f, 190f, 0.62f),
    HIJRI(HijriWidget::class.java, 190f, 190f, 1f),
}

/** A moment at the chosen city, as the widgets need it. [context] must use the app language. */
class WidgetDay(
    val context: Context,
    val place: Place,
    val settings: AppSettings,
    val now: Instant,
    val zone: ZoneId,
    val today: DayTimes,
    val tomorrow: DayTimes,
    val period: Period,
) {
    val language: String = context.resources.configuration.locales[0].language
    val rtl = language == "ar"
    val sky: Sky get() = Skies.at(period.current, period.next, period.minutesLeft(now))
    val moment get() = Schedule.momentAt(now, today, tomorrow)

    private fun friday(at: Instant) = at.atZone(zone).dayOfWeek == DayOfWeek.FRIDAY
    fun name(prayer: Prayer, at: Instant): String = context.getString(prayerName(prayer, friday(at)))
    fun arabicName(prayer: Prayer, at: Instant): String = context.getString(arabicPrayerName(prayer, friday(at)))

    fun time(at: Instant): String {
        val pattern = if (use24Hour(context, settings.clockFormat)) "HH:mm" else "h:mm a"
        return DateTimeFormatter.ofPattern(pattern, context.resources.configuration.locales[0]).format(at.atZone(zone))
    }
}

/** Null while no city is chosen, or where prayer times cannot be computed. */
fun widgetDay(context: Context, place: Place?, settings: AppSettings, now: Instant): WidgetDay? {
    if (place == null) return null
    val zone = zoneOf(place)
    val date = now.atZone(zone).toLocalDate()
    fun day(offset: Long) = PrayerCalculator.calculate(place, date.plusDays(offset), settings.calculation)
    val today = day(0) ?: return null
    val tomorrow = day(1) ?: return null
    val period = Period.at(now, day(-1) ?: return null, today, tomorrow)
    return WidgetDay(context, place, settings, now, zone, today, tomorrow, period)
}

private fun zoneOf(place: Place?): ZoneId =
    place?.let { runCatching { ZoneId.of(it.zoneId) }.getOrNull() } ?: ZoneId.systemDefault()

/** Everything a widget can need besides its size. */
class WidgetData(
    val context: Context,
    val place: Place?,
    val settings: AppSettings,
    val now: Instant,
    val events: List<IslamicEvent>,
) {
    val day = widgetDay(context, place, settings, now)
    val rtl = context.resources.configuration.locales[0].language == "ar"

    /** The night colour while there are no prayer times to follow. */
    val sky: Sky = day?.sky ?: Skies.at(Prayer.ISHA, Prayer.FAJR, Long.MAX_VALUE)

    /** When a widget of this [kind] has to be drawn again. */
    fun changesAt(kind: WidgetKind): Instant? {
        val period = day?.period
        val zone = zoneOf(place)
        val midnight = now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().plusMillis(100)
        return when (kind) {
            WidgetKind.NOW, WidgetKind.PRAYERS -> period?.nextMinute(now)
            // The sun moves along its line.
            WidgetKind.SUN_PATH -> period?.let { minOf(it.nextColor(now), now.plus(Duration.ofMinutes(5))) }
            WidgetKind.DUA -> period?.nextColor(now)
            WidgetKind.HIJRI -> period?.let { minOf(it.nextColor(now), midnight) } ?: midnight
        }
    }
}

/** In dp: about the side of a two by two widget. */
private const val TALLEST_SQUARE = 190f

private fun card(context: Context, kind: WidgetKind, sky: Sky, widthDp: Float, heightDp: Float): Card {
    val density = context.resources.displayMetrics.density
    var tall = minOf(heightDp, widthDp * kind.tallest)
    // A stretched square widget keeps about the height it had.
    if (kind == WidgetKind.NOW || kind == WidgetKind.HIJRI) tall = minOf(tall, TALLEST_SQUARE)
    // A very large widget is drawn a little smaller and stretched, to save memory.
    val scale = density * minOf(1f, 1080f / (maxOf(widthDp, tall) * density))
    return Card(
        context,
        sky,
        (widthDp * scale).roundToInt().coerceAtLeast(1),
        (tall * scale).roundToInt().coerceAtLeast(1),
        scale,
        kind.designWidth,
        kind.designHeight,
    )
}

private fun Context.picture(card: Card, description: String): RemoteViews =
    RemoteViews(packageName, R.layout.widget_card).apply {
        setImageViewBitmap(R.id.widget_image, card.bitmap)
        setContentDescription(R.id.widget_image, description)
        setOnClickPendingIntent(android.R.id.background, openAppIntent())
    }

private fun WidgetData.noPlace(kind: WidgetKind, widthDp: Float, heightDp: Float): RemoteViews {
    val card = card(context, kind, sky, widthDp, heightDp)
    val text = context.getString(R.string.widget_no_place)
    card.message(text)
    return context.picture(card, text)
}

/**
 * The square widget is a picture with a live countdown beside its minutes, showing the seconds
 * only. Nothing here depends on the home screen drawing at the same scale as the app:
 *
 * - The countdown is placed after an empty picture that the home screen scales like the card.
 * - Its text size is in dp, so it scales like the card too.
 * - The home screen itself measures a hidden ":00", and everything of the countdown to the left
 *   of that room, the hours and minutes, is cut off.
 */
fun WidgetData.now(widthDp: Float, heightDp: Float): RemoteViews {
    val day = day
    val card = card(context, WidgetKind.NOW, sky, widthDp, heightDp)
    val views = RemoteViews(context.packageName, R.layout.widget_now)
    views.setOnClickPendingIntent(android.R.id.background, context.openAppIntent())
    val metrics = context.resources.displayMetrics
    // How much the picture is stretched on screen; 1 unless the widget is very large.
    val stretch = widthDp * metrics.density / card.width
    // Pictures tell their own scale, so that all of them are resized alike.
    val pictureDensity = (metrics.densityDpi / stretch).roundToInt()

    if (day == null) {
        val text = context.getString(R.string.widget_no_place)
        card.message(text)
        views.setContentDescription(R.id.widget_image, text)
        views.setViewVisibility(R.id.widget_seconds_box, View.GONE)
    } else {
        val period = day.period
        val current = period.current
        val name = day.name(current, period.startedAt)
        val left = countdown(now, period.nextAt).first
        val until = context.getString(
            R.string.widget_until,
            day.name(period.next, period.nextAt),
            day.time(period.nextAt),
        )
        val description = listOf(name, left, until, day.place.displayName(day.language)).joinToString(". ")
        val slot = card.drawNow(
            NowContent(
                name = name.takeUnless { rtl },
                arabicName = day.arabicName(current, period.startedAt),
                countdown = left,
                until = until,
                progress = period.progress(now),
                description = description,
            ),
        )
        views.setContentDescription(R.id.widget_image, description)

        val before = Bitmap.createBitmap(
            slot.left.roundToInt().coerceAtLeast(1),
            slot.top.roundToInt().coerceAtLeast(1),
            Bitmap.Config.ALPHA_8,
        )
        before.density = pictureDensity
        views.setImageViewBitmap(R.id.widget_before_seconds, before)
        views.setViewVisibility(R.id.widget_seconds_box, View.VISIBLE)
        val textDp = slot.textSize * stretch / metrics.density
        listOf(R.id.widget_seconds_room, R.id.widget_seconds).forEach {
            views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_DIP, textDp)
        }
        views.setTextColor(R.id.widget_seconds, card.ink)
        val base = SystemClock.elapsedRealtime() + Duration.between(now, period.nextAt).toMillis()
        views.setChronometerCountDown(R.id.widget_seconds, true)
        views.setChronometer(R.id.widget_seconds, base, null, true)
    }
    card.bitmap.density = pictureDensity
    views.setImageViewBitmap(R.id.widget_image, card.bitmap)
    return views
}

private val FIVE = SunPath.POINTS

fun WidgetData.prayers(widthDp: Float, heightDp: Float): RemoteViews {
    val day = day ?: return noPlace(WidgetKind.PRAYERS, widthDp, heightDp)
    val card = card(context, WidgetKind.PRAYERS, sky, widthDp, heightDp)
    val moment = day.moment
    val hijri = Hijri.of(day.today.date, settings.hijriAdjustment)
    val months = context.resources.getStringArray(R.array.hijri_months)
    val content = PrayersContent(
        title = "${day.place.displayName(day.language)} · ${hijri.day} ${months[(hijri.month - 1).coerceIn(0, 11)]}",
        next = context.getString(
            R.string.widget_in,
            day.name(moment.next, moment.nextAt),
            countdown(now, moment.nextAt).first,
        ),
        columns = FIVE.map { prayer ->
            val at = day.today.at(prayer)
            PrayerColumn(
                arabicName = day.arabicName(prayer, at),
                time = day.time(at),
                name = day.name(prayer, at).takeUnless { rtl },
                current = day.period.current == prayer,
            )
        },
        rtl = rtl,
    )
    card.drawPrayers(content)
    val spoken = content.columns.joinToString(". ") { "${it.name ?: it.arabicName} ${it.time}" }
    return context.picture(card, "${content.title}. ${content.next}. $spoken")
}

fun WidgetData.sunPath(widthDp: Float, heightDp: Float): RemoteViews {
    val day = day ?: return noPlace(WidgetKind.SUN_PATH, widthDp, heightDp)
    val card = card(context, WidgetKind.SUN_PATH, sky, widthDp, heightDp)
    val moment = day.moment
    val content = SunContent(
        title = context.getString(R.string.widget_next, day.name(moment.next, moment.nextAt)),
        time = day.time(moment.nextAt),
        names = FIVE.map { prayer ->
            val at = day.today.at(prayer)
            if (rtl) day.arabicName(prayer, at) else day.name(prayer, at)
        },
        sunX = SunPath.sunX(now, day.period),
        rtl = rtl,
    )
    card.drawSunPath(content)
    return context.picture(card, "${content.title} ${content.time}")
}

/**
 * The dua to show on a widget of these sizes: [chosen] if it fits them all, else another one,
 * not [avoid] when there is a choice. Null if none can be shown whole.
 */
fun WidgetData.chooseDua(
    duas: List<Dua>,
    sizes: List<Pair<Float, Float>>,
    chosen: String?,
    avoid: String?,
): Dua? {
    val cards = sizes.map { card(context, WidgetKind.DUA, sky, it.first, it.second) }
    val fitting = duas.filter { dua -> cards.all { it.fits(dua) } }
    return fitting.firstOrNull { it.id == chosen }
        ?: fitting.filter { it.id != avoid }.randomOrNull()
        ?: fitting.firstOrNull()
}

/** [any] tells an empty file from a widget too small for every dua. */
fun WidgetData.dua(widgetId: Int, dua: Dua?, any: Boolean, widthDp: Float, heightDp: Float): RemoteViews {
    val card = card(context, WidgetKind.DUA, sky, widthDp, heightDp)
    if (dua == null) {
        val text = context.getString(if (any) R.string.widget_dua_small else R.string.widget_no_dua)
        card.message(text)
        return context.picture(card, text)
    }
    card.drawDua(
        DuaContent(
            title = context.getString(R.string.widget_dua_title),
            source = dua.source,
            text = dua.arabic,
            hint = context.getString(R.string.widget_dua_again),
            rtl = rtl,
        ),
    )
    val another = Intent(context, DuaWidget::class.java)
        .setAction(ACTION_NEXT_DUA)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    return context.picture(card, "${dua.arabic}. ${dua.source}").apply {
        setOnClickPendingIntent(
            android.R.id.background,
            PendingIntent.getBroadcast(
                context,
                widgetId,
                another,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
    }
}

fun WidgetData.hijri(widthDp: Float, heightDp: Float): RemoteViews {
    val card = card(context, WidgetKind.HIJRI, sky, widthDp, heightDp)
    val date = now.atZone(zoneOf(place)).toLocalDate()
    val hijri = Hijri.of(date, settings.hijriAdjustment)
    val months = context.resources.getStringArray(R.array.hijri_months)
    val next = (0..400).firstNotNullOfOrNull { days ->
        Events.startingOn(date.plusDays(days.toLong()), events, settings.hijriAdjustment)
            .firstOrNull()?.let { it to days }
    }
    val event = next?.let { (event, days) ->
        val id = (if (rtl) arabicEventName(event.id) else eventName(event.id)) ?: return@let null
        val name = context.getString(id)
        val line = if (days == 0) {
            context.getString(R.string.widget_event_today, name)
        } else {
            context.resources.getQuantityString(R.plurals.widget_event_in, days, name, days.toString())
        }
        line.replaceFirstChar { it.uppercase() }
    }.orEmpty()
    val content = HijriContent(
        month = "${months[(hijri.month - 1).coerceIn(0, 11)]} ${hijri.year}",
        day = hijri.day.toString(),
        event = event,
        rtl = rtl,
    )
    card.drawHijri(content)
    return context.picture(card, "${content.day} ${content.month}. ${content.event}")
}
