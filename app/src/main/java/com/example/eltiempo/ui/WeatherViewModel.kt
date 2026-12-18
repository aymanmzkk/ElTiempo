package com.example.eltiempo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.eltiempo.ElTiempoApplication
import com.example.eltiempo.data.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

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

    /** Pide la previsión en una corrutina: no bloquea el hilo principal. */
    fun load() {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            _uiState.value = try {
                val forecast = repository.getForecast(FIXED_CITY, FIXED_LATITUDE, FIXED_LONGITUDE)
                if (forecast.days.isEmpty()) WeatherUiState.Empty else WeatherUiState.Success(forecast)
            } catch (e: IOException) {
                WeatherUiState.Error
            } catch (e: HttpException) {
                WeatherUiState.Error
            } catch (e: SerializationException) {
                WeatherUiState.Error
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
