package com.eduvf.ubicar.ui.notifications.state

sealed interface NotificationScreenEvent {
    data object RefreshNotifications : NotificationScreenEvent
    data class NotificationClicked(val notificationId: Long) : NotificationScreenEvent

    data class RequestDeleteSingleNotification(val notificationId: Long) : NotificationScreenEvent
    data object ConfirmDeleteSingleNotification : NotificationScreenEvent
    data object DismissDeleteSingleNotificationDialog : NotificationScreenEvent

    data class MarkNotificationAsRead(val notificationId: Long) : NotificationScreenEvent
    data object ClearAllNotificationsClicked : NotificationScreenEvent
    data object MarkAllNotificationsAsReadClicked : NotificationScreenEvent
    data object ConfirmClearAllNotifications : NotificationScreenEvent
    data object DismissClearAllConfirmDialog : NotificationScreenEvent
}