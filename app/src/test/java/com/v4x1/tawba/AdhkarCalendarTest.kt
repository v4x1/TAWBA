package com.v4x1.tawba

import com.v4x1.tawba.domain.Adhkar
import com.v4x1.tawba.domain.CalendarMonth
import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Dhikr
import com.v4x1.tawba.domain.HijriDay
import com.v4x1.tawba.domain.IslamicEvent
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.Season
import com.v4x1.tawba.domain.Suggestion
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdhkarCalendarTest {
    private fun at(time: String): Instant =
        LocalDate.of(2027, 1, 10).atTime(LocalTime.parse(time)).toInstant(ZoneOffset.UTC)

    private val day = DayTimes(
        LocalDate.of(2027, 1, 10),
        mapOf(
            Prayer.FAJR to at("06:00"),
            Prayer.SUNRISE to at("07:30"),
            Prayer.DHUHR to at("12:20"),
            Prayer.ASR to at("15:00"),
            Prayer.MAGHRIB to at("17:20"),
            Prayer.ISHA to at("18:50"),
        ),
    )

    @Test
    fun suggestionFollowsThePrayers() {
        assertEquals(Suggestion.SLEEP, Adhkar.suggest(at("05:00"), day))
        assertEquals(Suggestion.MORNING, Adhkar.suggest(at("06:00"), day))
        assertEquals(Suggestion.MORNING, Adhkar.suggest(at("14:59"), day))
        assertEquals(Suggestion.EVENING, Adhkar.suggest(at("15:00"), day))
        assertEquals(Suggestion.SLEEP, Adhkar.suggest(at("19:00"), day))
    }

    @Test
    fun searchIgnoresHarakatAndCase() {
        // Ordinary words, not religious text.
        val item = Dhikr("1", "home", "كِتَابٌ", mapOf("en" to "Book"), 1, emptyMap())
        assertEquals(listOf(item), Adhkar.search(listOf(item), "كتاب"))
        assertEquals(listOf(item), Adhkar.search(listOf(item), "BOOK"))
        assertTrue(Adhkar.search(listOf(item), "  ").isEmpty())
    }

    @Test
    fun weeksStartOnMonday() {
        val weeks = CalendarMonth.weeks(YearMonth.of(2027, 3))
        assertTrue(weeks.all { it.size == 7 })
        assertEquals(LocalDate.of(2027, 3, 1), weeks.first().first())
        assertEquals(31, weeks.flatten().filterNotNull().size)
        val december = CalendarMonth.weeks(YearMonth.of(2026, 12))
        assertEquals(DayOfWeek.TUESDAY.value - 1, december.first().indexOfFirst { it != null })
    }

    @Test
    fun monthListsEachEventOnce() {
        val events = listOf(IslamicEvent("eid_fitr", 10, 1), IslamicEvent("tashriq", 12, 11, 13))
        val march = CalendarMonth.events(YearMonth.of(2027, 3), events, 0)
        assertEquals(listOf("eid_fitr"), march.map { it.second.id })
    }

    @Test
    fun seasonsFollowTheHijriDate() {
        assertEquals(Season.RAMADAN, Season.of(HijriDay(1448, 9, 1)))
        assertEquals(Season.EID_FITR, Season.of(HijriDay(1448, 10, 3)))
        assertEquals(Season.NONE, Season.of(HijriDay(1448, 10, 4)))
        assertEquals(Season.EID_ADHA, Season.of(HijriDay(1448, 12, 13)))
        assertEquals(Season.NONE, Season.of(HijriDay(1448, 12, 9)))
    }
}
