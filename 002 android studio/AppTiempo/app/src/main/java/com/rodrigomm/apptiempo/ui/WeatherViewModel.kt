package com.rodrigomm.apptiempo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigomm.apptiempo.data.WeatherException
import com.rodrigomm.apptiempo.data.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val repository: WeatherRepository = WeatherRepository()
) : ViewModel() {

    // Lugar del que se pide la previsión. Si place es null, es "mi ubicación".
    private data class Target(val latitude: Double, val longitude: Double, val place: String?)

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchError = MutableStateFlow<SearchError?>(null)
    val searchError: StateFlow<SearchError?> = _searchError.asStateFlow()

    private var target = Target(MADRID_LATITUDE, MADRID_LONGITUDE, "Madrid")

    // Búsqueda a medias: si falla, Reintentar vuelve a buscar la ciudad.
    private var pendingQuery: String? = null
    private var job: Job? = null

    init {
        load()
    }

    // Sirve para Actualizar y para Reintentar.
    fun load() {
        val query = pendingQuery
        if (query != null) search(query) else launchRequest { fetchForecast() }
    }

    fun search(query: String) {
        val text = query.trim()
        val error = validateQuery(text)
        _searchError.value = error
        if (error != null) return // no se llama a la API

        pendingQuery = text
        launchRequest {
            val city = repository.findCity(text)
            if (city == null) {
                WeatherUiState.Empty
            } else {
                target = Target(city.latitude, city.longitude, city.name)
                pendingQuery = null
                fetchForecast()
            }
        }
    }

    // La ubicación la obtiene la pantalla; el ViewModel solo recibe las coordenadas.
    fun useLocation(latitude: Double, longitude: Double) {
        target = Target(latitude, longitude, null)
        pendingQuery = null
        _searchError.value = null
        launchRequest { fetchForecast() }
    }

    fun clearSearchError() {
        _searchError.value = null
    }

    private fun launchRequest(block: suspend () -> WeatherUiState) {
        job?.cancel()
        _uiState.value = WeatherUiState.Loading
        job = viewModelScope.launch {
            _uiState.value = try {
                block()
            } catch (e: WeatherException) {
                WeatherUiState.Error(e.toErrorType())
            }
        }
    }

    private suspend fun fetchForecast(): WeatherUiState {
        val forecast = repository.getForecast(target.latitude, target.longitude, target.place)
        return if (forecast == null) {
            WeatherUiState.Empty
        } else {
            WeatherUiState.Success(forecast, target.latitude, target.longitude)
        }
    }

    private fun validateQuery(text: String): SearchError? = when {
        text.isEmpty() -> SearchError.EMPTY
        text.length < MIN_QUERY_LENGTH -> SearchError.TOO_SHORT
        text.length > MAX_QUERY_LENGTH -> SearchError.TOO_LONG
        else -> null
    }

    private companion object {
        const val MADRID_LATITUDE = 40.4168
        const val MADRID_LONGITUDE = -3.7038
        const val MIN_QUERY_LENGTH = 2
        const val MAX_QUERY_LENGTH = 50
    }
}

private fun WeatherException.toErrorType(): ErrorType = when (this) {
    is WeatherException.NoConnection -> ErrorType.NO_CONNECTION
    is WeatherException.Timeout -> ErrorType.TIMEOUT
    is WeatherException.Server -> ErrorType.SERVER
    is WeatherException.MalformedResponse -> ErrorType.MALFORMED
}