package com.rodrigomm.apptiempo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rodrigomm.apptiempo.R
import com.rodrigomm.apptiempo.data.model.Forecast
import com.rodrigomm.apptiempo.data.model.SkyState
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    modifier: Modifier = Modifier,
    viewModel: WeatherViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (val current = state) {
            WeatherUiState.Loading -> {
                CircularProgressIndicator()
                Text(stringResource(R.string.loading))
            }
            is WeatherUiState.Success -> {
                ForecastContent(current.forecast)
                Button(onClick = viewModel::load) {
                    Text(stringResource(R.string.refresh))
                }
            }
            WeatherUiState.Error -> Message(R.string.error_generic, viewModel::load)
            WeatherUiState.Empty -> Message(R.string.empty_forecast, viewModel::load)
        }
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
private fun ForecastContent(forecast: Forecast) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormat = DateTimeFormatter.ofPattern("EEEE", locale)

    Text(forecast.place, style = MaterialTheme.typography.headlineMedium)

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
                    day.maxTemperature.roundToInt(),
                    day.minTemperature.roundToInt()
                )
            )
            Text(stringResource(R.string.rain, day.rainProbability))
        }
    }
}

@StringRes
private fun SkyState.label(): Int = when (this) {
    SkyState.SUNNY -> R.string.sky_sunny
    SkyState.PARTLY_CLOUDY -> R.string.sky_partly_cloudy
    SkyState.CLOUDY -> R.string.sky_cloudy
    SkyState.RAINY -> R.string.sky_rainy
}