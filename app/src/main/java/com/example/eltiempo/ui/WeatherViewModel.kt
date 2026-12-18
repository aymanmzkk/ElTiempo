package com.example.eltiempo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.eltiempo.ElTiempoApplication
import com.example.eltiempo.data.WeatherRepository
import com.example.eltiempo.data.WeatherResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Guarda el estado de la pantalla. Como el ViewModel sobrevive a los cambios
 * de configuración (girar, cambiar idioma), el estado no se pierde.
 */
class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /**
     * Pide la previsión en una corrutina: no bloquea el hilo principal.
     * Siempre pasa primero por «cargando», también al pulsar Reintentar.
     */
    fun load() {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            _uiState.value = when (val result = repository.getForecast(FIXED_CITY, FIXED_LATITUDE, FIXED_LONGITUDE)) {
                is WeatherResult.Success ->
                    if (result.data.days.isEmpty()) WeatherUiState.Empty else WeatherUiState.Success(result.data)
                is WeatherResult.Failure -> WeatherUiState.Error(result.error)
            }
        }
    }

    companion object {
        // Coordenadas fijas hasta que la app use la ubicación del usuario
        private const val FIXED_CITY = "Madrid"
        private const val FIXED_LATITUDE = 40.4165
        private const val FIXED_LONGITUDE = -3.7026

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as ElTiempoApplication
                WeatherViewModel(app.container.weatherRepository)
            }
        }
    }
}
