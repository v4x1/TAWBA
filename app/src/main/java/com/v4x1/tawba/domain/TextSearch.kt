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

private val Between = Regex("[\\s'’\\-]+")

/** The words typed into a search box, ready to look for. */
fun searchWords(query: String): List<String> = query.searchKey().split(Between).filter { it.isNotEmpty() }

/**
 * Whether [key], itself a search key, holds every one of [words]. An Arabic article typed before a
 * word may be missing there.
 */
fun containsWords(key: String, words: List<String>): Boolean = words.isNotEmpty() && words.all { word ->
    word in key || word.length > 3 && word.startsWith("ال") && word.substring(2) in key
}
