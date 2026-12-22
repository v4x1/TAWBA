package com.v4x1.tawba.domain

import java.time.Instant

/** What the home screen shows at a given moment. */
data class Moment(
    /** The row whose time has started most recently. */
    val current: Prayer,
    /** The next prayer. Sunrise is skipped because it is not a prayer. */
    val next: Prayer,
    val nextAt: Instant,
)

object Schedule {
    fun momentAt(now: Instant, today: DayTimes, tomorrow: DayTimes): Moment {
        // Before Fajr, the night prayer of the previous day is still the current one.
        val current = Prayer.entries.lastOrNull { !today.at(it).isAfter(now) } ?: Prayer.ISHA
        val upcoming = Prayer.entries
            .filter { it != Prayer.SUNRISE }
            .firstOrNull { today.at(it).isAfter(now) }
        return if (upcoming != null) {
            Moment(current, upcoming, today.at(upcoming))
        } else {
            Moment(current, Prayer.FAJR, tomorrow.at(Prayer.FAJR))
        }
    }
}
