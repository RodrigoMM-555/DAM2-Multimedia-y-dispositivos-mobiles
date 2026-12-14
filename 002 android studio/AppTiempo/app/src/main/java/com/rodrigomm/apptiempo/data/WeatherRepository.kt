package com.rodrigomm.apptiempo.data

import com.google.gson.JsonParseException
import com.rodrigomm.apptiempo.data.model.City
import com.rodrigomm.apptiempo.data.model.Forecast
import com.rodrigomm.apptiempo.data.remote.GeocodingApi
import com.rodrigomm.apptiempo.data.remote.OpenMeteoApi
import com.rodrigomm.apptiempo.data.remote.OpenMeteoClient
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.format.DateTimeParseException
import java.util.Locale
import retrofit2.HttpException

class WeatherRepository(
    private val api: OpenMeteoApi = OpenMeteoClient.api,
    private val geocodingApi: GeocodingApi = OpenMeteoClient.geocodingApi
) {

    // null = la API respondió bien pero sin datos (estado Empty).
    suspend fun getForecast(latitude: Double, longitude: Double, place: String?): Forecast? =
        request {
            api.getDailyForecast(latitude = latitude, longitude = longitude)
                .toForecast(place)
        }

    // null = ninguna ciudad con ese nombre.
    suspend fun findCity(name: String): City? =
        request {
            geocodingApi.search(name = name, language = Locale.getDefault().language)
                .results
                ?.firstOrNull()
                ?.toCity()
        }

    // Traduce los fallos de red a las excepciones propias (paso 3).
    // El orden importa: SocketTimeoutException es una IOException.
    // CancellationException no se captura: debe seguir subiendo.
    private suspend fun <T> request(block: suspend () -> T): T {
        try {
            return block()
        } catch (e: HttpException) {
            throw WeatherException.Server(e.code())
        } catch (e: JsonParseException) {
            throw WeatherException.MalformedResponse(e)
        } catch (e: DateTimeParseException) {
            throw WeatherException.MalformedResponse(e)
        } catch (e: SocketTimeoutException) {
            throw WeatherException.Timeout(e)
        } catch (e: IOException) {
            throw WeatherException.NoConnection(e)
        }
    }
}