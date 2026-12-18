package com.example.eltiempo.ui

import com.example.eltiempo.data.model.Forecast

/** Los cuatro estados en los que puede estar la pantalla. */
sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data object Empty : WeatherUiState
    data object Error : WeatherUiState
    data class Success(val forecast: Forecast) : WeatherUiState
}
