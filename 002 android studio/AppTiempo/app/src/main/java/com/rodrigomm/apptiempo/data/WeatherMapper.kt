package com.rodrigomm.apptiempo.data

import com.rodrigomm.apptiempo.data.model.City
import com.rodrigomm.apptiempo.data.model.DailyForecast
import com.rodrigomm.apptiempo.data.model.Forecast
import com.rodrigomm.apptiempo.data.model.SkyState
import com.rodrigomm.apptiempo.data.remote.ForecastResponse
import com.rodrigomm.apptiempo.data.remote.GeocodingResultDto
import java.time.LocalDate

// Devuelve null si la respuesta no trae ningún día utilizable (estado Empty).
fun ForecastResponse.toForecast(place: String?): Forecast? {
    val daily = daily ?: return null
    val dates = daily.time ?: return null

    val days = dates.mapIndexedNotNull { i, date ->
        val max = daily.temperatureMax?.getOrNull(i)
        val min = daily.temperatureMin?.getOrNull(i)
        val code = daily.weatherCode?.getOrNull(i)
        if (max == null || min == null || code == null) return@mapIndexedNotNull null

        DailyForecast(
            date = LocalDate.parse(date),
            maxTemperature = max,
            minTemperature = min,
            rainProbability = daily.rainProbabilityMax?.getOrNull(i) ?: 0,
            sky = code.toSkyState()
        )
    }

    return if (days.isEmpty()) null else Forecast(place = place, days = days)
}

fun GeocodingResultDto.toCity(): City? {
    val cityName = name ?: return null
    val lat = latitude ?: return null
    val lon = longitude ?: return null
    return City(name = cityName, latitude = lat, longitude = lon)
}

// Códigos WMO que usa Open-Meteo:
//   0, 1            cielo despejado o casi despejado  -> SUNNY
//   2               parcialmente nuboso               -> PARTLY_CLOUDY
//   3, 45, 48       cubierto y niebla                 -> CLOUDY
//   51-67, 71-77,
//   80-86, 95-99    llovizna, lluvia, nieve, chubascos
//                   y tormenta                        -> RAINY
fun Int.toSkyState(): SkyState = when (this) {
    0, 1 -> SkyState.SUNNY
    2 -> SkyState.PARTLY_CLOUDY
    3, 45, 48 -> SkyState.CLOUDY
    else -> SkyState.RAINY
}