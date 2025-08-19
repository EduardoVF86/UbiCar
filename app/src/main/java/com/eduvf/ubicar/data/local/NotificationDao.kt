package com.eduvf.ubicar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    /**
     * Inserta una nueva notificación en la base de datos.
     * Si ya existe una notificación con el mismo ID (aunque es improbable con autoGenerate),
     * la reemplazará.
     *
     * @param notification  La entidad de notificación a insertar.
     * @return              El ID de la fila de la notificación insertada.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    /**
     * Obtiene todas las notificaciones de la base de datos, ordenadas por fecha y hora
     * de forma descendente (las más recientes primero).
     *
     * @return  Un Flow que emite la lista de todas las notificaciones.
     */
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    /**
     * Marca una notificación específica como leída.
     *
     * @param notificationId    El ID de la notificación a marcar como leída.
     */
    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markAsRead(notificationId: Long)

    /**
     * Marca todas las notificaciones como leídas.
     */
    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllAsRead()

    /**
     * Elimina una notificación específica por su ID.
     * @param notificationId El ID de la notificación a eliminar.
     */
    @Query("DELETE FROM notifications WHERE id = :notificationId")
    suspend fun deleteNotificationById(notificationId: Long)

    /**
     * Elimina todas las notificaciones de la base de datos.
     */
    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()

    /**
     * Obtiene la cantidad de notificaciones no leídas.
     * @return Un Flow que emite el número de notificaciones no leídas.
     */
    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun getUnreadNotificationCount(): Flow<Int>
}