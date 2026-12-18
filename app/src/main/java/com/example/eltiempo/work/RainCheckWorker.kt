package com.example.eltiempo.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.eltiempo.ElTiempoApplication
import com.example.eltiempo.MainActivity
import com.example.eltiempo.R
import com.example.eltiempo.data.WeatherError
import com.example.eltiempo.data.WeatherResult
import com.example.eltiempo.data.model.DailyForecast
import com.example.eltiempo.data.model.Forecast

/**
 * Tarea en segundo plano: vuelve a pedir la previsión del último sitio consultado
 * (así la caché queda al día) y avisa si mañana va a llover.
 */
class RainCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as ElTiempoApplication).container.weatherRepository
        val place = repository.cachedForecast() ?: return Result.success() // aún no se ha consultado nada

        return when (val result = repository.getForecast(place.city, place.latitude, place.longitude, place.forecast.unit)) {
            is WeatherResult.Success -> {
                rainyTomorrow(result.data)?.let { showNotification(place.city, it.rainProbability) }
                Result.success()
            }
            // Fallos pasajeros de red: WorkManager lo reintentará más tarde
            is WeatherResult.Failure -> when (result.error) {
                WeatherError.NO_CONNECTION, WeatherError.TIMEOUT,
                WeatherError.SERVER, WeatherError.CONNECTION -> Result.retry()
                else -> Result.success()
            }
        }
    }

    private fun showNotification(city: String?, rainProbability: Int) {
        // Android 13+: sin permiso no se puede notificar (y notify lanzaría SecurityException)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val context = applicationContext
        // Intent explícito: abre MainActivity de esta app y de ninguna otra
        val openApp = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, openApp, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val place = city ?: context.getString(R.string.tu_ubicacion)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_rain)
            .setContentTitle(context.getString(R.string.notif_titulo))
            .setContentText(context.getString(R.string.notif_texto, rainProbability, place))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true) // desaparece al tocarla
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "rain_alerts"
        private const val NOTIFICATION_ID = 1

        /** Se avisa si mañana la probabilidad de lluvia llega a este valor (%). */
        const val RAIN_THRESHOLD = 60

        /** El día de mañana si va a llover; null si no (o si no hay datos de mañana). */
        fun rainyTomorrow(forecast: Forecast): DailyForecast? =
            forecast.days.getOrNull(1)?.takeIf { it.rainProbability >= RAIN_THRESHOLD }

        /** El canal se crea al arrancar la app; crearlo otra vez no hace nada. */
        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_canal_nombre),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.notif_canal_descripcion) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
