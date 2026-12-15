package com.rodrigomm.apptiempo.data.model

// La última previsión guardada, con las coordenadas de las que salió.
data class SavedForecast(
    val forecast: Forecast,
    val latitude: Double,
    val longitude: Double
)