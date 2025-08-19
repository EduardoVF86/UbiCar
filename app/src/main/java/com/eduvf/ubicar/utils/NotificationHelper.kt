package com.eduvf.ubicar.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.eduvf.ubicar.R
import com.eduvf.ubicar.ui.historicalmap.HistoricalLocationActivity

class NotificationHelper(private val context: Context) {

    companion object {
        const val LOCATION_UPDATE_CHANNEL_ID = "ubicar_location_updates_channel"
        const val LOCATION_UPDATE_CHANNEL_NAME = "Actualizaciones de Ubicación"
        const val LOCATION_UPDATE_CHANNEL_DESC = "Notificaciones sobre cambios en la ubicación de vehículos."
        private const val LOCATION_UPDATE_NOTIFICATION_ID_BASE = 10001
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(
            LOCATION_UPDATE_CHANNEL_ID,
            LOCATION_UPDATE_CHANNEL_NAME,
            importance
        ).apply {
            description = LOCATION_UPDATE_CHANNEL_DESC
        }
        val notificationManager: NotificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun showLocationUpdateNotification(
        notificationDbId: Long,
        vehicleId: Long,
        vehicleName: String,
        vehicleMatricula: String,
        messageForNotificationShade: String,
        eventLatitude: Double,
        eventLongitude: Double,
        eventTimestamp: Long
    ) {
        val intent = Intent(context, HistoricalLocationActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(HistoricalLocationActivity.EXTRA_LATITUDE, eventLatitude)
            putExtra(HistoricalLocationActivity.EXTRA_LONGITUDE, eventLongitude)
            putExtra(HistoricalLocationActivity.EXTRA_VEHICLE_NAME, vehicleName)
            // putExtra("extra_vehicle_matricula", vehicleMatricula)
            putExtra(HistoricalLocationActivity.EXTRA_TIMESTAMP, eventTimestamp)
        }
        Log.d("NotificationHelper", "Creando intent para HistoricalLocationActivity: name=$vehicleName, matricula=$vehicleMatricula, lat=$eventLatitude, lng=$eventLongitude, time=$eventTimestamp")

        val pendingIntentRequestCode = notificationDbId.toInt()

        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context,
            pendingIntentRequestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationTitle = context.getString(R.string.notification_title_location_updated_with_plate, vehicleName, vehicleMatricula)

        val builder = NotificationCompat.Builder(context, LOCATION_UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ubicar)
            .setContentTitle(notificationTitle)
            .setContentText(messageForNotificationShade)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val uniqueSystemNotificationId = LOCATION_UPDATE_NOTIFICATION_ID_BASE + vehicleId.toInt() + notificationDbId.toInt()

        with(NotificationManagerCompat.from(context)) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.w("NotificationHelper", "Permiso POST_NOTIFICATIONS no concedido. No se puede mostrar la notificación.")
                return
            }
            try {
                notify(uniqueSystemNotificationId, builder.build())
                Log.d("NotificationHelper", "Notificación del sistema mostrada para vehicleId $vehicleId, notif SYS ID $uniqueSystemNotificationId")
            } catch (e: Exception) {
                Log.e("NotificationHelper", "Error al llamar a notify()", e)
            }
        }
    }
}
