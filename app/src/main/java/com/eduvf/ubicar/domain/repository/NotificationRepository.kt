package com.eduvf.ubicar.domain.repository

import com.eduvf.ubicar.data.local.NotificationEntity
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {

    /**
     * Obtiene un flujo con todas las notificaciones, ordenadas por fecha descendente.
     */
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    /**
     * Inserta una nueva notificación en la fuente de datos.
     * @param notification La notificación a insertar.
     * @return El ID de la notificación insertada.
     */
    suspend fun insertNotification(notification: NotificationEntity): Long

    /**
     * Marca una notificación específica como leída.
     * @param notificationId El ID de la notificación a marcar.
     */
    suspend fun markAsRead(notificationId: Long)

    /**
     * Marca todas las notificaciones como leídas.
     */
    suspend fun markAllAsRead()

    /**
     * Elimina una notificación por su ID.
     * @param notificationId El ID de la notificación a eliminar.
     */
    suspend fun deleteNotificationById(notificationId: Long)

    /**
     * Elimina todas las notificaciones.
     */
    suspend fun clearAllNotifications()

    /**
     * Obtiene un flujo con la cantidad de notificaciones no leídas.
     */
    fun getUnreadNotificationCount(): Flow<Int>
}