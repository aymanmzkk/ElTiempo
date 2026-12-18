package com.example.eltiempo.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert

/**
 * Última previsión descargada. Solo hay una fila (id = 0): cada descarga nueva
 * sustituye a la anterior. La respuesta de la API se guarda tal cual en JSON y
 * al leerla se convierte con la misma función que la respuesta de red.
 */
@Entity(tableName = "cached_forecast")
data class CachedForecastEntity(
    @PrimaryKey val id: Int = 0,
    val city: String?,
    val latitude: Double,
    val longitude: Double,
    val responseJson: String,
    val updatedAtMillis: Long
)

@Dao
interface CachedForecastDao {
    @Query("SELECT * FROM cached_forecast WHERE id = 0")
    suspend fun get(): CachedForecastEntity?

    /** Inserta o, si ya existe la fila, la reemplaza. */
    @Upsert
    suspend fun save(forecast: CachedForecastEntity)
}

// exportSchema = false: es la versión 1 y no hay migraciones que comprobar todavía
@Database(entities = [CachedForecastEntity::class], version = 1, exportSchema = false)
abstract class ElTiempoDatabase : RoomDatabase() {
    abstract fun cachedForecastDao(): CachedForecastDao
}
