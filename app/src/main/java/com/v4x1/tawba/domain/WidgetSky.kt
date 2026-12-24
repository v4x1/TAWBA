package com.v4x1.tawba.domain

import java.time.Duration
import java.time.Instant
import kotlin.math.pow
import kotlin.math.roundToInt

/** The stretch between two times of the day, which the home screen widget draws. */
data class Period(val current: Prayer, val startedAt: Instant, val next: Prayer, val nextAt: Instant) {
    /** Minutes still to wait; a started minute counts, so zero is only reached at the time itself. */
    fun minutesLeft(now: Instant): Long =
        (Duration.between(now, nextAt).toMillis().coerceAtLeast(0) + 59_999) / 60_000

    /** How much of the period has passed, from 0 to 1. */
    fun progress(now: Instant): Float {
        val length = Duration.between(startedAt, nextAt).toMillis()
        if (length <= 0) return 0f
        return (Duration.between(startedAt, now).toMillis().toFloat() / length).coerceIn(0f, 1f)
    }

    /** When the number of minutes left changes, and the widget with it. */
    fun nextChange(now: Instant): Instant = nextAt.minusSeconds((minutesLeft(now) - 1).coerceAtLeast(0) * 60)

    companion object {
        /** The period that [now] is in. The three days are yesterday, today and tomorrow. */
        fun at(now: Instant, yesterday: DayTimes, today: DayTimes, tomorrow: DayTimes): Period {
            val times = listOf(yesterday, today, tomorrow)
                .flatMap { day -> Prayer.entries.map { it to day.at(it) } }
                .sortedBy { it.second }
            val index = times.indexOfLast { !it.second.isAfter(now) }.coerceIn(0, times.size - 2)
            val (current, startedAt) = times[index]
            val (next, nextAt) = times[index + 1]
            return Period(current, startedAt, next, nextAt)
        }
    }
}

/** The two colours of the widget, top and bottom, and the colour of its text. */
data class Sky(val top: Int, val bottom: Int, val text: Int)

/** Each prayer has its colour; the next one comes in gradually, never in one jump. */
object Skies {
    const val BLEND_MINUTES = 30L
    private const val STEP_MINUTES = 3L
    private const val STEPS = (BLEND_MINUTES / STEP_MINUTES).toInt()

    const val WHITE = 0xFFFFFFFF.toInt()
    const val DARK = 0xFF3A2905.toInt()
    private const val BLACK = 0xFF000000.toInt()

    /** Text is never drawn on less contrast than this, also half-way between two colours. */
    const val CONTRAST = 3.0

    private val FAJR = 0xFFE9A92A.toInt() to 0xFFFFE9A8.toInt()
    private val DHUHR = 0xFF0C3A60.toInt() to 0xFF368EBF.toInt()
    private val ASR = 0xFF632607.toInt() to 0xFFC96A20.toInt()
    private val MAGHRIB = 0xFF3F1033.toInt() to 0xFFBC5368.toInt()
    private val ISHA = 0xFF050920.toInt() to 0xFF35529E.toInt()

    private const val VIOLET = 0xFF5A4A7A.toInt()
    private val DAWN = mix(VIOLET, BLACK, 0.25f) to mix(VIOLET, WHITE, 0.15f)

    private fun of(prayer: Prayer): Pair<Int, Int> = when (prayer) {
        // Between sunrise and noon the morning colour stays.
        Prayer.FAJR, Prayer.SUNRISE -> FAJR
        Prayer.DHUHR -> DHUHR
        Prayer.ASR -> ASR
        Prayer.MAGHRIB -> MAGHRIB
        Prayer.ISHA -> ISHA
    }

    /**
     * The colours in the period of [current], [minutesLeft] minutes before [next]. In the last
     * half hour they move a small step every three minutes; before Fajr by way of dawn violet.
     */
    fun at(current: Prayer, next: Prayer, minutesLeft: Long): Sky {
        var colors = of(current)
        if (next != Prayer.SUNRISE && minutesLeft <= BLEND_MINUTES) {
            val step = ((BLEND_MINUTES - minutesLeft) / STEP_MINUTES).toInt().coerceIn(0, STEPS - 1)
            val part = (step + 1f) / (STEPS + 1)
            colors = when {
                next != Prayer.FAJR -> mix(colors, of(next), part)
                part < 0.5f -> mix(colors, DAWN, part * 2)
                else -> mix(DAWN, FAJR, part * 2 - 1)
            }
        }
        return readable(colors.first, colors.second)
    }

    /** Picks white or dark text, and if needed shades a colour until that text can be read. */
    private fun readable(top: Int, bottom: Int): Sky {
        fun lowest(text: Int) = minOf(contrast(text, top), contrast(text, bottom))
        val text = if (lowest(WHITE) >= lowest(DARK)) WHITE else DARK
        val away = if (text == WHITE) BLACK else WHITE
        fun shade(color: Int): Int {
            var shaded = color
            while (contrast(text, shaded) < CONTRAST) shaded = mix(shaded, away, 0.04f)
            return shaded
        }
        return Sky(shade(top), shade(bottom), text)
    }

    private fun mix(from: Pair<Int, Int>, to: Pair<Int, Int>, part: Float) =
        mix(from.first, to.first, part) to mix(from.second, to.second, part)

    private fun mix(from: Int, to: Int, part: Float): Int {
        fun channel(shift: Int): Int {
            val a = from shr shift and 0xFF
            val b = to shr shift and 0xFF
            return (a + (b - a) * part).roundToInt().coerceIn(0, 255) shl shift
        }
        return BLACK or channel(16) or channel(8) or channel(0)
    }

    /** The contrast of two colours as accessibility guidelines measure it, from 1 to 21. */
    fun contrast(a: Int, b: Int): Double {
        fun light(color: Int): Double {
            fun channel(shift: Int): Double {
                val v = (color shr shift and 0xFF) / 255.0
                return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
        }
        val first = light(a)
        val second = light(b)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }
}
