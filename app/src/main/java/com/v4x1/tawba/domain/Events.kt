package com.v4x1.tawba.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** An Islamic date from events.json. It lasts from [day] to [lastDay] of the Hijri [month]. */
data class IslamicEvent(val id: String, val month: Int, val day: Int, val lastDay: Int = day)

object Events {
    /** Events falling on [date]. */
    fun on(date: LocalDate, all: List<IslamicEvent>, adjustment: Int): List<IslamicEvent> {
        val hijri = Hijri.of(date, adjustment)
        return all.filter { it.month == hijri.month && hijri.day in it.day..it.lastDay }
    }

    /** Events whose first day is [date]; reminders are sent once, not for every day of a period. */
    fun startingOn(date: LocalDate, all: List<IslamicEvent>, adjustment: Int): List<IslamicEvent> {
        val hijri = Hijri.of(date, adjustment)
        return all.filter { it.month == hijri.month && hijri.day == it.day }
    }

    /**
     * Whether a voluntary Monday or Thursday fast may be suggested on [date]. Never on either Eid,
     * on the days of Tashriq, or during Ramadan, when fasting is not voluntary.
     */
    fun isVoluntaryFastDay(date: LocalDate, adjustment: Int): Boolean {
        if (date.dayOfWeek != DayOfWeek.MONDAY && date.dayOfWeek != DayOfWeek.THURSDAY) return false
        val hijri = Hijri.of(date, adjustment)
        return when {
            hijri.month == Hijri.RAMADAN -> false
            hijri.month == 10 && hijri.day == 1 -> false
            hijri.month == 12 && hijri.day in 10..13 -> false
            else -> true
        }
    }
}
