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
import com.example.eltiempo.data.model.TemperatureUnit
import com.example.eltiempo.data.preferences.UserPreferences
import com.example.eltiempo.work.RainAlerts
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Guarda el estado de la pantalla. Como el ViewModel sobrevive a los cambios
 * de configuración (girar, cambiar idioma), el estado no se pierde.
 */
class WeatherViewModel(
    private val repository: WeatherRepository,
    private val location: LocationSource,
    private val rainAlerts: RainAlerts,
    private val preferences: UserPreferences
) : ViewModel() {

    /** Si no hay nada guardado, al abrir la app todavía no hay sitio: estado vacío. */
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

    /** Estado del interruptor «Aviso de lluvia»: sale de WorkManager. */
    val rainAlertEnabled: StateFlow<Boolean> = rainAlerts.enabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Unidad elegida (°C / °F), guardada en DataStore. */
    val unit: StateFlow<TemperatureUnit> = preferences.unit
        .stateIn(viewModelScope, SharingStarted.Eagerly, TemperatureUnit.CELSIUS)

    init {
        prefillLastCity()
        showCachedThenRefresh()
    }

    /** Pone en el buscador la última ciudad buscada. */
    private fun prefillLastCity() {
        viewModelScope.launch {
            val city = preferences.lastCity.first()
            if (city != null && _query.value.isEmpty()) _query.value = city
        }
    }

    /** Lee la unidad en el momento de pedir: así Reintentar usa la unidad actual. */
    private suspend fun currentUnit(): TemperatureUnit = preferences.unit.first()

    fun setUnit(newUnit: TemperatureUnit) {
        if (newUnit == unit.value) return
        viewModelScope.launch {
            preferences.setUnit(newUnit)
            refresh() // vuelve a pedir la previsión en la unidad nueva
        }
    }

    /**
     * Enseña al momento la última previsión guardada (sin esperar a la red) y
     * después intenta actualizarla. Si no hay conexión, se queda la guardada.
     */
    private fun showCachedThenRefresh() {
        loadJob = viewModelScope.launch {
            val cached = repository.cachedForecast() ?: return@launch
            _uiState.value = WeatherUiState.Success(cached.forecast)

            val request = suspend {
                repository.getForecast(cached.city, cached.latitude, cached.longitude, currentUnit())
            }
            lastRequest = request
            _uiState.value = when (val result = request()) {
                is WeatherResult.Success -> WeatherUiState.Success(result.data)
                is WeatherResult.Failure -> WeatherUiState.Success(cached.forecast, stale = true)
            }
        }
    }

    fun setRainAlert(enabled: Boolean) {
        if (enabled) rainAlerts.enable() else rainAlerts.disable()
    }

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
                load {
                    repository.getForecastForCity(result.name, language, currentUnit()).also {
                        // Se guarda el nombre oficial (p. ej. «sevilla» -> «Sevilla»)
                        if (it is WeatherResult.Success) it.data.city?.let { city -> preferences.setLastCity(city) }
                    }
                }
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
            repository.getForecast(placeName, coordinates.latitude, coordinates.longitude, currentUnit())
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
                WeatherViewModel(
                    app.container.weatherRepository,
                    app.container.locationSource,
                    app.container.rainAlerts,
                    app.container.preferences
                )
            }
        }
    }
}
