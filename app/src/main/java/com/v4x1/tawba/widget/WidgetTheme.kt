package com.v4x1.tawba.widget

import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.Schedule
import java.time.Duration
import java.time.Instant

/**
 * The widget colour system. Each prayer owns a vertical gradient (top darker, bottom lighter) and
 * the text colour that reads on it. Colours never jump: in the 30 minutes before a prayer the
 * gradient blends from the previous prayer's colour to the new one, and the Isha→Fajr change
 * passes through a dawn violet. Text flips to dark whenever the card becomes light enough.
 */

/** Top (darker) and bottom (lighter) gradient stops plus the text colour for that card. */
data class PrayerColors(val top: Int, val bottom: Int, val text: Int)

private val FAJR = PrayerColors(0xFFE9A92A.toInt(), 0xFFFFE9A8.toInt(), 0xFF3A2905.toInt())
private val DHUHR = PrayerColors(0xFF0C3A60.toInt(), 0xFF368EBF.toInt(), 0xFFFFFFFF.toInt())
private val ASR = PrayerColors(0xFF632607.toInt(), 0xFFC96A20.toInt(), 0xFFFFFFFF.toInt())
private val MAGHRIB = PrayerColors(0xFF3F1033.toInt(), 0xFFBC5368.toInt(), 0xFFFFFFFF.toInt())
private val ISHA = PrayerColors(0xFF050920.toInt(), 0xFF35529E.toInt(), 0xFFFFFFFF.toInt())
private val DAWN_VIOLET = PrayerColors(0xFF5A4A7A.toInt(), 0xFF5A4A7A.toInt(), 0xFFFFFFFF.toInt())

private val BY_PRAYER = mapOf(
    Prayer.FAJR to FAJR,
    Prayer.DHUHR to DHUHR,
    Prayer.ASR to ASR,
    Prayer.MAGHRIB to MAGHRIB,
    Prayer.ISHA to ISHA,
)

private val DARK_TEXT = 0xFF3A2905.toInt()
private val WHITE_TEXT = 0xFFFFFFFF.toInt()

/** Blend two ARGB colours channel-wise; [t] in 0f..1f. */
fun blendColor(a: Int, b: Int, t: Float): Int {
    val ar = (a shr 16) and 0xFF
    val ag = (a shr 8) and 0xFF
    val ab = a and 0xFF
    val br = (b shr 16) and 0xFF
    val bg = (b shr 8) and 0xFF
    val bb = b and 0xFF
    val r = (ar + (br - ar) * t).toInt().coerceIn(0, 255)
    val g = (ag + (bg - ag) * t).toInt().coerceIn(0, 255)
    val bl = (ab + (bb - ab) * t).toInt().coerceIn(0, 255)
    return 0xFF000000.toInt() or (r shl 16) or (g shl 8) or bl
}

private fun blend(a: PrayerColors, b: PrayerColors, t: Float): PrayerColors =
    PrayerColors(blendColor(a.top, b.top, t), blendColor(a.bottom, b.bottom, t), 0)

/** Relative luminance of an ARGB colour, 0f..1f. */
private fun luminance(c: Int): Float {
    val r = ((c shr 16) and 0xFF) / 255f
    val g = ((c shr 8) and 0xFF) / 255f
    val b = (c and 0xFF) / 255f
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}

/** Dark text on light cards, white on dark ones. */
fun textColorFor(colors: PrayerColors): Int {
    val lum = (luminance(colors.top) + luminance(colors.bottom)) / 2f
    return if (lum > 0.55f) DARK_TEXT else WHITE_TEXT
}

/**
 * The gradient to show at [now]. Blends over the 30 minutes before each prayer; the Isha→Fajr
 * transition passes through the dawn violet and flips the text colour when contrast requires it.
 */
fun paletteAt(now: Instant, today: DayTimes, tomorrow: DayTimes): PrayerColors {
    val moment = Schedule.momentAt(now, today, tomorrow)
    val cur = BY_PRAYER.getValue(moment.current)
    val nxt = BY_PRAYER.getValue(moment.next)
    val windowStart = moment.nextAt.minus(Duration.ofMinutes(30))
    val t = when {
        now.isBefore(windowStart) -> 0f
        now.isBefore(moment.nextAt) ->
            Duration.between(windowStart, now).seconds.toFloat() / Duration.ofMinutes(30).seconds.toFloat()
        else -> 1f
    }
    val blended = if (moment.current == Prayer.ISHA && moment.next == Prayer.FAJR) {
        if (t < 0.5f) blend(ISHA, DAWN_VIOLET, t * 2f) else blend(DAWN_VIOLET, FAJR, (t - 0.5f) * 2f)
    } else {
        blend(cur, nxt, t)
    }
    return blended.copy(text = textColorFor(blended))
}

/** The next instant the widget must be redrawn for a colour step or a prayer change. */
fun nextRedraw(now: Instant, nextAt: Instant): Instant {
    val windowStart = nextAt.minus(Duration.ofMinutes(30))
    return when {
        now.isBefore(windowStart) -> windowStart
        now.isBefore(nextAt) -> {
            val stepMs = 5 * 60 * 1000L
            val nextStep = Instant.ofEpochMilli((now.toEpochMilli() / stepMs + 1) * stepMs)
            if (nextStep.isBefore(nextAt)) nextStep else nextAt
        }
        else -> nextAt
    }
}
