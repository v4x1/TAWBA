package com.v4x1.tawba.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

/** A dhikr the user wrote. It is kept apart from the ones that come with the app. */
@Entity(tableName = "user_adhkar")
data class UserDhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val arabic: String,
    val translation: String,
    val repeatCount: Int,
    val source: String,
)

@Entity(tableName = "favourites")
data class FavouriteEntity(@PrimaryKey val dhikrId: String)

@Dao
interface AdhkarDao {
    @Query("SELECT * FROM user_adhkar ORDER BY id")
    fun own(): Flow<List<UserDhikrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(dhikr: UserDhikrEntity): Long

    @Query("DELETE FROM user_adhkar WHERE id = :id")
    suspend fun deleteOwn(id: Long)

    @Query("SELECT dhikrId FROM favourites")
    fun favourites(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavourite(favourite: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE dhikrId = :id")
    suspend fun removeFavourite(id: String)
}

/** Version 2 added the user's own adhkar and favourites. */
val Migration1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `user_adhkar` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`arabic` TEXT NOT NULL, `translation` TEXT NOT NULL, `repeatCount` INTEGER NOT NULL, " +
                "`source` TEXT NOT NULL)",
        )
        db.execSQL("CREATE TABLE IF NOT EXISTS `favourites` (`dhikrId` TEXT NOT NULL, PRIMARY KEY(`dhikrId`))")
    }
}

@Database(
    entities = [PlaceEntity::class, UserDhikrEntity::class, FavouriteEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class TawbaDatabase : RoomDatabase() {
    abstract fun places(): PlaceDao

    abstract fun adhkar(): AdhkarDao
}
