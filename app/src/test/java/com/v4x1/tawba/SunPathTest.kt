package com.v4x1.tawba

import com.v4x1.tawba.domain.Period
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.SunPath
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SunPathTest {
    @Test
    fun theSunIsAboveTheHorizonFromSunriseToSunset() {
        assertEquals(SunPath.HORIZON, SunPath.y(SunPath.sunriseX), 0.1f)
        assertEquals(SunPath.HORIZON, SunPath.y(SunPath.xOf(Prayer.MAGHRIB)), 0.1f)
        assertTrue(SunPath.y(SunPath.xOf(Prayer.FAJR)) > SunPath.HORIZON)
        assertTrue(SunPath.y(SunPath.xOf(Prayer.DHUHR)) < SunPath.HORIZON)
        assertTrue(SunPath.y(SunPath.xOf(Prayer.ISHA)) > SunPath.HORIZON)
    }

    @Test
    fun theSunMovesBetweenTheTwoPointsOfThePeriod() {
        val period = Period(
            Prayer.DHUHR, Instant.parse("2026-12-24T12:00:00Z"),
            Prayer.ASR, Instant.parse("2026-12-24T14:00:00Z"),
        )
        val half = (SunPath.xOf(Prayer.DHUHR) + SunPath.xOf(Prayer.ASR)) / 2
        assertEquals(half, SunPath.sunX(Instant.parse("2026-12-24T13:00:00Z"), period), 0.01f)
    }

    @Test
    fun atNightTheSunIsAtTheEnds() {
        val night = Period(
            Prayer.ISHA, Instant.parse("2026-12-24T18:00:00Z"),
            Prayer.FAJR, Instant.parse("2026-12-25T06:00:00Z"),
        )
        assertTrue(SunPath.sunX(Instant.parse("2026-12-24T19:00:00Z"), night) > SunPath.xOf(Prayer.ISHA))
        assertTrue(SunPath.sunX(Instant.parse("2026-12-25T05:00:00Z"), night) < SunPath.xOf(Prayer.FAJR))
    }
}
