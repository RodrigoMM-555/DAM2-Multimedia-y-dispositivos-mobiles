package com.rodrigomm.apptiempo

import android.app.Application
import androidx.room.Room
import com.rodrigomm.apptiempo.data.UserPreferences
import com.rodrigomm.apptiempo.data.WeatherRepository
import com.rodrigomm.apptiempo.data.local.AppDatabase
import com.rodrigomm.apptiempo.data.settingsDataStore
import com.rodrigomm.apptiempo.work.RainCheckWorker

class WeatherApp : Application() {

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "apptiempo.db").build()
    }

    // Lo comparten el ViewModel y el Worker.
    val repository: WeatherRepository by lazy {
        WeatherRepository(database.forecastDao())
    }

    val preferences: UserPreferences by lazy {
        UserPreferences(settingsDataStore)
    }

    override fun onCreate() {
        super.onCreate()
        // Trabajo único: llamarlo en cada arranque no crea trabajos duplicados.
        RainCheckWorker.schedule(this)
    }
}