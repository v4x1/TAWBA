package com.v4x1.tawba.domain

import java.time.Instant
import java.time.LocalTime

/** One dhikr from assets/adhkar.json. */
data class Dhikr(
    val id: String,
    val category: String,
    val arabic: String,
    /** The meaning by language code; the empty key is used for a text without a language. */
    val translations: Map<String, String>,
    val repeat: Int,
    /** Where it is written, by language code. */
    val sources: Map<String, String>,
    /** What it is or when it is said, by language code; many have none. */
    val titles: Map<String, String> = emptyMap(),
) {
    /** Empty where there is no meaning in this language: another language would not help. */
    fun translation(language: String): String = translations[language] ?: translations[""] ?: ""

    fun source(language: String): String = sources[language] ?: sources[""] ?: sources["en"] ?: ""

    fun title(language: String): String = titles[language] ?: titles[""] ?: ""
}

enum class Suggestion(val category: String) { MORNING("morning"), EVENING("evening"), SLEEP("sleep") }

object Adhkar {
    /** Morning after Fajr, evening after Asr, sleep after Isha. */
    fun suggest(now: Instant, today: DayTimes): Suggestion = when {
        now < today.at(Prayer.FAJR) -> Suggestion.SLEEP
        now < today.at(Prayer.ASR) -> Suggestion.MORNING
        now < today.at(Prayer.ISHA) -> Suggestion.EVENING
        else -> Suggestion.SLEEP
    }

    /** Used when no place is chosen yet, so the prayer times are unknown. */
    fun suggest(time: LocalTime): Suggestion = when (time.hour) {
        in 4..14 -> Suggestion.MORNING
        in 15..19 -> Suggestion.EVENING
        else -> Suggestion.SLEEP
    }

    /** Matches the Arabic text, a title or a translation, ignoring harakat and accents. */
    fun search(all: List<Dhikr>, query: String): List<Dhikr> {
        val key = query.searchKey()
        if (key.isEmpty()) return emptyList()
        return all.filter { dhikr ->
            dhikr.arabic.searchKey().contains(key) ||
                (dhikr.titles.values + dhikr.translations.values).any { it.searchKey().contains(key) }
        }
    }
}
