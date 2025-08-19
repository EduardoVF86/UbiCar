package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.data.local.NotificationEntity
import com.eduvf.ubicar.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow

class GetNotificationsUseCase(private val notificationRepository: NotificationRepository) {
    /**
     * Obtiene un flujo (Flow) con la lista de todas las notificaciones,
     * ordenadas por fecha y hora de forma descendente (las más recientes primero).
     */
    operator fun invoke(): Flow<List<NotificationEntity>> {
        return notificationRepository.getAllNotifications()
    }
}