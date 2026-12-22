package com.v4x1.tawba.domain

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate

object PrayerCalculator {

    /**
     * Prayer times of [date] at [place], or null where they cannot be computed
     * (for example when the sun does not set near the poles).
     */
    fun calculate(place: Place, date: LocalDate, settings: CalculationSettings): DayTimes? = runCatching {
        val times = PrayerTimes(
            Coordinates(place.latitude, place.longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            parameters(date, settings),
        )
        DayTimes(
            date,
            mapOf(
                Prayer.FAJR to Instant.ofEpochMilli(times.fajr.toEpochMilliseconds()),
                Prayer.SUNRISE to Instant.ofEpochMilli(times.sunrise.toEpochMilliseconds()),
                Prayer.DHUHR to Instant.ofEpochMilli(times.dhuhr.toEpochMilliseconds()),
                Prayer.ASR to Instant.ofEpochMilli(times.asr.toEpochMilliseconds()),
                Prayer.MAGHRIB to Instant.ofEpochMilli(times.maghrib.toEpochMilliseconds()),
                Prayer.ISHA to Instant.ofEpochMilli(times.isha.toEpochMilliseconds()),
            ),
        )
    }.getOrNull()

    private fun parameters(date: LocalDate, settings: CalculationSettings): CalculationParameters {
        val base = when (settings.method) {
            Method.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            Method.UMM_AL_QURA -> {
                val parameters = CalculationMethod.UMM_AL_QURA.parameters
                if (Hijri.of(date).month == Hijri.RAMADAN) parameters.copy(ishaInterval = 120) else parameters
            }
            Method.CUSTOM -> CalculationParameters(fajrAngle = settings.customFajr, ishaAngle = settings.customIsha)
            else -> CalculationParameters(fajrAngle = settings.method.fajr, ishaAngle = settings.method.isha)
        }
        fun minutes(prayer: Prayer) = settings.adjustments[prayer] ?: 0
        return base.copy(
            madhab = if (settings.hanafiAsr) Madhab.HANAFI else Madhab.SHAFI,
            highLatitudeRule = when (settings.highLatitude) {
                HighLatitude.AUTOMATIC -> null
                HighLatitude.MIDDLE_OF_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
                HighLatitude.SEVENTH_OF_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
                HighLatitude.TWILIGHT_ANGLE -> HighLatitudeRule.TWILIGHT_ANGLE
            },
            prayerAdjustments = PrayerAdjustments(
                fajr = minutes(Prayer.FAJR),
                sunrise = minutes(Prayer.SUNRISE),
                dhuhr = minutes(Prayer.DHUHR) + settings.method.dhuhrOffset,
                asr = minutes(Prayer.ASR),
                maghrib = minutes(Prayer.MAGHRIB) + settings.method.maghribOffset,
                isha = minutes(Prayer.ISHA),
            ),
        )
    }
}
