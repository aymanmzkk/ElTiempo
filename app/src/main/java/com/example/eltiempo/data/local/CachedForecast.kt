package com.example.eltiempo.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    val updatedAtMillis: Long,
    /** Unidad de las temperaturas guardadas ("celsius" o "fahrenheit"). Añadida en la versión 2. */
    @ColumnInfo(defaultValue = "celsius") val unit: String
)

@Dao
interface CachedForecastDao {
    @Query("SELECT * FROM cached_forecast WHERE id = 0")
    suspend fun get(): CachedForecastEntity?

    /** Inserta o, si ya existe la fila, la reemplaza. */
    @Upsert
    suspend fun save(forecast: CachedForecastEntity)
}

// exportSchema = false: la única migración es la de abajo, escrita a mano
@Database(entities = [CachedForecastEntity::class], version = 2, exportSchema = false)
abstract class ElTiempoDatabase : RoomDatabase() {
    abstract fun cachedForecastDao(): CachedForecastDao
}

/** v1 -> v2: nueva columna «unit». Así quien ya tenía la app no pierde la previsión guardada. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cached_forecast ADD COLUMN unit TEXT NOT NULL DEFAULT 'celsius'")
    }
}
