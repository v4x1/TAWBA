package com.v4x1.tawba.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import com.v4x1.tawba.domain.Place
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameAr: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
    val fromGps: Boolean,
) {
    fun toPlace() = Place(id, name, nameAr, country, latitude, longitude, zoneId, fromGps)
}

fun Place.toEntity() = PlaceEntity(id, name, nameAr, country, latitude, longitude, zoneId, fromGps)

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY fromGps DESC, name")
    fun all(): Flow<List<PlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(place: PlaceEntity): Long

    @Query("SELECT id FROM places WHERE name = :name AND country = :country AND fromGps = 0 LIMIT 1")
    suspend fun findCity(name: String, country: String): Long?

    @Query("DELETE FROM places WHERE fromGps = 1")
    suspend fun deleteGps()

    @Query("DELETE FROM places WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM places")
    suspend fun clear()
}

@Database(entities = [PlaceEntity::class], version = 1, exportSchema = false)
abstract class TawbaDatabase : RoomDatabase() {
    abstract fun places(): PlaceDao
}
