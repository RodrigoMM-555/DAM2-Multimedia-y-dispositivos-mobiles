package com.rodrigomm.apptiempo.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rodrigomm.apptiempo.R
import com.rodrigomm.apptiempo.data.model.Forecast
import com.rodrigomm.apptiempo.data.model.SkyState
import com.rodrigomm.apptiempo.data.model.TemperatureUnit
import com.rodrigomm.apptiempo.work.hasNotificationPermission
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    modifier: Modifier = Modifier,
    viewModel: WeatherViewModel = viewModel(factory = weatherViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val units by viewModel.units.collectAsStateWithLifecycle()
    val shakeAvailable = rememberShakeToRefresh(onShake = viewModel::load)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SearchSection(
            error = searchError,
            onTextChange = viewModel::clearSearchError,
            onSearch = viewModel::search
        )
        LocationSection(onLocation = viewModel::useLocation)
        RainAlertSection()
        UnitsSelector(selected = units, onSelect = viewModel::setUnits)

        when (val current = state) {
            WeatherUiState.Loading -> {
                CircularProgressIndicator()
                Text(stringResource(R.string.loading))
            }
            is WeatherUiState.Success -> {
                if (current.fromCache) {
                    Text(
                        stringResource(R.string.saved_data_notice),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                ForecastContent(current.forecast, units)
                ActionButtons(current.forecast, current.latitude, current.longitude, units)
                Button(onClick = viewModel::load) {
                    Text(stringResource(R.string.refresh))
                }
            }
            is WeatherUiState.Error -> Message(current.type.message(), viewModel::load)
            WeatherUiState.Empty -> Message(R.string.empty_forecast, viewModel::load)
        }

        if (shakeAvailable) {
            Text(
                stringResource(R.string.shake_hint),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun SearchSection(
    error: SearchError?,
    onTextChange: () -> Unit,
    onSearch: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

    OutlinedTextField(
        value = query,
        onValueChange = {
            query = it
            onTextChange()
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.search_label)) },
        singleLine = true,
        isError = error != null,
        supportingText = { error?.let { Text(stringResource(it.message())) } },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch(query) })
    )
    Button(onClick = { onSearch(query) }) {
        Text(stringResource(R.string.search_button))
    }
}

@Composable
private fun UnitsSelector(selected: TemperatureUnit, onSelect: (TemperatureUnit) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TemperatureUnit.entries.forEach { unit ->
            FilterChip(
                selected = unit == selected,
                onClick = { onSelect(unit) },
                label = { Text(stringResource(unit.symbolRes())) }
            )
        }
    }
}

