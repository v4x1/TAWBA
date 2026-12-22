package com.v4x1.tawba.domain

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

data class HijriDay(val year: Int, val month: Int, val day: Int)

/**
 * Hijri dates from the Umm al-Qura calendar. Months are officially announced by crescent sighting,
 * so the user can shift the result by a few days.
 */
object Hijri {
    const val RAMADAN = 9

    fun of(date: LocalDate, adjustment: Int = 0): HijriDay {
        val hijrah = HijrahDate.from(date.plusDays(adjustment.toLong()))
        return HijriDay(
            year = hijrah.get(ChronoField.YEAR),
            month = hijrah.get(ChronoField.MONTH_OF_YEAR),
            day = hijrah.get(ChronoField.DAY_OF_MONTH),
        )
    }
}
