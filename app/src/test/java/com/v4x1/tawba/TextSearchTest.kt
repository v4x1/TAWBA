package com.v4x1.tawba

import com.v4x1.tawba.domain.containsWords
import com.v4x1.tawba.domain.searchKey
import com.v4x1.tawba.domain.searchWords
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSearchTest {
    private val key = "الاهتزاز Vibration Vibration الإشعارات Notifications Format de l’heure".searchKey()

    private fun finds(query: String) = containsWords(key, searchWords(query))

    @Test
    fun anyOfTheLanguagesWillDo() {
        assertTrue(finds("vibr"))
        assertTrue(finds("اهتزاز"))
        assertTrue(finds("الإهتزاز"))
        assertTrue(finds("اشعارات"))
        assertTrue(finds("l'heure"))
        assertTrue(finds("HEURE format"))
    }

    @Test
    fun everyWordTypedMustBeThere() {
        assertFalse(finds("vibration ramadan"))
        assertFalse(finds("   "))
    }
}
