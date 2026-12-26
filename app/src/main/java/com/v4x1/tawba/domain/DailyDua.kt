package com.v4x1.tawba.domain

import java.util.Random

/**
 * Which of [count] duas to show: a new one every day, and the next one for every tap. All of them
 * come round, in a mixed but fixed order, before one is shown again.
 */
object DailyDua {
    fun index(count: Int, epochDay: Long, taps: Int): Int {
        require(count > 0)
        val order = (0 until count).toMutableList()
        order.shuffle(Random(SEED))
        return order[Math.floorMod(epochDay + taps, count.toLong()).toInt()]
    }

    private const val SEED = 1445L
}
