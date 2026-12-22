package com.v4x1.tawba.data

import android.content.Context
import com.v4x1.tawba.domain.IslamicEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray

@Singleton
class EventRepository @Inject constructor(@ApplicationContext private val context: Context) {
    /** A broken file or entry is skipped rather than crashing the app. */
    val events: List<IslamicEvent> by lazy {
        runCatching {
            val array = JSONArray(context.assets.open("events.json").bufferedReader().use { it.readText() })
            (0 until array.length()).mapNotNull { index ->
                runCatching {
                    val item = array.getJSONObject(index)
                    val day = item.getInt("day")
                    IslamicEvent(item.getString("id"), item.getInt("month"), day, item.optInt("lastDay", day))
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }
}
