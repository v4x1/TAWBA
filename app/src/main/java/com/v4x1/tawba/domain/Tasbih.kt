package com.v4x1.tawba.domain

/** Every phrase is said 33 times; then the string moves on to the next one. */
object Tasbih {
    const val ROUND = 33

    /** The place of the chosen phrase in the list; the first one when nothing valid is chosen. */
    fun index(ids: List<String>, chosen: String): Int = ids.indexOf(chosen).coerceAtLeast(0)

    /** The phrase [steps] after the chosen one, going round at both ends. */
    fun step(ids: List<String>, chosen: String, steps: Int): String =
        if (ids.isEmpty()) chosen else ids[Math.floorMod(index(ids, chosen) + steps, ids.size)]
}
