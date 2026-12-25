package com.v4x1.tawba.domain

import java.time.Duration
import java.time.Instant

/**
 * The line of the sun-path widget, in the design's units (390 wide, 190 high, y downwards).
 * It passes through one point for each prayer and crosses the horizon at sunrise and sunset.
 * The places are those of the design, not a measurement of the real height of the sun.
 */
object SunPath {
    const val HORIZON = 122f

    private val X = floatArrayOf(22f, 50f, 136f, 208f, 280f, 338f, 368f)
    private val Y = floatArrayOf(146f, 137f, 77f, 86f, HORIZON, 143f, 145f)

    /** Where each prayer's point is: Fajr, Dhuhr, Asr, Maghrib and Isha. */
    val POINTS = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
    fun xOf(prayer: Prayer): Float = X[POINTS.indexOf(prayer) + 1]

    val start get() = X.first()
    val end get() = X.last()

    /** The slopes of a curve that never overshoots its points (Fritsch and Carlson). */
    private val slopes: FloatArray by lazy {
        val steps = FloatArray(X.size - 1) { (Y[it + 1] - Y[it]) / (X[it + 1] - X[it]) }
        FloatArray(X.size) { i ->
            when {
                i == 0 -> steps.first()
                i == X.lastIndex -> steps.last()
                steps[i - 1] * steps[i] <= 0 -> 0f
                else -> 2 * steps[i - 1] * steps[i] / (steps[i - 1] + steps[i])
            }
        }
    }

    /** The height of the line at [x]. */
    fun y(x: Float): Float {
        val at = x.coerceIn(start, end)
        val i = (X.indexOfLast { it <= at }).coerceIn(0, X.size - 2)
        val width = X[i + 1] - X[i]
        val t = (at - X[i]) / width
        val t2 = t * t
        val t3 = t2 * t
        return (2 * t3 - 3 * t2 + 1) * Y[i] + (t3 - 2 * t2 + t) * width * slopes[i] +
            (-2 * t3 + 3 * t2) * Y[i + 1] + (t3 - t2) * width * slopes[i + 1]
    }

    /** Where the rising line meets the horizon. */
    val sunriseX: Float by lazy {
        var low = xOf(Prayer.FAJR)
        var high = xOf(Prayer.DHUHR)
        repeat(30) {
            val middle = (low + high) / 2
            if (y(middle) > HORIZON) low = middle else high = middle
        }
        low
    }

    /** How far along the line the sun is at [now]; [period] is the one [now] is in. */
    fun sunX(now: Instant, period: Period): Float {
        fun place(prayer: Prayer) = if (prayer == Prayer.SUNRISE) sunriseX else xOf(prayer)
        // The night before Fajr and after Isha is the short tail at each end.
        val beforeFajr = period.current == Prayer.ISHA &&
            Duration.between(now, period.nextAt) < Duration.between(period.startedAt, now)
        val from = if (period.current == Prayer.ISHA && beforeFajr) start else place(period.current)
        val to = when {
            period.current != Prayer.ISHA -> place(period.next)
            beforeFajr -> xOf(Prayer.FAJR)
            else -> end
        }
        return from + (to - from) * period.progress(now)
    }
}
