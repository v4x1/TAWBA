package com.v4x1.tawba

import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Period
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.Skies
import com.v4x1.tawba.domain.Sky
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSkyTest {
    private fun day(number: Int): DayTimes {
        val date = LocalDate.of(2026, 12, number)
        fun at(time: String) = Instant.parse("${date}T$time:00Z")
        return DayTimes(
            date,
            mapOf(
                Prayer.FAJR to at("06:00"), Prayer.SUNRISE to at("07:30"), Prayer.DHUHR to at("12:30"),
                Prayer.ASR to at("15:00"), Prayer.MAGHRIB to at("17:10"), Prayer.ISHA to at("18:40"),
            ),
        )
    }

    private fun periodAt(time: String) = Period.at(Instant.parse(time), day(23), day(24), day(25))

    @Test
    fun beforeFajrItIsStillLastNightsIsha() {
        val period = periodAt("2026-12-24T03:00:00Z")
        assertEquals(Prayer.ISHA, period.current)
        assertEquals(Prayer.FAJR, period.next)
        assertEquals(Instant.parse("2026-12-23T18:40:00Z"), period.startedAt)
        assertEquals(180, period.minutesLeft(Instant.parse("2026-12-24T03:00:00Z")))
    }

    @Test
    fun aStartedMinuteCountsAndTheWidgetChangesWhenItEnds() {
        val now = Instant.parse("2026-12-24T16:00:30Z")
        val period = periodAt(now.toString())
        assertEquals(Prayer.ASR, period.current)
        assertEquals(70, period.minutesLeft(now))
        assertEquals(Instant.parse("2026-12-24T16:01:00.100Z"), period.nextMinute(now))
        assertEquals(Instant.parse("2026-12-24T16:40:00.100Z"), period.nextColor(now))
        val blending = Instant.parse("2026-12-24T16:44:00Z")
        assertEquals(Instant.parse("2026-12-24T16:46:00.100Z"), period.nextColor(blending))
        assertEquals(Prayer.MAGHRIB, periodAt("2026-12-24T17:10:00Z").current)
        assertEquals(0.5f, periodAt("2026-12-24T16:05:00Z").progress(Instant.parse("2026-12-24T16:05:00Z")), 0.001f)
    }

    @Test
    fun restingColoursAreTheDesignedOnes() {
        assertEquals(Sky(0xFFE9A92A.toInt(), 0xFFFFE9A8.toInt(), Skies.DARK), Skies.at(Prayer.FAJR, Prayer.SUNRISE, 60))
        assertEquals(Sky(0xFF0C3A60.toInt(), 0xFF368EBF.toInt(), Skies.WHITE), Skies.at(Prayer.DHUHR, Prayer.ASR, 100))
        assertEquals(Sky(0xFF632607.toInt(), 0xFFC96A20.toInt(), Skies.WHITE), Skies.at(Prayer.ASR, Prayer.MAGHRIB, 31))
        assertEquals(Sky(0xFF3F1033.toInt(), 0xFFBC5368.toInt(), Skies.WHITE), Skies.at(Prayer.MAGHRIB, Prayer.ISHA, 80))
        assertEquals(Sky(0xFF050920.toInt(), 0xFF35529E.toInt(), Skies.WHITE), Skies.at(Prayer.ISHA, Prayer.FAJR, 400))
    }

    private val changes = listOf(
        Prayer.SUNRISE to Prayer.DHUHR, Prayer.DHUHR to Prayer.ASR, Prayer.ASR to Prayer.MAGHRIB,
        Prayer.MAGHRIB to Prayer.ISHA, Prayer.ISHA to Prayer.FAJR,
    )

    @Test
    fun textCanAlwaysBeRead() {
        changes.forEach { (current, next) ->
            for (minutes in 1L..40L) {
                val sky = Skies.at(current, next, minutes)
                assertTrue(Skies.contrast(sky.text, sky.top) >= Skies.CONTRAST)
                assertTrue(Skies.contrast(sky.text, sky.bottom) >= Skies.CONTRAST)
            }
        }
    }

    /** Also the last step into the next prayer is a small one. */
    @Test
    fun coloursNeverJump() {
        fun distance(a: Int, b: Int) =
            listOf(16, 8, 0).maxOf { abs((a shr it and 0xFF) - (b shr it and 0xFF)) }
        changes.forEach { (current, next) ->
            val after = Prayer.entries[(next.ordinal + 1) % Prayer.entries.size]
            val skies = (31L downTo 1L).map { Skies.at(current, next, it) } + Skies.at(next, after, 200)
            skies.zipWithNext().forEach { (a, b) ->
                // Where the text turns from dark to white the background has to move a little more.
                val limit = if (a.text == b.text) 35 else 45
                assertTrue("$current to $next: ${distance(a.top, b.top)}", distance(a.top, b.top) <= limit)
                assertTrue("$current to $next: ${distance(a.bottom, b.bottom)}", distance(a.bottom, b.bottom) <= limit)
            }
        }
    }
}
