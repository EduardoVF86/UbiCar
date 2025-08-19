package com.eduvf.ubicar.ui.notifications.state

import com.eduvf.ubicar.data.local.NotificationEntity

sealed interface NotificationScreenState {
    data object Loading : NotificationScreenState
    data class Success(
        val notifications: List<NotificationEntity>,
        val showClearAllConfirmDialog: Boolean = false,
        val showDeleteSingleConfirmDialogForId: Long? = null
    ) : NotificationScreenState
    data object Empty : NotificationScreenState
    data class Error(val message: String) : NotificationScreenState
}