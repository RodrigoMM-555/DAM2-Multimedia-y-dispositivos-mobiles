package com.rodrigomm.apptiempo.ui

import com.rodrigomm.apptiempo.data.model.Forecast

enum class ErrorType { NO_CONNECTION, TIMEOUT, SERVER, MALFORMED }

// Fallos de validación del texto de búsqueda (antes de llamar a la API).
enum class SearchError { EMPTY, TOO_SHORT, TOO_LONG }

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(
        val forecast: Forecast,
        val latitude: Double,
        val longitude: Double,
        // true = la red ha fallado y se muestran datos guardados que pueden estar desfasados
        val fromCache: Boolean = false
    ) : WeatherUiState
    data class Error(val type: ErrorType) : WeatherUiState
    data object Empty : WeatherUiState
}