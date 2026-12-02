/**
 * Mi Rincón Literario
 * Fichero: NotificationHelper.kt
 * Funcionalidad: Texto de cada tipo de notificación y notificaciones del sistema (canal y envío).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.model.TipoNotificacion

object NotificationHelper {
    private const val CHANNEL_ID = "mrl_social"

    fun message(context: Context, n: AppNotification): String = when (n.type) {
        TipoNotificacion.INVITACION_LECTURA -> context.getString(R.string.notif_buddy_invite, n.fromName, n.text)
        TipoNotificacion.INVITACION_GRUPO -> context.getString(R.string.notif_group_invite, n.fromName, n.text)
        TipoNotificacion.ME_GUSTA -> context.getString(R.string.notif_like, n.fromName, n.text)
        TipoNotificacion.RESPUESTA -> context.getString(R.string.notif_reply, n.fromName, n.text)
        TipoNotificacion.ACTIVIDAD_GRUPO -> context.getString(R.string.notif_group_activity, n.fromName, n.text)
        TipoNotificacion.NUEVO_SEGUIDOR -> context.getString(R.string.notif_follower, n.fromName)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    /** Muestra una notificación del sistema si hay permiso (Android 13+ lo pide en tiempo de ejecución). */
    fun show(context: Context, n: AppNotification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(message(context, n))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(n.id.hashCode(), notification)
    }
}
