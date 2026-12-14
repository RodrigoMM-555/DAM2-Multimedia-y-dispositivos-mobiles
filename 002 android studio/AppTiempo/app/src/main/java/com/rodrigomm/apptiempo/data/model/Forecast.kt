package com.rodrigomm.apptiempo.data.model

import java.time.LocalDate

enum class SkyState { SUNNY, PARTLY_CLOUDY, CLOUDY, RAINY }

data class DailyForecast(
    val date: LocalDate,
    val maxTemperature: Double,
    val minTemperature: Double,
    val rainProbability: Int,
    val sky: SkyState
)

data class Forecast(
    val place: String?,
    val days: List<DailyForecast>
)