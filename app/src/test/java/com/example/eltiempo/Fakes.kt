package com.example.eltiempo

import com.example.eltiempo.data.local.CachedForecastDao
import com.example.eltiempo.data.local.CachedForecastEntity
import com.example.eltiempo.data.model.TemperatureUnit
import com.example.eltiempo.data.preferences.UserPreferences
import com.example.eltiempo.work.RainAlerts
import kotlinx.coroutines.flow.MutableStateFlow

/** Room en memoria para los tests: guarda la única fila en una variable. */
class FakeCachedForecastDao(var stored: CachedForecastEntity? = null) : CachedForecastDao {
    override suspend fun get() = stored
    override suspend fun save(forecast: CachedForecastEntity) {
        stored = forecast
    }
}

/** WorkManager de mentira: solo recuerda si el aviso está activado. */
class FakeRainAlerts : RainAlerts {
    override val enabled = MutableStateFlow(false)
    override fun enable() {
        enabled.value = true
    }
    override fun disable() {
        enabled.value = false
    }
}

/** DataStore en memoria. */
class FakeUserPreferences : UserPreferences {
    override val unit = MutableStateFlow(TemperatureUnit.CELSIUS)
    override val lastCity = MutableStateFlow<String?>(null)
    override suspend fun setUnit(unit: TemperatureUnit) {
        this.unit.value = unit
    }
    override suspend fun setLastCity(city: String) {
        lastCity.value = city
    }
}
