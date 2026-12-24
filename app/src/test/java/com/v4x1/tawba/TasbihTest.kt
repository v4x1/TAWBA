package com.v4x1.tawba

import com.v4x1.tawba.domain.Tasbih
import org.junit.Assert.assertEquals
import org.junit.Test

class TasbihTest {
    private val ids = listOf("a", "b", "c")

    @Test
    fun unknownChoiceStartsAtTheFirstPhrase() {
        assertEquals(0, Tasbih.index(ids, ""))
        assertEquals(2, Tasbih.index(ids, "c"))
    }

    @Test
    fun switchingGoesRoundAtBothEnds() {
        assertEquals("b", Tasbih.step(ids, "a", 1))
        assertEquals("a", Tasbih.step(ids, "c", 1))
        assertEquals("c", Tasbih.step(ids, "a", -1))
        assertEquals("b", Tasbih.step(ids, "", 1))
    }

    @Test
    fun emptyListKeepsTheChoice() {
        assertEquals("a", Tasbih.step(emptyList(), "a", 1))
    }
}
