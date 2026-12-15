package com.rodrigomm.apptiempo.data.local

import com.rodrigomm.apptiempo.data.model.DailyForecast
import com.rodrigomm.apptiempo.data.model.Forecast
import com.rodrigomm.apptiempo.data.model.SavedForecast
import com.rodrigomm.apptiempo.data.model.SkyState
import java.time.LocalDate

fun SavedForecast.toEntities(): List<ForecastDayEntity> =
    forecast.days.map { day ->
        ForecastDayEntity(
            date = day.date.toString(),
            place = forecast.place,
            latitude = latitude,
            longitude = longitude,
            maxTemperature = day.maxTemperature,
            minTemperature = day.minTemperature,
            rainProbability = day.rainProbability,
            sky = day.sky.name
        )
    }

// Devuelve null si no hay nada guardado.
fun List<ForecastDayEntity>.toSavedForecast(): SavedForecast? {
    val first = firstOrNull() ?: return null
    val days = map {
        DailyForecast(
            date = LocalDate.parse(it.date),
            maxTemperature = it.maxTemperature,
            minTemperature = it.minTemperature,
            rainProbability = it.rainProbability,
            sky = SkyState.valueOf(it.sky)
        )
    }
    return SavedForecast(
        forecast = Forecast(place = first.place, days = days),
        latitude = first.latitude,
        longitude = first.longitude
    )
}