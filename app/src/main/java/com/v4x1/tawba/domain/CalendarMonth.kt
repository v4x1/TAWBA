package com.v4x1.tawba.domain

import java.time.LocalDate
import java.time.YearMonth

object CalendarMonth {
    /** The month in rows of seven, starting on Monday. Null cells pad the first and last week. */
    fun weeks(month: YearMonth): List<List<LocalDate?>> {
        val leading = month.atDay(1).dayOfWeek.value - 1
        val days = List(leading) { null } + (1..month.lengthOfMonth()).map(month::atDay)
        return days.chunked(7).map { week -> week + List(7 - week.size) { null } }
    }

    /** Each event that begins in [month], with the date it begins on, in date order. */
    fun events(month: YearMonth, all: List<IslamicEvent>, adjustment: Int): List<Pair<LocalDate, IslamicEvent>> =
        (1..month.lengthOfMonth()).map(month::atDay).flatMap { date ->
            Events.startingOn(date, all, adjustment).map { date to it }
        }
}
