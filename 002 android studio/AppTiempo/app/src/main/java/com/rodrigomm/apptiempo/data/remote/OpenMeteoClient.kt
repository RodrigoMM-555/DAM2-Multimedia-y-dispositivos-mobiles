package com.rodrigomm.apptiempo.data.remote

import android.util.Log
import com.rodrigomm.apptiempo.BuildConfig
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object OpenMeteoClient {

    private const val FORECAST_URL = "https://api.open-meteo.com/"
    private const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/"

    // La URL de la petición lleva las coordenadas: se tapan antes de escribir el log.
    private val coordinates = Regex("(latitude|longitude)=[^&\\s]+")

    private val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)

        // Solo en depuración: en release no se añade el interceptor.
        if (BuildConfig.DEBUG) {
            val logger = HttpLoggingInterceptor.Logger { message ->
                Log.d("OkHttp", message.replace(coordinates, "$1=***"))
            }
            builder.addInterceptor(
                HttpLoggingInterceptor(logger).apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
        }
        builder.build()
    }

    private fun retrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    val api: OpenMeteoApi by lazy {
        retrofit(FORECAST_URL).create(OpenMeteoApi::class.java)
    }

    val geocodingApi: GeocodingApi by lazy {
        retrofit(GEOCODING_URL).create(GeocodingApi::class.java)
    }
}