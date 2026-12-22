package com.v4x1.tawba

import com.v4x1.tawba.domain.CalculationSettings
import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Hijri
import com.v4x1.tawba.domain.Method
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.domain.Schedule
import com.v4x1.tawba.domain.searchKey
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerDomainTest {
    private val zone = ZoneId.of("Africa/Tunis")
    private val tunis = Place(
        name = "Tunis", nameAr = "تونس", country = "TN",
        latitude = 36.8190, longitude = 10.1658, zoneId = zone.id,
    )

    private fun times(date: LocalDate, settings: CalculationSettings = CalculationSettings()): DayTimes =
        PrayerCalculator.calculate(tunis, date, settings)!!

    private fun assertTimes(date: LocalDate, vararg expected: String) {
        val day = times(date)
        Prayer.entries.zip(expected).forEach { (prayer, text) ->
            val (hour, minute) = text.split(':').map(String::toInt)
            val wanted = ZonedDateTime.of(date.atTime(hour, minute), zone).toInstant()
            val difference = abs(Duration.between(wanted, day.at(prayer)).toMinutes())
            assertTrue("$prayer on $date is ${day.at(prayer).atZone(zone)}, expected $text", difference <= 1)
        }
    }

    // Reference values from the Adhan JavaScript library (18° / 18°), by the same authors.
    // Still to be compared with the official Tunisian timetable.
    @Test
    fun tunisWinter() = assertTimes(LocalDate.of(2026, 12, 21), "05:55", "07:28", "12:17", "14:49", "17:07", "18:40")

    @Test
    fun tunisSummer() = assertTimes(LocalDate.of(2026, 6, 21), "03:08", "05:01", "12:21", "16:13", "19:42", "21:34")

    @Test
    fun minuteAdjustmentsMoveOnlyThatPrayer() {
        val date = LocalDate.of(2026, 12, 21)
        val adjusted = times(date, CalculationSettings(adjustments = mapOf(Prayer.MAGHRIB to 3)))
        assertEquals(times(date).at(Prayer.MAGHRIB).plusSeconds(180), adjusted.at(Prayer.MAGHRIB))
        assertEquals(times(date).at(Prayer.ASR), adjusted.at(Prayer.ASR))
    }

    @Test
    fun hanafiAsrIsLater() {
        val date = LocalDate.of(2026, 12, 21)
        val hanafi = times(date, CalculationSettings(hanafiAsr = true))
        assertTrue(hanafi.at(Prayer.ASR).isAfter(times(date).at(Prayer.ASR)))
    }

    @Test
    fun momentBeforeFajrAndAfterIsha() {
        val today = times(LocalDate.of(2026, 12, 21))
        val tomorrow = times(LocalDate.of(2026, 12, 22))

        val early = Schedule.momentAt(today.at(Prayer.FAJR).minusSeconds(60), today, tomorrow)
        assertEquals(Prayer.ISHA, early.current)
        assertEquals(Prayer.FAJR, early.next)

        val late = Schedule.momentAt(today.at(Prayer.ISHA), today, tomorrow)
        assertEquals(Prayer.ISHA, late.current)
        assertEquals(tomorrow.at(Prayer.FAJR), late.nextAt)
    }

    @Test
    fun sunriseIsNeverTheNextPrayer() {
        val today = times(LocalDate.of(2026, 12, 21))
        val moment = Schedule.momentAt(today.at(Prayer.FAJR), today, today)
        assertEquals(Prayer.FAJR, moment.current)
        assertEquals(Prayer.DHUHR, moment.next)
    }

    @Test
    fun methodFollowsCountry() {
        assertEquals(Method.TUNISIA, Method.suggestedFor("TN"))
        assertEquals(Method.UMM_AL_QURA, Method.suggestedFor("SA"))
        assertEquals(Method.MUSLIM_WORLD_LEAGUE, Method.suggestedFor("FR"))
    }

    @Test
    fun hijriAdjustmentShiftsTheDate() {
        val date = LocalDate.of(2026, 12, 21)
        assertEquals(Hijri.of(date.plusDays(1)), Hijri.of(date, adjustment = 1))
        assertEquals(1448, Hijri.of(date).year)
    }

    @Test
    fun searchIgnoresHarakatAndAccents() {
        assertEquals("سليانه".searchKey(), "سُلَيَّانَة".searchKey())
        assertEquals("gabes", "Gabès".searchKey())
    }
}
