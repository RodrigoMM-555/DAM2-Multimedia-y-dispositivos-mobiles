package com.rodrigomm.apptiempo.work

import android.Manifest
import android.annotation.SuppressLint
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
import com.rodrigomm.apptiempo.MainActivity
import com.rodrigomm.apptiempo.R

private const val CHANNEL_ID = "rain_alerts"
private const val NOTIFICATION_ID = 1 // id fijo: un aviso nuevo sustituye al anterior

// Antes de Android 13 las notificaciones no piden permiso.
fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

object RainNotifier {

    @SuppressLint("MissingPermission") // el permiso se comprueba justo debajo
    fun notifyRain(context: Context, place: String?, probability: Int) {
        val manager = NotificationManagerCompat.from(context)
        if (!hasNotificationPermission(context) || !manager.areNotificationsEnabled()) return

        createChannel(context)

        // Intent EXPLÍCITO: nombra la clase concreta que se abre (MainActivity).
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openApp,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val placeName = place ?: context.getString(R.string.share_my_area)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rain_notification)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(context.getString(R.string.notification_text, placeName, probability))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true) // si ya está en la bandeja, se actualiza sin volver a sonar
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    // Desde Android 8 toda notificación necesita un canal. Crearlo varias veces no hace nada.
    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }
}