@Composable
private fun LocationSection(onLocation: (Double, Double) -> Unit) {
    val context = LocalContext.current
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<Int?>(null) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }

    fun fetchLocation() {
        locating = true
        message = null
        requestApproximateLocation(
            context = context,
            onSuccess = { latitude, longitude ->
                locating = false
                onLocation(latitude, longitude)
            },
            onFailure = {
                locating = false
                message = R.string.location_unavailable
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permanentlyDenied = false
            fetchLocation()
        } else {
            permanentlyDenied = isLocationPermissionPermanentlyDenied(context)
            message = if (permanentlyDenied) {
                R.string.location_denied_forever
            } else {
                R.string.location_denied
            }
        }
    }

    // Se lanza con "resultado" para saber cuándo vuelve el usuario de los ajustes.
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (hasLocationPermission(context)) {
            permanentlyDenied = false
            message = null
        }
    }

    Button(
        enabled = !locating,
        onClick = {
            if (hasLocationPermission(context)) fetchLocation() else showExplanation = true
        }
    ) {
        Text(stringResource(R.string.use_my_location))
    }

    message?.let { Text(stringResource(it)) }

    if (permanentlyDenied) {
        Button(onClick = { settingsLauncher.launch(appSettingsIntent(context)) }) {
            Text(stringResource(R.string.open_settings))
        }
    }

    // Antes de pedir el permiso, se explica para qué se usa.
    if (showExplanation) {
        AlertDialog(
            onDismissRequest = { showExplanation = false },
            title = { Text(stringResource(R.string.location_dialog_title)) },
            text = { Text(stringResource(R.string.location_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showExplanation = false
                    permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) {
                    Text(stringResource(R.string.location_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExplanation = false }) {
                    Text(stringResource(R.string.location_not_now))
                }
            }
        )
    }
}

// Solo aparece en Android 13 o superior y mientras falte el permiso de notificaciones.
@Composable
private fun RainAlertSection() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        granted = isGranted
        denied = !isGranted
    }

    if (granted) return

    Button(onClick = { showExplanation = true }) {
        Text(stringResource(R.string.enable_rain_alert))
    }

    if (denied) {
        Text(
            stringResource(R.string.rain_alert_denied),
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (showExplanation) {
        AlertDialog(
            onDismissRequest = { showExplanation = false },
            title = { Text(stringResource(R.string.rain_alert_dialog_title)) },
            text = { Text(stringResource(R.string.rain_alert_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showExplanation = false
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) {
                    Text(stringResource(R.string.location_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExplanation = false }) {
                    Text(stringResource(R.string.location_not_now))
                }
            }
        )
    }
}

@Composable
private fun Message(@StringRes text: Int, onRetry: () -> Unit) {
    Text(stringResource(text))
    Button(onClick = onRetry) {
        Text(stringResource(R.string.retry))
    }
}

@Composable
private fun ForecastContent(forecast: Forecast, unit: TemperatureUnit) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormat = DateTimeFormatter.ofPattern("EEEE", locale)
    val symbol = stringResource(unit.symbolRes())

    Text(
        forecast.place ?: stringResource(R.string.my_location),
        style = MaterialTheme.typography.headlineMedium
    )

    forecast.days.forEachIndexed { index, day ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (index == 0) stringResource(R.string.today)
                else day.date.format(dayFormat),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(day.sky.label()))
            Text(
                stringResource(
                    R.string.temperatures,
                    day.maxTemperature.inUnit(unit).roundToInt(),
                    day.minTemperature.inUnit(unit).roundToInt(),
                    symbol
                )
            )
            Text(stringResource(R.string.rain, day.rainProbability))
        }
    }
}

@Composable
private fun ActionButtons(
    forecast: Forecast,
    latitude: Double,
    longitude: Double,
    unit: TemperatureUnit
) {
    val context = LocalContext.current
    var mapMissing by rememberSaveable { mutableStateOf(false) }

    // Los textos se resuelven aquí, en la composición, y el clic solo los usa.
    val today = forecast.days.firstOrNull()
    val sharedPlace = forecast.place ?: stringResource(R.string.share_my_area)
    val mapLabel = forecast.place ?: stringResource(R.string.my_location)
    val chooserTitle = stringResource(R.string.share_chooser_title)
    val symbol = stringResource(unit.symbolRes())
    val summary = today?.let {
        stringResource(
            R.string.share_summary,
            sharedPlace,
            stringResource(it.sky.label()),
            it.maxTemperature.inUnit(unit).roundToInt(),
            it.minTemperature.inUnit(unit).roundToInt(),
            it.rainProbability,
            symbol
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (summary != null) {
            Button(onClick = { shareForecast(context, summary, chooserTitle) }) {
                Text(stringResource(R.string.share_button))
            }
        }
        Button(onClick = { mapMissing = !openMap(context, latitude, longitude, mapLabel) }) {
            Text(stringResource(R.string.map_button))
        }
    }

    if (mapMissing) {
        Text(stringResource(R.string.map_not_available))
    }
}

@StringRes
private fun SkyState.label(): Int = when (this) {
    SkyState.SUNNY -> R.string.sky_sunny
    SkyState.PARTLY_CLOUDY -> R.string.sky_partly_cloudy
    SkyState.CLOUDY -> R.string.sky_cloudy
    SkyState.RAINY -> R.string.sky_rainy
}

@StringRes
private fun ErrorType.message(): Int = when (this) {
    ErrorType.NO_CONNECTION -> R.string.error_no_connection
    ErrorType.TIMEOUT -> R.string.error_timeout
    ErrorType.SERVER -> R.string.error_server
    ErrorType.MALFORMED -> R.string.error_malformed
}

@StringRes
private fun SearchError.message(): Int = when (this) {
    SearchError.EMPTY -> R.string.search_error_empty
    SearchError.TOO_SHORT -> R.string.search_error_short
    SearchError.TOO_LONG -> R.string.search_error_long
}