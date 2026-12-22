package com.v4x1.tawba.domain

import java.text.Normalizer

private val Marks = Regex("[\\p{Mn}\\u0640]")

/**
 * Makes text comparable for search: ignores case, accents, Arabic harakat and the usual
 * spelling variants of alif, ta marbuta and alif maqsura.
 */
fun String.searchKey(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(Marks, "")
        .lowercase()
        .replace('ٱ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .trim()
