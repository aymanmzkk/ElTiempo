package com.example.eltiempo.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.eltiempo.data.model.TemperatureUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Preferencias del usuario (interfaz para poder probar el ViewModel sin DataStore). */
interface UserPreferences {
    val unit: Flow<TemperatureUnit>
    val lastCity: Flow<String?>
    suspend fun setUnit(unit: TemperatureUnit)
    suspend fun setLastCity(city: String)
}

/** Un único DataStore para toda la app (crear dos sobre el mismo fichero da error). */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/**
 * Preferencias guardadas con DataStore: asíncrono (no bloquea el hilo principal,
 * a diferencia de SharedPreferences) y expone los valores como Flow.
 * Aquí solo hay preferencias, nada secreto.
 */
class DataStoreUserPreferences(context: Context) : UserPreferences {

    private val dataStore = context.dataStore

    override val unit: Flow<TemperatureUnit> =
        dataStore.data.map { TemperatureUnit.fromApiValue(it[UNIT]) }

    override val lastCity: Flow<String?> = dataStore.data.map { it[LAST_CITY] }

    override suspend fun setUnit(unit: TemperatureUnit) {
        dataStore.edit { it[UNIT] = unit.apiValue }
    }

    override suspend fun setLastCity(city: String) {
        dataStore.edit { it[LAST_CITY] = city }
    }

    private companion object {
        val UNIT = stringPreferencesKey("unidad")
        val LAST_CITY = stringPreferencesKey("ultima_ciudad")
    }
}
