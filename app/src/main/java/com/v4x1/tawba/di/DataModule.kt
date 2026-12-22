package com.v4x1.tawba.di

import android.content.Context
import androidx.room.Room
import com.v4x1.tawba.data.AdhkarDao
import com.v4x1.tawba.data.Migration1To2
import com.v4x1.tawba.data.PlaceDao
import com.v4x1.tawba.data.TawbaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): TawbaDatabase =
        Room.databaseBuilder(context, TawbaDatabase::class.java, "tawba.db")
            .addMigrations(Migration1To2)
            .build()

    @Provides
    fun placeDao(database: TawbaDatabase): PlaceDao = database.places()

    @Provides
    fun adhkarDao(database: TawbaDatabase): AdhkarDao = database.adhkar()

    @Provides
    fun clock(): Clock = Clock.systemUTC()
}
