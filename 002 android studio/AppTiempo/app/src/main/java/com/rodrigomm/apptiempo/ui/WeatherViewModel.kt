package com.rodrigomm.apptiempo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigomm.apptiempo.data.UserPreferences
import com.rodrigomm.apptiempo.data.WeatherException
import com.rodrigomm.apptiempo.data.WeatherRepository
import com.rodrigomm.apptiempo.data.model.TemperatureUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val repository: WeatherRepository,
    private val preferences: UserPreferences
) : ViewModel() {

    // Lugar del que se pide la previsión. Si place es null, es "mi ubicación".
    private data class Target(val latitude: Double, val longitude: Double, val place: String?)

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchError = MutableStateFlow<SearchError?>(null)
    val searchError: StateFlow<SearchError?> = _searchError.asStateFlow()

    // Unidades elegidas, guardadas en DataStore.
    val units: StateFlow<TemperatureUnit> = preferences.units.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TemperatureUnit.CELSIUS
    )

    private var target = Target(MADRID_LATITUDE, MADRID_LONGITUDE, "Madrid")

    // Búsqueda a medias: si falla, Reintentar vuelve a buscar la ciudad.
    private var pendingQuery: String? = null
    private var job: Job? = null

    init {
        // Al abrir: la última ciudad buscada (o Madrid si no hay ninguna). La ubicación del
        // usuario no se guarda como preferencia, así que nunca se recupera al arrancar.
        launchRequest(showLoading = false) {
            val lastCity = preferences.lastCity.first()
            if (lastCity != null) {
                target = Target(lastCity.latitude, lastCity.longitude, lastCity.name)
            }

            // Si hay una previsión guardada de ese mismo lugar, se muestra al instante.
            val saved = repository.getSavedForecast()
            if (saved != null &&
                saved.latitude == target.latitude &&
                saved.longitude == target.longitude
            ) {
                _uiState.value = WeatherUiState.Success(
                    saved.forecast,
                    saved.latitude,
                    saved.longitude
                )
            }
            fetchForecast()
        }
    }

    fun setUnits(unit: TemperatureUnit) {
        viewModelScope.launch { preferences.setUnits(unit) }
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
                // La búsqueda ha tenido éxito: esta es ya la última ciudad.
                preferences.saveLastCity(city)
                target = Target(city.latitude, city.longitude, city.name)
                pendingQuery = null
                fetchForecast()
            }
        }
    }

    // La ubicación la obtiene la pantalla; el ViewModel solo recibe las coordenadas.
    // No se guarda en las preferencias.
    fun useLocation(latitude: Double, longitude: Double) {
        target = Target(latitude, longitude, null)
        pendingQuery = null
        _searchError.value = null
        launchRequest { fetchForecast() }
    }

    fun clearSearchError() {
        _searchError.value = null
    }

    private fun launchRequest(
        showLoading: Boolean = true,
        block: suspend () -> WeatherUiState
    ) {
        job?.cancel()
        if (showLoading) _uiState.value = WeatherUiState.Loading
        job = viewModelScope.launch {
            _uiState.value = try {
                block()
            } catch (e: WeatherException) {
                WeatherUiState.Error(e.toErrorType())
            }
        }
    }

    // Pide la previsión a la red. Si falla y hay una guardada, muestra esa con aviso.
    private suspend fun fetchForecast(): WeatherUiState {
        return try {
            val forecast = repository.getForecast(target.latitude, target.longitude, target.place)
            if (forecast == null) {
                WeatherUiState.Empty
            } else {
                WeatherUiState.Success(forecast, target.latitude, target.longitude)
            }
        } catch (e: WeatherException) {
            val saved = repository.getSavedForecast() ?: throw e
            WeatherUiState.Success(
                saved.forecast,
                saved.latitude,
                saved.longitude,
                fromCache = true
            )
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