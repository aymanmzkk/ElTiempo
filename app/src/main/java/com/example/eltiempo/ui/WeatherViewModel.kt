package com.example.eltiempo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eltiempo.data.SampleData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Guarda el estado de la pantalla. Como el ViewModel sobrevive a los cambios
 * de configuración (girar, cambiar idioma), el estado no se pierde.
 */
class WeatherViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            delay(800) // simula la espera de la red
            _uiState.value = WeatherUiState.Success(SampleData.forecast(city = "Madrid"))
        }
    }
}
