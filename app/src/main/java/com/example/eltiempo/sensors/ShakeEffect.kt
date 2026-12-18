package com.example.eltiempo.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/** true si el dispositivo tiene acelerómetro. */
fun hasAccelerometer(context: Context): Boolean =
    context.getSystemService(SensorManager::class.java)
        ?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

/**
 * Escucha el acelerómetro solo mientras la pantalla está en primer plano:
 * se registra en onResume y se quita en onPause, para no gastar batería
 * con la app en segundo plano. Si no hay acelerómetro no hace nada.
 */
@Composable
fun ShakeEffect(onShake: () -> Unit) {
    val context = LocalContext.current
    val currentOnShake by rememberUpdatedState(onShake)

    LifecycleResumeEffect(Unit) {
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val detector = ShakeDetector()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                // event.timestamp va en nanosegundos
                if (detector.isShake(x, y, z, event.timestamp / 1_000_000)) currentOnShake()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accelerometer != null) {
            // SENSOR_DELAY_UI: unas 15 lecturas por segundo, de sobra para una sacudida
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        onPauseOrDispose { sensorManager?.unregisterListener(listener) }
    }
}
