package com.rodrigomm.apptiempo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rodrigomm.apptiempo.data.model.City
import com.rodrigomm.apptiempo.data.model.TemperatureUnit
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// Un único DataStore para toda la app (archivo "settings" en su almacenamiento privado).
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class UserPreferences(private val dataStore: DataStore<Preferences>) {

    // Si el archivo está dañado, se parte de cero en vez de cerrar la app.
    private val data: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val units: Flow<TemperatureUnit> = data.map { prefs ->
        TemperatureUnit.fromName(prefs[UNITS_KEY])
    }

    // null = todavía no se ha buscado ninguna ciudad.
    val lastCity: Flow<City?> = data.map { prefs ->
        val name = prefs[CITY_NAME_KEY]
        val latitude = prefs[CITY_LATITUDE_KEY]
        val longitude = prefs[CITY_LONGITUDE_KEY]
        if (name != null && latitude != null && longitude != null) {
            City(name, latitude, longitude)
        } else {
            null
        }
    }

    suspend fun setUnits(unit: TemperatureUnit) {
        dataStore.edit { it[UNITS_KEY] = unit.name }
    }

    suspend fun saveLastCity(city: City) {
        dataStore.edit {
            it[CITY_NAME_KEY] = city.name
            it[CITY_LATITUDE_KEY] = city.latitude
            it[CITY_LONGITUDE_KEY] = city.longitude
        }
    }

    private companion object {
        val UNITS_KEY = stringPreferencesKey("units")
        val CITY_NAME_KEY = stringPreferencesKey("last_city_name")
        val CITY_LATITUDE_KEY = doublePreferencesKey("last_city_latitude")
        val CITY_LONGITUDE_KEY = doublePreferencesKey("last_city_longitude")
    }
}