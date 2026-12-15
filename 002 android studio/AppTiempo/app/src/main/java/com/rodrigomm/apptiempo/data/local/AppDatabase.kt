package com.rodrigomm.apptiempo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ForecastDayEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun forecastDao(): ForecastDao
}