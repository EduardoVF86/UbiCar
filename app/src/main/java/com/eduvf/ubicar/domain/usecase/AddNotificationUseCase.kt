package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.data.local.NotificationEntity
import com.eduvf.ubicar.domain.repository.NotificationRepository

/**
 * Caso de uso para añadir una nueva notificación a la fuente de datos.
 */
class AddNotificationUseCase(private val notificationRepository: NotificationRepository) {

    /**
     * Ejecuta el caso de uso.
     * @param notification La entidad de notificación a añadir.
     * @return El ID de la notificación insertada.
     */
    suspend operator fun invoke(notification: NotificationEntity): Long {
        return notificationRepository.insertNotification(notification)
    }
}