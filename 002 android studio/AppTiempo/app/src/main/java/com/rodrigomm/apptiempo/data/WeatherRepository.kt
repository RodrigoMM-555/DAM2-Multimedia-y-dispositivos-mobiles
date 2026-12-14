package com.rodrigomm.apptiempo.data

import com.rodrigomm.apptiempo.data.model.DailyForecast
import com.rodrigomm.apptiempo.data.model.Forecast
import com.rodrigomm.apptiempo.data.model.SkyState
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.delay

class WeatherRepository {

    private var calls = 0

    // Datos falsos. Cada llamada rota: éxito -> vacío -> error
    suspend fun getForecast(): Forecast? {
        delay(1500)
        return when (calls++ % 3) {
            0 -> fakeForecast()
            1 -> null
            else -> throw IOException("Error simulado")
        }
    }

    private fun fakeForecast(): Forecast {
        val today = LocalDate.now()
        return Forecast(
            place = "Madrid",
            days = listOf(
                DailyForecast(today, 21.0, 12.0, 10, SkyState.PARTLY_CLOUDY),
                DailyForecast(today.plusDays(1), 17.0, 11.0, 80, SkyState.RAINY),
                DailyForecast(today.plusDays(2), 15.0, 9.0, 60, SkyState.CLOUDY),
                DailyForecast(today.plusDays(3), 19.0, 10.0, 5, SkyState.SUNNY)
            )
        )
    }
}