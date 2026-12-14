package com.rodrigomm.apptiempo.data.remote

import com.google.gson.annotations.SerializedName

data class ForecastResponse(
    val daily: DailyDto?
)

// Todos los campos admiten null: Gson no comprueba los tipos de Kotlin,
// y la API puede devolver null en la probabilidad de lluvia.
data class DailyDto(
    val time: List<String>?,
    @SerializedName("weather_code") val weatherCode: List<Int?>?,
    @SerializedName("temperature_2m_max") val temperatureMax: List<Double?>?,
    @SerializedName("temperature_2m_min") val temperatureMin: List<Double?>?,
    @SerializedName("precipitation_probability_max") val rainProbabilityMax: List<Int?>?
)