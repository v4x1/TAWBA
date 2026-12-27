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
import com.v4x1.tawba.domain.DailyDua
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
    /**
     * Draws the countdowns into the pictures, in the app's font. Only right while something
     * redraws them every minute; otherwise the home screen has to count them itself.
     */
    val appFont: Boolean = true,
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
        // An hour before the next time the countdown loses its hours, and its "0:" is added.
        val lastHour = period?.nextAt?.minusSeconds(3600)?.plusMillis(100)?.takeIf { it.isAfter(now) }
        fun sooner(at: Instant) = lastHour?.let { minOf(at, it) } ?: at
        return when (kind) {
            // Live countdowns count by themselves, and CountdownService redraws the others.
            WidgetKind.NOW -> period?.let { sooner(minOf(it.nextColor(now), now.plus(Duration.ofMinutes(5)))) }
            WidgetKind.PRAYERS -> period?.let { sooner(minOf(it.nextColor(now), midnight)) }
            // The sun moves along its line.
            WidgetKind.SUN_PATH -> period?.let { minOf(it.nextColor(now), now.plus(Duration.ofMinutes(5))) }
            // A new dua every day.
            WidgetKind.DUA -> period?.let { minOf(it.nextColor(now), midnight) } ?: midnight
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

/** Hours and minutes to [until], cut off like the app's own countdown ("0:14"). */
private fun WidgetData.left(until: Instant): String =
    // Half a second on, so that a redraw right on a minute does not keep the old one.
    countdown(now.plusMillis(500), until).first

/**
 * Lays a countdown over a picture. The home screen counts it by itself, every second, so it cannot
 * be late. Its place is given by an empty picture that is scaled like the card, and its text size
 * is in dp, so that both follow a home screen that draws at another scale than the app.
 *
 * [label] is what is written around the time, with %s where the time goes.
 */
private fun WidgetData.live(
    layout: Int,
    card: Card,
    widthDp: Float,
    until: Instant,
    label: String,
    slot: TimerSlot,
    description: String,
): RemoteViews {
    val views = RemoteViews(context.packageName, layout)
    views.setOnClickPendingIntent(android.R.id.background, context.openAppIntent())
    val metrics = context.resources.displayMetrics
    // How much the picture is stretched on screen; 1 unless the widget is very large.
    val stretch = widthDp * metrics.density / card.width
    // Pictures tell their own scale, so that all of them are resized alike.
    val pictureDensity = (metrics.densityDpi / stretch).roundToInt()

    val before = Bitmap.createBitmap(
        slot.edge.roundToInt().coerceAtLeast(1),
        slot.top.roundToInt().coerceAtLeast(1),
        Bitmap.Config.ALPHA_8,
    )
    before.density = pictureDensity
    views.setImageViewBitmap(R.id.widget_before_timer, before)
    card.bitmap.density = pictureDensity
    views.setImageViewBitmap(R.id.widget_image, card.bitmap)
    views.setContentDescription(R.id.widget_image, description)

    val timer = if (rtl) R.id.widget_timer_rtl else R.id.widget_timer
    views.setViewVisibility(if (rtl) R.id.widget_timer else R.id.widget_timer_rtl, View.GONE)
    views.setViewVisibility(timer, View.VISIBLE)
    views.setTextViewTextSize(timer, TypedValue.COMPLEX_UNIT_DIP, slot.textSize * stretch / metrics.density)
    views.setTextColor(timer, card.ink)
    val margin = (slot.margin * stretch).roundToInt()
    views.setViewPadding(timer, margin, 0, margin, 0)
    val left = Duration.between(now, until)
    views.setChronometerCountDown(timer, true)
    // As in the app, under an hour still reads as hours: 0:14:56.
    val format = if (left < Duration.ofHours(1)) label.replace("%s", "0:%s") else label
    views.setChronometer(timer, SystemClock.elapsedRealtime() + left.toMillis(), format, true)
    return views
}

fun WidgetData.now(widthDp: Float, heightDp: Float): RemoteViews {
    val day = day ?: return noPlace(WidgetKind.NOW, widthDp, heightDp)
    val card = card(context, WidgetKind.NOW, sky, widthDp, heightDp)
    val period = day.period
    val current = period.current
    val name = day.name(current, period.startedAt)
    val until = context.getString(
        R.string.widget_until,
        day.name(period.next, period.nextAt),
        day.time(period.nextAt),
    )
    val description = listOf(name, until, day.place.displayName(day.language)).joinToString(". ")
    val slot = card.drawNow(
        NowContent(
            name = name.takeUnless { rtl },
            arabicName = day.arabicName(current, period.startedAt),
            countdown = if (appFont) left(period.nextAt) else null,
            until = until,
            progress = period.progress(now),
            description = description,
        ),
    )
    if (appFont) return context.picture(card, "${left(period.nextAt)}. $description")
    return live(R.layout.widget_now, card, widthDp, period.nextAt, "%s", slot, description)
}

private val FIVE = SunPath.POINTS

fun WidgetData.prayers(widthDp: Float, heightDp: Float): RemoteViews {
    val day = day ?: return noPlace(WidgetKind.PRAYERS, widthDp, heightDp)
    val card = card(context, WidgetKind.PRAYERS, sky, widthDp, heightDp)
    val moment = day.moment
    val hijri = Hijri.of(day.today.date, settings.hijriAdjustment)
    val months = context.resources.getStringArray(R.array.hijri_months)
    val next = day.name(moment.next, moment.nextAt)
    val content = PrayersContent(
        title = "${day.place.displayName(day.language)} · ${hijri.day} ${months[(hijri.month - 1).coerceIn(0, 11)]}",
        next = if (appFont) context.getString(R.string.widget_in, next, left(moment.nextAt)) else null,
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
    val slot = card.drawPrayers(content)
    val spoken = content.columns.joinToString(". ") { "${it.name ?: it.arabicName} ${it.time}" }
    val description = "${content.title}. $next ${day.time(moment.nextAt)}. $spoken"
    if (appFont) return context.picture(card, description)
    val label = context.getString(R.string.widget_in, next, "%s")
    return live(R.layout.widget_prayers, card, widthDp, moment.nextAt, label, slot, description)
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
 * Today's dua for a widget of these sizes that was tapped [taps] times, among those that can be
 * shown whole. Null if there is none.
 */
fun WidgetData.chooseDua(duas: List<Dua>, sizes: List<Pair<Float, Float>>, taps: Int): Dua? {
    val fitting = fittingDuas(duas, sizes)
    if (fitting.isEmpty()) return null
    val date = now.atZone(zoneOf(place)).toLocalDate()
    return fitting[DailyDua.index(fitting.size, date.toEpochDay(), taps)]
}

/** The duas that can be shown whole on a widget of each of these sizes. */
fun WidgetData.fittingDuas(duas: List<Dua>, sizes: List<Pair<Float, Float>>): List<Dua> {
    val cards = sizes.map { card(context, WidgetKind.DUA, sky, it.first, it.second) }
    return duas.filter { dua -> cards.all { it.fits(dua) } }
}

/** [any] tells an empty file from a widget too small for every dua. */
fun WidgetData.dua(widgetId: Int, dua: Dua?, any: Boolean, widthDp: Float, heightDp: Float): RemoteViews {
    val card = card(context, WidgetKind.DUA, sky, widthDp, heightDp)
    if (dua == null) {
        val text = context.getString(if (any) R.string.widget_dua_small else R.string.widget_no_dua)
        card.message(text)
        return context.picture(card, text)
    }
    card.drawDua(DuaContent(text = dua.arabic, source = dua.source, rtl = rtl))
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
