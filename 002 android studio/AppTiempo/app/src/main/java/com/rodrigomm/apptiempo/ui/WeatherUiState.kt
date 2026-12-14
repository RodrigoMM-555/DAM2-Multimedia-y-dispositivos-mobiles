package com.rodrigomm.apptiempo.ui

import com.rodrigomm.apptiempo.data.model.Forecast

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val forecast: Forecast) : WeatherUiState
    data object Error : WeatherUiState
    data object Empty : WeatherUiState
}