package com.v4x1.tawba.data

import com.v4x1.tawba.domain.Method
import com.v4x1.tawba.domain.Place
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class PlaceRepository @Inject constructor(
    private val dao: PlaceDao,
    private val settings: SettingsRepository,
) {
    val saved: Flow<List<Place>> = dao.all().map { list -> list.map { it.toPlace() } }

    val active: Flow<Place?> = combine(saved, settings.settings) { places, current ->
        places.find { it.id == current.activePlaceId } ?: places.firstOrNull()
    }.distinctUntilChanged()

    /** Saves [place] (only one GPS position is kept) and makes it the active one. */
    suspend fun select(place: Place) {
        val id = when {
            place.id != 0L -> place.id
            place.fromGps -> {
                dao.deleteGps()
                dao.insert(place.toEntity())
            }
            else -> dao.findCity(place.name, place.country) ?: dao.insert(place.toEntity())
        }
        // The very first place decides the method. Later changes of country only suggest one.
        if (settings.settings.first().methodCountry == null) {
            settings.setMethod(Method.suggestedFor(place.country), place.country)
        }
        settings.setActivePlace(id)
    }

    suspend fun delete(place: Place) = dao.delete(place.id)
}
