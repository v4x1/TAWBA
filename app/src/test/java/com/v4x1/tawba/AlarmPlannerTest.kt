package com.v4x1.tawba

import com.v4x1.tawba.domain.AlarmPlanner
import com.v4x1.tawba.domain.Alert
import com.v4x1.tawba.domain.CalculationSettings
import com.v4x1.tawba.domain.Events
import com.v4x1.tawba.domain.Hijri
import com.v4x1.tawba.domain.IslamicEvent
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.ReminderKind
import com.v4x1.tawba.domain.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPlannerTest {
    private val zone = ZoneId.of("Africa/Tunis")
    private val tunis = Place(
        name = "Tunis", nameAr = "تونس", country = "TN",
        latitude = 36.8190, longitude = 10.1658, zoneId = zone.id,
    )
    private val events = listOf(IslamicEvent("eid_fitr", 10, 1), IslamicEvent("eid_adha", 12, 10))

    private fun plan(date: LocalDate, reminders: ReminderSettings = ReminderSettings()) = AlarmPlanner.plan(
        now = date.atStartOfDay(zone).toInstant(),
        place = tunis,
        zone = zone,
        calculation = CalculationSettings(),
        reminders = reminders,
        events = events,
        hijriAdjustment = 0,
    )

    /** The first Gregorian date from 2027 on that falls on the given Hijri day. */
    private fun dateOf(month: Int, day: Int): LocalDate =
        generateSequence(LocalDate.of(2027, 1, 1)) { it.plusDays(1) }
            .first { Hijri.of(it).month == month && Hijri.of(it).day == day }

    @Test
    fun fourDaysOfPrayersWithoutDuplicates() {
        val alarms = plan(LocalDate.of(2026, 12, 21))
        assertEquals(20, alarms.count { it.kind == ReminderKind.PRAYER })
        assertEquals(alarms.size, alarms.map { it.key }.distinct().size)
        assertEquals(alarms.sortedBy { it.at }, alarms)
    }

    @Test
    fun masterSwitchRemovesEverything() {
        assertTrue(plan(LocalDate.of(2026, 12, 21), ReminderSettings(enabled = false)).isEmpty())
    }

    @Test
    fun aPrayerSetToOffHasNoAlarm() {
        val alerts = Prayer.entries.associateWith { if (it == Prayer.FAJR) Alert.OFF else Alert.BEEP }
        val alarms = plan(LocalDate.of(2026, 12, 21), ReminderSettings(alerts = alerts))
        assertFalse(alarms.any { it.prayer == Prayer.FAJR })
        assertTrue(alarms.any { it.prayer == Prayer.SUNRISE })
    }

    @Test
    fun eidIsAnnouncedTheDayBeforeAndOnTheDay() {
        val eid = dateOf(10, 1)
        val alarms = plan(eid.minusDays(1))
        assertTrue(alarms.any { it.kind == ReminderKind.EVENT_TOMORROW && it.date == eid.minusDays(1) })
        assertTrue(alarms.any { it.kind == ReminderKind.EVENT_TODAY && it.date == eid })
        assertTrue(alarms.any { it.kind == ReminderKind.ZAKAT_AL_FITR })
    }

    @Test
    fun fastingIsNeverSuggestedOnEidOrTashriq() {
        val adha = dateOf(12, 10)
        (0L..3L).forEach { assertFalse(Events.isVoluntaryFastDay(adha.plusDays(it), 0)) }
        assertFalse(Events.isVoluntaryFastDay(dateOf(10, 1), 0))
        val anyMonday = generateSequence(LocalDate.of(2026, 12, 21)) { it.plusDays(1) }
            .first { it.dayOfWeek == DayOfWeek.MONDAY }
        assertTrue(Events.isVoluntaryFastDay(anyMonday, 0))
    }

    @Test
    fun jumuahReminderOnlyOnFriday() {
        val alarms = plan(LocalDate.of(2026, 12, 21))
        assertTrue(alarms.filter { it.kind == ReminderKind.JUMUAH }.all { it.date.dayOfWeek == DayOfWeek.FRIDAY })
    }
}
