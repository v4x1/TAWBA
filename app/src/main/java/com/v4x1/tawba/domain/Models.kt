package com.v4x1.tawba.domain

import java.time.Instant
import java.time.LocalDate

/** The rows of the prayer list. Sunrise is shown but is not a prayer and never has an adhan. */
enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

data class Place(
    val id: Long = 0,
    val name: String,
    val nameAr: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
    val fromGps: Boolean = false,
)

enum class Method(
    val fajr: Double,
    val isha: Double,
    /** Minutes the official timetable adds to the astronomical time. */
    val dhuhrOffset: Int = 0,
    val maghribOffset: Int = 0,
) {
    TUNISIA(18.0, 18.0, dhuhrOffset = 7, maghribOffset = 3),
    ALGERIA(18.0, 17.0),
    MOROCCO(19.0, 17.0),
    EGYPT(19.5, 17.5),
    /** Isha is 90 minutes after Maghrib, 120 in Ramadan. */
    UMM_AL_QURA(18.5, 0.0),
    MUSLIM_WORLD_LEAGUE(18.0, 17.0),
    CUSTOM(18.0, 18.0),
    ;

    companion object {
        fun suggestedFor(country: String): Method = when (country.uppercase()) {
            "TN" -> TUNISIA
            "DZ" -> ALGERIA
            "MA" -> MOROCCO
            "EG" -> EGYPT
            "SA" -> UMM_AL_QURA
            else -> MUSLIM_WORLD_LEAGUE
        }
    }
}

enum class HighLatitude { AUTOMATIC, MIDDLE_OF_NIGHT, SEVENTH_OF_NIGHT, TWILIGHT_ANGLE }

data class CalculationSettings(
    val method: Method = Method.TUNISIA,
    val customFajr: Double = 18.0,
    val customIsha: Double = 18.0,
    val hanafiAsr: Boolean = false,
    val highLatitude: HighLatitude = HighLatitude.AUTOMATIC,
    val adjustments: Map<Prayer, Int> = emptyMap(),
)

data class DayTimes(val date: LocalDate, val times: Map<Prayer, Instant>) {
    fun at(prayer: Prayer): Instant = times.getValue(prayer)
}
