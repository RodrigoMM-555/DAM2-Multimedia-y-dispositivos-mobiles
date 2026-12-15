package com.rodrigomm.apptiempo.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "forecast_day")
data class ForecastDayEntity(
    @PrimaryKey val date: String,   // fecha ISO (2026-12-14): una fila por día
    val place: String?,
    val latitude: Double,
    val longitude: Double,
    val maxTemperature: Double,
    val minTemperature: Double,
    val rainProbability: Int,
    val sky: String                 // nombre de SkyState (SUNNY, RAINY...)
)