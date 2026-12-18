package com.example.eltiempo.sensors

import kotlin.math.sqrt

/**
 * Decide si una lectura del acelerómetro es una sacudida.
 * Es lógica pura (sin Android) para poder probarla con tests normales.
 *
 * @param thresholdG fuerza mínima en «g». En reposo el móvil marca ~1 g (la
 *   gravedad); andar o dejarlo en la mesa no pasa de ~2 g, agitarlo sí.
 * @param minIntervalMs tiempo mínimo entre dos sacudidas: una sacudida real son
 *   varias lecturas fuertes seguidas y solo debe contar una vez.
 */
class ShakeDetector(
    private val thresholdG: Float = DEFAULT_THRESHOLD_G,
    private val minIntervalMs: Long = DEFAULT_MIN_INTERVAL_MS
) {
    private var lastShakeMs: Long? = null

    /** x, y, z en m/s² (como los da TYPE_ACCELEROMETER); [timestampMs] en milisegundos. */
    fun isShake(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        val gForce = sqrt(x * x + y * y + z * z) / GRAVITY_EARTH
        if (gForce < thresholdG) return false

        val last = lastShakeMs
        if (last != null && timestampMs - last < minIntervalMs) return false

        lastShakeMs = timestampMs
        return true
    }

    companion object {
        const val DEFAULT_THRESHOLD_G = 2.7f
        const val DEFAULT_MIN_INTERVAL_MS = 1000L
        private const val GRAVITY_EARTH = 9.80665f // igual que SensorManager.GRAVITY_EARTH
    }
}
