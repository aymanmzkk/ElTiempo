package com.example.eltiempo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.eltiempo.ElTiempoApplication
import com.example.eltiempo.data.WeatherError
import com.example.eltiempo.data.WeatherRepository
import com.example.eltiempo.data.WeatherResult
import com.example.eltiempo.data.location.LocationSource
import com.example.eltiempo.data.model.Forecast
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Guarda el estado de la pantalla. Como el ViewModel sobrevive a los cambios
 * de configuración (girar, cambiar idioma), el estado no se pierde.
 */
class WeatherViewModel(
    private val repository: WeatherRepository,
    private val location: LocationSource
) : ViewModel() {

    /** Al abrir la app todavía no se ha elegido sitio: estado vacío. */
    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Empty)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    /** Texto del buscador y su error de validación (id de string; null si no hay error). */
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _queryError = MutableStateFlow<Int?>(null)
    val queryError: StateFlow<Int?> = _queryError.asStateFlow()

    /** Última petición hecha, para que «Reintentar» repita exactamente la misma. */
    private var lastRequest: (suspend () -> WeatherResult<Forecast>)? = null
    private var loadJob: Job? = null

    fun onQueryChange(text: String) {
        _query.value = text
        _queryError.value = null
    }

    /** Valida el texto y, si es correcto, busca la ciudad. */
    fun searchCity() {
        when (val result = CityQueryValidator.validate(_query.value)) {
            is CityQuery.Invalid -> _queryError.value = result.message
            is CityQuery.Valid -> {
                _queryError.value = null
                val language = Locale.getDefault().language
                load { repository.getForecastForCity(result.name, language) }
            }
        }
    }

    /** Se llama cuando ya hay permiso de ubicación. */
    fun useMyLocation() {
        if (!location.hasPermission()) return
        load {
            val coordinates = location.currentLocation()
                ?: return@load WeatherResult.Failure(WeatherError.LOCATION_UNAVAILABLE)
            val placeName = location.placeName(coordinates) // null -> «Tu ubicación»
            repository.getForecast(placeName, coordinates.latitude, coordinates.longitude)
        }
    }

    /** Repite la última petición; siempre pasa primero por «cargando». */
    fun retry() {
        lastRequest?.let { load(it) }
    }

    /**
     * Actualizar al agitar el móvil. Devuelve false si todavía no hay ningún
     * sitio elegido. Si ya está cargando no lanza otra petición.
     */
    fun refresh(): Boolean {
        if (lastRequest == null) return false
        if (_uiState.value != WeatherUiState.Loading) retry()
        return true
    }

    private fun load(request: suspend () -> WeatherResult<Forecast>) {
        lastRequest = request
        loadJob?.cancel() // si el usuario busca otra cosa, la petición anterior ya no interesa
        loadJob = viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            _uiState.value = when (val result = request()) {
                is WeatherResult.Success ->
                    if (result.data.days.isEmpty()) WeatherUiState.Empty else WeatherUiState.Success(result.data)
                is WeatherResult.Failure -> WeatherUiState.Error(result.error)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as ElTiempoApplication
                WeatherViewModel(app.container.weatherRepository, app.container.locationSource)
            }
        }
    }
}
