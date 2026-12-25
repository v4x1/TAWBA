package com.v4x1.tawba.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray

data class Dua(val id: String, val arabic: String, val source: String)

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
                    Dua(item.get("id").toString(), item.getString("arabic"), item.optString("source"))
                }.getOrNull()?.takeIf { it.arabic.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }
}
