package com.eduvf.ubicar.data.repository

import com.eduvf.ubicar.data.local.NotificationDao
import com.eduvf.ubicar.data.local.NotificationEntity
import com.eduvf.ubicar.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow

class NotificationRepositoryImpl(
    private val notificationDao: NotificationDao
) : NotificationRepository {

    override fun getAllNotifications(): Flow<List<NotificationEntity>> {
        return notificationDao.getAllNotifications()
    }

    override suspend fun insertNotification(notification: NotificationEntity): Long {
        return notificationDao.insertNotification(notification)
    }

    override suspend fun markAsRead(notificationId: Long) {
        notificationDao.markAsRead(notificationId)
    }

    override suspend fun markAllAsRead() {
        notificationDao.markAllAsRead()
    }

    override suspend fun deleteNotificationById(notificationId: Long) {
        notificationDao.deleteNotificationById(notificationId)
    }

    override suspend fun clearAllNotifications() {
        notificationDao.clearAllNotifications()
    }

    override fun getUnreadNotificationCount(): Flow<Int> {
        return notificationDao.getUnreadNotificationCount()
    }
}