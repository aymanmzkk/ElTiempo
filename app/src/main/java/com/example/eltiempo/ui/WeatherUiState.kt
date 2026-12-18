package com.example.eltiempo.ui

import com.example.eltiempo.data.WeatherError
import com.example.eltiempo.data.model.Forecast

/** Los cuatro estados en los que puede estar la pantalla. */
sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data object Empty : WeatherUiState
    data class Error(val error: WeatherError) : WeatherUiState
    /**
     * [stale] = true cuando no se ha podido actualizar y se enseña la última
     * previsión guardada en Room.
     */
    data class Success(val forecast: Forecast, val stale: Boolean = false) : WeatherUiState
}
