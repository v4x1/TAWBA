package com.v4x1.tawba.data

import android.content.Context
import com.v4x1.tawba.domain.Dhikr
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** The texts come only from assets/adhkar.json; the app never writes any itself. */
@Singleton
class AdhkarRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: AdhkarDao,
) {
    /** A broken entry is skipped rather than crashing the app. */
    private val bundled: List<Dhikr> by lazy {
        runCatching {
            val array = JSONArray(context.assets.open("adhkar.json").bufferedReader().use { it.readText() })
            (0 until array.length()).mapNotNull { index ->
                runCatching { read(array.getJSONObject(index)) }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    private fun read(item: JSONObject) = Dhikr(
        id = item.get("id").toString(),
        category = item.getString("category").trim().lowercase().replace(' ', '_').replace('-', '_'),
        arabic = item.getString("arabic"),
        translations = byLanguage(item.opt("translation")),
        repeat = item.optInt("repeat", 1).coerceAtLeast(1),
        sources = byLanguage(item.opt("source")),
        titles = byLanguage(item.opt("title")),
    )

    /** A text by language code; a plain string is kept under the empty code. */
    private fun byLanguage(value: Any?): Map<String, String> = when (value) {
        is JSONObject -> value.keys().asSequence().associateWith { value.getString(it) }
        is String -> mapOf("" to value)
        else -> emptyMap()
    }

    fun builtIn(): List<Dhikr> = bundled

    val favourites = dao.favourites().map { it.toSet() }

    suspend fun setFavourite(id: String, favourite: Boolean) {
        if (favourite) dao.addFavourite(FavouriteEntity(id)) else dao.removeFavourite(id)
    }

    companion object {
        const val FAVOURITES = "favourites"
    }
}
