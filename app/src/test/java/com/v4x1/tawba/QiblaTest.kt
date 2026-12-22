package com.v4x1.tawba

import com.v4x1.tawba.domain.Qibla
import org.junit.Assert.assertEquals
import org.junit.Test

class QiblaTest {
    @Test
    fun knownBearings() {
        assertEquals(112.6, Qibla.bearing(36.8190, 10.1658), 1.0) // Tunis
        assertEquals(119.0, Qibla.bearing(51.5074, -0.1278), 1.0) // London
        assertEquals(58.5, Qibla.bearing(40.7128, -74.0060), 1.0) // New York
        assertEquals(295.2, Qibla.bearing(-6.2088, 106.8456), 1.0) // Jakarta
    }

    @Test
    fun turnsTakeTheShortWay() {
        assertEquals(20.0, Qibla.turn(350.0, 10.0), 0.001)
        assertEquals(-20.0, Qibla.turn(10.0, 350.0), 0.001)
        assertEquals(20.0, Qibla.turn(-370.0, 10.0), 0.001)
    }
}
