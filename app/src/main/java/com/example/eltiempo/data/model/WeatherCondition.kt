package com.example.eltiempo.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.eltiempo.R

/**
 * Estado del cielo propio de la app. Agrupa los códigos WMO que devuelve
 * Open-Meteo en unos pocos casos, cada uno con su texto y su icono.
 */
enum class WeatherCondition(@StringRes val label: Int, @DrawableRes val icon: Int) {
    CLEAR(R.string.cielo_despejado, R.drawable.ic_weather_clear),
    PARTLY_CLOUDY(R.string.cielo_parcialmente_nuboso, R.drawable.ic_weather_partly_cloudy),
    CLOUDY(R.string.cielo_nublado, R.drawable.ic_weather_cloudy),
    FOG(R.string.cielo_niebla, R.drawable.ic_weather_fog),
    RAIN(R.string.cielo_lluvia, R.drawable.ic_weather_rain),
    SNOW(R.string.cielo_nieve, R.drawable.ic_weather_snow),
    STORM(R.string.cielo_tormenta, R.drawable.ic_weather_storm),
    UNKNOWN(R.string.cielo_desconocido, R.drawable.ic_weather_cloudy);

    companion object {
        /** Tabla de códigos WMO: https://open-meteo.com/en/docs (sección "WMO Weather interpretation codes"). */
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            in 51..57, in 61..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            in 95..99 -> STORM
            else -> UNKNOWN
        }
    }
}
