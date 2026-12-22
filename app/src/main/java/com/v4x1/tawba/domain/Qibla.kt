package com.v4x1.tawba.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object Qibla {
    private const val KAABA_LATITUDE = 21.4225
    private const val KAABA_LONGITUDE = 39.8262

    /** Great-circle bearing to the Kaaba, in degrees clockwise from true north (0 until 360). */
    fun bearing(latitude: Double, longitude: Double): Double {
        val from = Math.toRadians(latitude)
        val to = Math.toRadians(KAABA_LATITUDE)
        val delta = Math.toRadians(KAABA_LONGITUDE - longitude)
        val y = sin(delta) * cos(to)
        val x = cos(from) * sin(to) - sin(from) * cos(to) * cos(delta)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** The shortest turn from [from] to [to], between -180 and 180 degrees. */
    fun turn(from: Double, to: Double): Double = ((to - from) % 360 + 540) % 360 - 180
}
