package com.example.eltiempo.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

/** Activar o desactivar el aviso de lluvia (interfaz para poder probar el ViewModel). */
interface RainAlerts {
    /** true mientras la tarea periódica está programada. */
    val enabled: Flow<Boolean>
    fun enable()
    fun disable()
}

/**
 * Programa la comprobación de lluvia con WorkManager. El propio WorkManager
 * guarda si está programada, así que no hace falta guardarlo aparte.
 */
class WorkManagerRainAlerts(context: Context) : RainAlerts {

    private val workManager = WorkManager.getInstance(context)

    override val enabled: Flow<Boolean> =
        workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME)
            .map { infos -> infos.any { !it.state.isFinished } }

    override fun enable() {
        val request = PeriodicWorkRequestBuilder<RainCheckWorker>(REPEAT_HOURS, TimeUnit.HOURS)
            // Solo se ejecuta con conexión: sin red no podría descargar la previsión
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        // Trabajo único con KEEP: si ya está programado no se duplica ni se reinicia
        workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun disable() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    companion object {
        const val WORK_NAME = "rain_check"

        /** Cada 6 horas. WorkManager no admite periodos menores de 15 minutos. */
        const val REPEAT_HOURS = 6L
    }
}
