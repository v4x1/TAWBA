package com.v4x1.tawba

import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.Schedule
import com.v4x1.tawba.widget.formatCountdown
import com.v4x1.tawba.widget.nextRedraw
import com.v4x1.tawba.widget.widgetCurrentPrayer
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetThemeTest {
    @Test
    fun countdownContainsOnlyHoursAndMinutes() {
        val from = Instant.parse("2026-12-23T12:00:00Z")
        assertEquals("1:56", formatCountdown(from, from.plusSeconds(3600 + 56 * 60 + 10)))
        assertEquals("0:45", formatCountdown(from, from.plusSeconds(45 * 60 + 59)))
        assertEquals("0:00", formatCountdown(from, from.minusSeconds(1)))
    }

    @Test
    fun redrawIncludesTheNextMinuteBoundary() {
        val now = Instant.parse("2026-12-23T12:00:30Z")
        val nextPrayer = Instant.parse("2026-12-23T13:00:00Z")
        assertEquals(Instant.parse("2026-12-23T12:01:00Z"), nextRedraw(now, nextPrayer))
    }

    @Test
    fun sunriseUsesFajrForWidgetColours() {
        val date = LocalDate.of(2026, 12, 23)
        val start = Instant.parse("2026-12-23T00:00:00Z")
        val times = Prayer.entries.associateWith { start.plusSeconds(it.ordinal * 3600L) }
        val day = DayTimes(date, times)
        val moment = Schedule.momentAt(start.plusSeconds(3601), day, day)
        assertEquals(Prayer.SUNRISE, moment.current)
        assertEquals(Prayer.FAJR, widgetCurrentPrayer(moment))
    }
}
