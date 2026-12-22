package com.v4x1.tawba.domain

/** The times of the year when the app changes its colours and art. */
enum class Season {
    NONE, RAMADAN, EID_FITR, EID_ADHA;

    companion object {
        fun of(hijri: HijriDay): Season = when {
            hijri.month == Hijri.RAMADAN -> RAMADAN
            hijri.month == 10 && hijri.day in 1..3 -> EID_FITR
            hijri.month == 12 && hijri.day in 10..13 -> EID_ADHA
            else -> NONE
        }
    }
}
