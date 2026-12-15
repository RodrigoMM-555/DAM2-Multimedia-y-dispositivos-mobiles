package com.rodrigomm.apptiempo.ui

import androidx.annotation.StringRes
import com.rodrigomm.apptiempo.R
import com.rodrigomm.apptiempo.data.model.TemperatureUnit

fun Double.inUnit(unit: TemperatureUnit): Double = when (unit) {
    TemperatureUnit.CELSIUS -> this
    TemperatureUnit.FAHRENHEIT -> this * 9 / 5 + 32
}

@StringRes
fun TemperatureUnit.symbolRes(): Int = when (this) {
    TemperatureUnit.CELSIUS -> R.string.unit_celsius
    TemperatureUnit.FAHRENHEIT -> R.string.unit_fahrenheit
}