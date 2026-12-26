package com.v4x1.tawba.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class Alert { ADHAN, BEEP, SILENT, OFF }

data class ReminderSettings(
    val enabled: Boolean = true,
    val alerts: Map<Prayer, Alert> = Prayer.entries.associateWith { defaultAlert(it) },
    val eventsDayBefore: Boolean = true,
    val eventsOnTheDay: Boolean = true,
    val eventTime: LocalTime = LocalTime.of(20, 0),
    val jumuah: Boolean = true,
    val morningAdhkar: Boolean = false,
    val eveningAdhkar: Boolean = false,
    val mondayThursday: Boolean = false,
    val shawwalSix: Boolean = false,
) {
    fun alert(prayer: Prayer): Alert = alerts[prayer] ?: defaultAlert(prayer)

    companion object {
        /** Sunrise is not a prayer: no alert unless asked, and never an adhan. */
        fun defaultAlert(prayer: Prayer) = if (prayer == Prayer.SUNRISE) Alert.OFF else Alert.ADHAN
    }
}

/** How long before Dhuhr the Friday reminder comes. */
const val JUMUAH_LEAD_SECONDS = 3600L

enum class ReminderKind {
    PRAYER, EVENT_TOMORROW, EVENT_TODAY, JUMUAH, MORNING_ADHKAR, EVENING_ADHKAR, FAST_TOMORROW,
    SHAWWAL_SIX, ZAKAT_AL_FITR, TAKBIR,
}

data class PlannedAlarm(
    val at: Instant,
    val kind: ReminderKind,
    val date: LocalDate,
    val prayer: Prayer? = null,
    val eventId: String? = null,
) {
    /** The same reminder always gets the same key, so rescheduling never duplicates it. */
    val key: String get() = listOfNotNull(kind.name, date.toString(), prayer?.name, eventId).joinToString("|")
}

object AlarmPlanner {
    private val MorningOfEvent: LocalTime = LocalTime.of(8, 0)

    /** Every reminder after [now] for today and the following [days] - 1 days, earliest first. */
    fun plan(
        now: Instant,
        place: Place,
        zone: ZoneId,
        calculation: CalculationSettings,
        reminders: ReminderSettings,
        events: List<IslamicEvent>,
        hijriAdjustment: Int,
        days: Int = 4,
    ): List<PlannedAlarm> {
        if (!reminders.enabled) return emptyList()
        val first = now.atZone(zone).toLocalDate()
        return (0 until days)
            .flatMap { offset ->
                val date = first.plusDays(offset.toLong())
                val times = PrayerCalculator.calculate(place, date, calculation)
                forDay(date, times, zone, reminders, events, hijriAdjustment)
            }
            .filter { it.at.isAfter(now) }
            .sortedBy { it.at }
    }

    private fun forDay(
        date: LocalDate,
        times: DayTimes?,
        zone: ZoneId,
        reminders: ReminderSettings,
        events: List<IslamicEvent>,
        hijriAdjustment: Int,
    ): List<PlannedAlarm> = buildList {
        fun at(time: LocalTime) = date.atTime(time).atZone(zone).toInstant()

        if (times != null) {
            Prayer.entries
                .filter { reminders.alert(it) != Alert.OFF }
                .forEach { add(PlannedAlarm(times.at(it), ReminderKind.PRAYER, date, prayer = it)) }
            if (reminders.jumuah && date.dayOfWeek == DayOfWeek.FRIDAY) {
                add(PlannedAlarm(times.at(Prayer.DHUHR).minusSeconds(JUMUAH_LEAD_SECONDS), ReminderKind.JUMUAH, date))
            }
            if (reminders.morningAdhkar) {
                add(PlannedAlarm(times.at(Prayer.FAJR).plusSeconds(1800), ReminderKind.MORNING_ADHKAR, date))
            }
            if (reminders.eveningAdhkar) {
                add(PlannedAlarm(times.at(Prayer.ASR).plusSeconds(1800), ReminderKind.EVENING_ADHKAR, date))
            }
        }

        val tomorrow = date.plusDays(1)
        if (reminders.eventsDayBefore) {
            Events.startingOn(tomorrow, events, hijriAdjustment).forEach {
                add(PlannedAlarm(at(reminders.eventTime), ReminderKind.EVENT_TOMORROW, date, eventId = it.id))
            }
        }
        if (reminders.eventsOnTheDay) {
            Events.startingOn(date, events, hijriAdjustment).forEach {
                add(PlannedAlarm(at(MorningOfEvent), ReminderKind.EVENT_TODAY, date, eventId = it.id))
            }
        }

        if (reminders.eventsOnTheDay) {
            val hijri = Hijri.of(date, hijriAdjustment)
            val next = Hijri.of(tomorrow, hijriAdjustment)
            // The last two days of Ramadan, whether the month has 29 or 30 days.
            val dayAfter = Hijri.of(date.plusDays(2), hijriAdjustment)
            if (hijri.month == Hijri.RAMADAN && (next.month == 10 || dayAfter.month == 10)) {
                add(PlannedAlarm(at(reminders.eventTime.plusMinutes(30)), ReminderKind.ZAKAT_AL_FITR, date))
            }
            if (hijri.month == 12 && hijri.day == 10 && times != null) {
                add(PlannedAlarm(times.at(Prayer.DHUHR).plusSeconds(900), ReminderKind.TAKBIR, date))
            }
        }

        if (reminders.mondayThursday && Events.isVoluntaryFastDay(tomorrow, hijriAdjustment)) {
            add(PlannedAlarm(at(reminders.eventTime), ReminderKind.FAST_TOMORROW, date))
        }
        if (reminders.shawwalSix) {
            val hijri = Hijri.of(date, hijriAdjustment)
            // Sent on the day of Eid evening: the six days may start from the 2nd of Shawwal.
            if (hijri.month == 10 && hijri.day == 1) {
                add(PlannedAlarm(at(reminders.eventTime), ReminderKind.SHAWWAL_SIX, date))
            }
        }
    }
}
