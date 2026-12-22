package com.v4x1.tawba.data

import android.content.Context
import com.v4x1.tawba.domain.Dhikr
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** The texts come only from assets/adhkar.json and from the user; the app never writes any itself. */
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

    private fun read(item: JSONObject): Dhikr {
        val translations = when (val value = item.opt("translation")) {
            is JSONObject -> value.keys().asSequence().associateWith { value.getString(it) }
            is String -> mapOf("" to value)
            else -> emptyMap()
        }
        return Dhikr(
            id = item.get("id").toString(),
            category = item.getString("category").trim().lowercase().replace(' ', '_').replace('-', '_'),
            arabic = item.getString("arabic"),
            translations = translations,
            repeat = item.optInt("repeat", 1).coerceAtLeast(1),
            source = item.optString("source"),
        )
    }

    fun builtIn(): List<Dhikr> = bundled

    val own = dao.own().map { list ->
        list.map {
            Dhikr(
                id = "own-${it.id}",
                category = MINE,
                arabic = it.arabic,
                translations = if (it.translation.isEmpty()) emptyMap() else mapOf("" to it.translation),
                repeat = it.repeatCount,
                source = it.source,
                ownId = it.id,
            )
        }
    }

    val favourites = dao.favourites().map { it.toSet() }

    suspend fun save(ownId: Long?, arabic: String, translation: String, repeat: Int, source: String) {
        dao.save(UserDhikrEntity(ownId ?: 0, arabic, translation, repeat.coerceIn(1, 1000), source))
    }

    suspend fun delete(dhikr: Dhikr) {
        val id = dhikr.ownId ?: return
        dao.removeFavourite(dhikr.id)
        dao.deleteOwn(id)
    }

    suspend fun setFavourite(id: String, favourite: Boolean) {
        if (favourite) dao.addFavourite(FavouriteEntity(id)) else dao.removeFavourite(id)
    }

    companion object {
        const val MINE = "mine"
        const val FAVOURITES = "favourites"
    }
}
