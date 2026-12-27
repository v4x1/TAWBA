package com.v4x1.tawba.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray

data class Dua(
    val id: String,
    val arabic: String,
    /** Who the dua is from and where it is written down, in Arabic. */
    val source: String,
    val sourceEn: String = "",
    val sourceFr: String = "",
) {
    /** The source line in [language]; the dua itself is always the Arabic. */
    fun sourceIn(language: String): String = when (language) {
        "en" -> sourceEn
        "fr" -> sourceFr
        else -> ""
    }.ifEmpty { source }
}

/** The duas come only from assets/duas.json; the app never writes or completes any itself. */
@Singleton
class DuaRepository @Inject constructor(@ApplicationContext private val context: Context) {
    /** A broken file or entry is skipped rather than crashing the app. */
    val duas: List<Dua> by lazy {
        runCatching {
            val array = JSONArray(context.assets.open("duas.json").bufferedReader().use { it.readText() })
            (0 until array.length()).mapNotNull { index ->
                runCatching {
                    val item = array.getJSONObject(index)
                    Dua(
                        item.get("id").toString(),
                        item.getString("arabic"),
                        item.optString("source"),
                        item.optString("source_en"),
                        item.optString("source_fr"),
                    )
                }.getOrNull()?.takeIf { it.arabic.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }
}
