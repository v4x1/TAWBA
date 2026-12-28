package com.v4x1.tawba.data

import android.content.Context
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.searchKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.cos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private class City(val place: Place, private val names: List<String>) {
    /** Prepared on the first search only: finding the nearest city needs no names. */
    val keys: List<String> by lazy { names.map { it.searchKey() } }
}

/**
 * The bundled city list, built from GeoNames cities15000 (https://www.geonames.org, CC BY 4.0).
 * Columns: name, Arabic names, country, latitude, longitude, time zone, population.
 * Rows are sorted by population, largest first.
 */
@Singleton
class CityRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val lock = Mutex()
    private var cache: List<City>? = null

    private suspend fun cities(): List<City> = lock.withLock {
        cache ?: withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("cities.tsv").bufferedReader().useLines { lines ->
                    lines.mapNotNull(::parse).toList()
                }
            }.getOrDefault(emptyList())
        }.also { cache = it }
    }

    private fun parse(line: String): City? {
        val f = line.split('\t')
        if (f.size < 6) return null
        val arabic = f[1].split(';').filter { it.isNotBlank() }
        val place = Place(
            name = f[0],
            nameAr = arabic.firstOrNull().orEmpty(),
            country = f[2],
            latitude = f[3].toDoubleOrNull() ?: return null,
            longitude = f[4].toDoubleOrNull() ?: return null,
            zoneId = f[5],
        )
        return City(place, listOf(f[0]) + arabic)
    }

    /** Cities whose Latin or Arabic name starts with, then contains, [query]. */
    suspend fun search(query: String, limit: Int = 40): List<Place> {
        val key = query.searchKey()
        if (key.length < 2) return emptyList()
        val all = cities()
        return withContext(Dispatchers.Default) {
            val starts = all.filter { city -> city.keys.any { it.startsWith(key) } }
            val contains = if (starts.size >= limit) {
                emptyList()
            } else {
                all.filter { city -> city.keys.none { it.startsWith(key) } && city.keys.any { key in it } }
            }
            (starts + contains).take(limit).map { it.place }
        }
    }

    /**
     * The largest city that keeps the same time as [zone], a likely home before the phone has said
     * where it is. Null for zones named after no city in the list.
     */
    suspend fun guess(zone: ZoneId): Place? = cities().firstOrNull { it.place.zoneId == zone.id }?.place

    /** The place for a GPS position: named after the nearest city, in the phone's time zone. */
    suspend fun placeAt(latitude: Double, longitude: Double, zone: ZoneId): Place? {
        val all = cities()
        val nearest = withContext(Dispatchers.Default) {
            val shrink = cos(Math.toRadians(latitude))
            all.minByOrNull { city ->
                val dLat = city.place.latitude - latitude
                var dLng = city.place.longitude - longitude
                if (dLng > 180) dLng -= 360 else if (dLng < -180) dLng += 360
                dLat * dLat + dLng * dLng * shrink * shrink
            }
        } ?: return null
        return nearest.place.copy(latitude = latitude, longitude = longitude, zoneId = zone.id, fromGps = true)
    }
}
