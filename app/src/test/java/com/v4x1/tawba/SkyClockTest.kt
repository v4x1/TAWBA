package com.v4x1.tawba

import com.v4x1.tawba.domain.SkyClock
import com.v4x1.tawba.domain.skyTimes
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.CalculationSettings
import com.v4x1.tawba.domain.SkyHour
import com.v4x1.tawba.domain.SkyTimes
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyClockTest {
    private val times = SkyTimes(fajr = 360, sunrise = 450, asr = 900, maghrib = 1030, isha = 1120)

    @Test
    fun theSunCrossesTheSkyBetweenSunriseAndSunset() {
        assertEquals(0f, SkyClock.at(450f, times).travel, 0.001f)
        assertEquals(0.5f, SkyClock.at(740f, times).travel, 0.001f)
        assertEquals(1f, SkyClock.at(1030f, times).travel, 0.001f)
        assertTrue(SkyClock.at(740f, times).sunUp)
    }

    @Test
    fun theMoonTakesTheNight() {
        val midnight = SkyClock.at(0f, times)
        assertFalse(midnight.sunUp)
        assertEquals(1f, midnight.stars, 0.001f)
        assertEquals(SkyHour.NIGHT, midnight.from)
        assertTrue(SkyClock.at(1200f, times).travel < midnight.travel)
        assertTrue(midnight.travel < SkyClock.at(300f, times).travel)
    }

    @Test
    fun theColoursFlowFromOneHourToTheNext() {
        val late = SkyClock.at(1000f, times)
        assertEquals(SkyHour.AFTERNOON, late.from)
        assertEquals(SkyHour.DUSK, late.to)
        assertTrue(late.blend > 0f && late.blend < 1f)
        assertEquals(SkyHour.DAY, SkyClock.at(700f, times).to)
    }

    @Test
    fun timesCloseTogetherOrAfterMidnightStayInOrder() {
        val north = SkyTimes(fajr = 120, sunrise = 180, asr = 1100, maghrib = 1380, isha = 20)
        for (minute in 0 until 1440 step 7) {
            val sky = SkyClock.at(minute.toFloat(), north)
            assertTrue(sky.blend in 0f..1f)
            assertTrue(sky.travel in 0f..1f)
        }
    }

    @Test
    fun theMoonWaxesToFullAndWanes() {
        // Full moon on 21 January 2000, new again on 5 February.
        assertEquals(0.5f, SkyClock.moonPhase(LocalDate.of(2000, 1, 21).toEpochDay() + 0.2), 0.04f)
        val phase = SkyClock.moonPhase(LocalDate.of(2000, 2, 5).toEpochDay() + 0.5)
        assertTrue(phase < 0.04f || phase > 0.96f)
    }

    /** At seven in the evening in Tunis the sun is still up in June, and long gone in December. */
    @Test
    fun theSkyFollowsTheSeason() {
        val zone = ZoneId.of("Africa/Tunis")
        val tunis = Place(
            name = "Tunis", nameAr = "تونس", country = "TN",
            latitude = 36.8190, longitude = 10.1658, zoneId = zone.id,
        )
        fun on(month: Int) = skyTimes(tunis, LocalDate.of(2027, month, 21), CalculationSettings(), zone)
        val summer = SkyClock.at(19 * 60f, on(6))
        val winter = SkyClock.at(19 * 60f, on(12))
        assertTrue(summer.sunUp)
        assertTrue(summer.stars < 0.1f)
        assertFalse(winter.sunUp)
        assertTrue(winter.stars > 0.5f)
        assertTrue(on(6).maghrib - on(12).maghrib > 120)
    }
}
