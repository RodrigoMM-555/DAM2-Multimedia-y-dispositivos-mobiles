package com.rodrigomm.apptiempo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigomm.apptiempo.data.WeatherRepository
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val repository: WeatherRepository = WeatherRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = WeatherUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                val forecast = repository.getForecast()
                if (forecast == null) WeatherUiState.Empty
                else WeatherUiState.Success(forecast)
            } catch (e: IOException) {
                WeatherUiState.Error
            }
        }
    }
}