package com.v4x1.tawba.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray

/** [latin] is how the phrase sounds, written in Latin letters; it may be empty. */
data class TasbihDhikr(val id: String, val arabic: String, val latin: String)

/** The phrases come only from assets/tasbih.json, where each one names its source. */
@Singleton
class TasbihRepository @Inject constructor(@ApplicationContext private val context: Context) {
    val dhikr: List<TasbihDhikr> by lazy {
        runCatching {
            val array = JSONArray(context.assets.open("tasbih.json").bufferedReader().use { it.readText() })
            (0 until array.length()).mapNotNull { index ->
                runCatching {
                    val item = array.getJSONObject(index)
                    TasbihDhikr(item.getString("id"), item.getString("arabic"), item.optString("latin"))
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }
}
