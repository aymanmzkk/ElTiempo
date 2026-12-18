package com.example.eltiempo.data.model

import androidx.annotation.StringRes
import com.example.eltiempo.R

/** Unidad de temperatura. [apiValue] es el valor del parámetro temperature_unit de Open-Meteo. */
enum class TemperatureUnit(val apiValue: String, @StringRes val symbol: Int) {
    CELSIUS("celsius", R.string.unidad_c),
    FAHRENHEIT("fahrenheit", R.string.unidad_f);

    companion object {
        fun fromApiValue(value: String?): TemperatureUnit =
            entries.firstOrNull { it.apiValue == value } ?: CELSIUS
    }
}
