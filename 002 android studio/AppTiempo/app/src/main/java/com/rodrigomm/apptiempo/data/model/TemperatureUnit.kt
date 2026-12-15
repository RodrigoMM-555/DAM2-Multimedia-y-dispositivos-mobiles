package com.rodrigomm.apptiempo.data.model

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT;

    companion object {
        // Si no hay nada guardado, o el valor no se reconoce, se usan grados Celsius.
        fun fromName(name: String?): TemperatureUnit =
            entries.firstOrNull { it.name == name } ?: CELSIUS
    }
}