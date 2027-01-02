package com.v4x1.tawba.domain

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.floor

/** The times that shape the sky, in minutes after midnight. The defaults serve only where none are known. */
data class SkyTimes(
    val fajr: Int = 5 * 60 + 30,
    val sunrise: Int = 7 * 60,
    val asr: Int = 15 * 60 + 30,
    val maghrib: Int = 18 * 60,
    val isha: Int = 19 * 60 + 30,
)

enum class SkyHour { NIGHT, DAWN, SUNRISE, DAY, AFTERNOON, DUSK }

/** The sky at one moment: on the way from the colours of [from] to those of [to]. */
data class SkyNow(
    val from: SkyHour,
    val to: SkyHour,
    val blend: Float,
    val sunUp: Boolean,
    /** How far the sun, or at night the moon, has come: 0 where it rises and 1 where it sets. */
    val travel: Float,
    /** 0 in daylight, 1 in the dark of night. */
    val stars: Float,
)

/**
 * The times of [date] at [place], on the clock of [zone]: late sunsets in summer, early ones in
 * winter. The defaults where they cannot be computed.
 */
fun skyTimes(place: Place, date: LocalDate, settings: CalculationSettings, zone: ZoneId): SkyTimes {
    val day = PrayerCalculator.calculate(place, date, settings) ?: return SkyTimes()
    fun minute(prayer: Prayer) = day.at(prayer).atZone(zone).toLocalTime().toSecondOfDay() / 60
    return SkyTimes(
        fajr = minute(Prayer.FAJR),
        sunrise = minute(Prayer.SUNRISE),
        asr = minute(Prayer.ASR),
        maghrib = minute(Prayer.MAGHRIB),
        isha = minute(Prayer.ISHA),
    )
}

object SkyClock {
    private const val DAY_MINUTES = 24 * 60
    private const val MONTH = 29.530588

    /** 6 January 2000 at 18:14 UTC, a new moon, in days since 1970. */
    private const val NEW_MOON = 10962.76

    fun at(minute: Float, times: SkyTimes): SkyNow {
        // Far north, the last times of a day may fall after midnight.
        val isha = if (times.isha < times.maghrib) times.isha + DAY_MINUTES else times.isha
        val wanted = listOf(
            times.fajr - 40 to SkyHour.NIGHT,
            times.fajr + 10 to SkyHour.DAWN,
            times.sunrise to SkyHour.SUNRISE,
            times.sunrise + 90 to SkyHour.DAY,
            times.asr - 30 to SkyHour.DAY,
            times.asr + 30 to SkyHour.AFTERNOON,
            times.maghrib - 45 to SkyHour.AFTERNOON,
            times.maghrib to SkyHour.DUSK,
            isha + 30 to SkyHour.NIGHT,
        )
        // Never backwards, however close together the times are.
        var latest = Int.MIN_VALUE
        val keys = wanted.map { (at, hour) ->
            latest = maxOf(latest, at)
            latest to hour
        }

        val next = keys.indexOfFirst { it.first > minute }
        val from: SkyHour
        val to: SkyHour
        val blend: Float
        if (next <= 0) {
            from = SkyHour.NIGHT
            to = SkyHour.NIGHT
            blend = 0f
        } else {
            val (start, before) = keys[next - 1]
            val (end, after) = keys[next]
            from = before
            to = after
            blend = (minute - start) / (end - start)
        }

        val sunUp = minute >= times.sunrise && minute <= times.maghrib
        val travel = if (sunUp) {
            (minute - times.sunrise) / (times.maghrib - times.sunrise).coerceAtLeast(1)
        } else {
            val since = if (minute < times.sunrise) minute + DAY_MINUTES else minute
            (since - times.maghrib) / (times.sunrise + DAY_MINUTES - times.maghrib).coerceAtLeast(1)
        }
        val stars = starsAt(from) + (starsAt(to) - starsAt(from)) * blend
        return SkyNow(from, to, blend, sunUp, travel.coerceIn(0f, 1f), stars)
    }

    private fun starsAt(hour: SkyHour): Float = when (hour) {
        SkyHour.NIGHT -> 1f
        SkyHour.DUSK -> 0.4f
        SkyHour.DAWN -> 0.35f
        SkyHour.SUNRISE, SkyHour.DAY, SkyHour.AFTERNOON -> 0f
    }

    /** The moon's age as a part of its month: 0 new, 0.5 full. [days] are days since 1970, UTC. */
    fun moonPhase(days: Double): Float {
        val months = (days - NEW_MOON) / MONTH
        return (months - floor(months)).toFloat()
    }
}
