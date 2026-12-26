package com.v4x1.tawba

import com.v4x1.tawba.domain.DailyDua
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DailyDuaTest {
    @Test
    fun everyDuaComesRoundBeforeOneRepeats() {
        assertEquals((0 until 100).toSet(), (0 until 100L).map { DailyDua.index(100, 20_000 + it, 0) }.toSet())
    }

    @Test
    fun aNewDayShowsAnotherDuaWhetherOrNotItWasTapped() {
        for (taps in 0..5) {
            assertNotEquals(DailyDua.index(100, 20_000, taps), DailyDua.index(100, 20_001, taps))
        }
    }

    @Test
    fun aTapShowsAnotherDua() {
        assertNotEquals(DailyDua.index(3, 20_000, 0), DailyDua.index(3, 20_000, 1))
    }
}
