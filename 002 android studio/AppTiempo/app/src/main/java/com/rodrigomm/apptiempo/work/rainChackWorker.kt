package com.rodrigomm.apptiempo.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rodrigomm.apptiempo.WeatherApp
import com.rodrigomm.apptiempo.data.WeatherException
import java.time.LocalDate
import java.util.concurrent.TimeUnit

// Se avisa si la probabilidad de lluvia de mañana supera este porcentaje.
private const val RAIN_ALERT_THRESHOLD = 60

// Cada cuántas horas se comprueba (el mínimo que admite WorkManager es 15 minutos).
private const val CHECK_INTERVAL_HOURS = 12L

private const val WORK_NAME = "rain_check"

class RainCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as WeatherApp).repository

        // No se pide la ubicación en segundo plano: se usan las coordenadas guardadas.
        val saved = repository.getSavedForecast() ?: return Result.success()

        val forecast = try {
            repository.getForecast(saved.latitude, saved.longitude, saved.forecast.place)
        } catch (e: WeatherException) {
            return Result.retry() // WorkManager lo vuelve a intentar más tarde
        }
        if (forecast == null) return Result.success()

        // Se busca el día por su fecha, no por su posición en la lista.
        val tomorrow = LocalDate.now().plusDays(1)
        val day = forecast.days.firstOrNull { it.date == tomorrow } ?: return Result.success()

        if (day.rainProbability > RAIN_ALERT_THRESHOLD) {
            RainNotifier.notifyRain(applicationContext, forecast.place, day.rainProbability)
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED) // solo con conexión
                .build()

            val request = PeriodicWorkRequestBuilder<RainCheckWorker>(
                CHECK_INTERVAL_HOURS,
                TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            // KEEP: si ya está programado, no se toca ni se duplica.
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}