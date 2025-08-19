package com.eduvf.ubicar.ui.notifications

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eduvf.ubicar.R
import com.eduvf.ubicar.data.local.AppDatabase
import com.eduvf.ubicar.data.repository.NotificationRepositoryImpl
import com.eduvf.ubicar.domain.repository.NotificationRepository
import com.eduvf.ubicar.domain.usecase.GetNotificationsUseCase
import com.eduvf.ubicar.ui.notifications.state.NotificationScreenEvent
import com.eduvf.ubicar.ui.notifications.state.NotificationScreenState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val application: Application,
    private val getNotificationsUseCase: GetNotificationsUseCase,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<NotificationScreenState>(NotificationScreenState.Loading)
    val uiState: StateFlow<NotificationScreenState> = _uiState.asStateFlow()

    init {
        loadNotifications()
    }

    private fun loadNotifications() {
        viewModelScope.launch {
            val currentSuccessState = _uiState.value as? NotificationScreenState.Success
            if (_uiState.value !is NotificationScreenState.Success) {
                _uiState.value = NotificationScreenState.Loading
            }

            getNotificationsUseCase()
                .flowOn(Dispatchers.IO)
                .catch { e ->
                    val prefix = application.getString(R.string.error_loading_notifications_prefix)
                    _uiState.value = NotificationScreenState.Error("$prefix ${e.localizedMessage}")
                }
                .collect { notifications ->
                    val currentShowClearAll = currentSuccessState?.showClearAllConfirmDialog ?: false
                    val currentShowDeleteSingleId = currentSuccessState?.showDeleteSingleConfirmDialogForId

                    if (notifications.isEmpty()) {
                        _uiState.value = NotificationScreenState.Empty
                    } else {
                        val finalShowDeleteSingleId = if (notifications.any { it.id == currentShowDeleteSingleId }) {
                            currentShowDeleteSingleId
                        } else {
                            null
                        }
                        _uiState.value = NotificationScreenState.Success(
                            notifications = notifications,
                            showClearAllConfirmDialog = currentShowClearAll,
                            showDeleteSingleConfirmDialogForId = finalShowDeleteSingleId
                        )
                    }
                }
        }
    }

    fun onEvent(event: NotificationScreenEvent) {
        val currentStateValue = _uiState.value

        when (event) {
            NotificationScreenEvent.RefreshNotifications -> loadNotifications()

            is NotificationScreenEvent.RequestDeleteSingleNotification -> {
                if (currentStateValue is NotificationScreenState.Success) {
                    _uiState.value = currentStateValue.copy(showDeleteSingleConfirmDialogForId = event.notificationId)
                }
            }
            NotificationScreenEvent.ConfirmDeleteSingleNotification -> {
                if (currentStateValue is NotificationScreenState.Success && currentStateValue.showDeleteSingleConfirmDialogForId != null) {
                    val notificationIdToDelete = currentStateValue.showDeleteSingleConfirmDialogForId
                    viewModelScope.launch(Dispatchers.IO) {
                        notificationRepository.deleteNotificationById(notificationIdToDelete)
                    }
                    _uiState.value = currentStateValue.copy(showDeleteSingleConfirmDialogForId = null)
                }
            }
            NotificationScreenEvent.DismissDeleteSingleNotificationDialog -> {
                if (currentStateValue is NotificationScreenState.Success) {
                    _uiState.value = currentStateValue.copy(showDeleteSingleConfirmDialogForId = null)
                }
            }
            NotificationScreenEvent.ClearAllNotificationsClicked -> {
                if (currentStateValue is NotificationScreenState.Success && currentStateValue.notifications.isNotEmpty()) {
                    _uiState.value = currentStateValue.copy(showClearAllConfirmDialog = true)
                }
            }
            NotificationScreenEvent.ConfirmClearAllNotifications -> {
                if (currentStateValue is NotificationScreenState.Success) {
                    _uiState.value = currentStateValue.copy(showClearAllConfirmDialog = false)
                }
                viewModelScope.launch(Dispatchers.IO) {
                    notificationRepository.clearAllNotifications()
                }
            }
            NotificationScreenEvent.DismissClearAllConfirmDialog -> {
                if (currentStateValue is NotificationScreenState.Success) {
                    _uiState.value = currentStateValue.copy(showClearAllConfirmDialog = false)
                }
            }
            is NotificationScreenEvent.MarkNotificationAsRead -> {
                viewModelScope.launch(Dispatchers.IO) {
                    notificationRepository.markAsRead(event.notificationId)
                }
            }
            NotificationScreenEvent.MarkAllNotificationsAsReadClicked -> {
                viewModelScope.launch(Dispatchers.IO) {
                    notificationRepository.markAllAsRead()
                }
            }
            is NotificationScreenEvent.NotificationClicked -> {
                val notification = (currentStateValue as? NotificationScreenState.Success)?.notifications?.find { it.id == event.notificationId }
                if (notification != null && !notification.isRead) {
                    onEvent(NotificationScreenEvent.MarkNotificationAsRead(event.notificationId))
                }
            }
        }
    }

    companion object {
        fun provideFactory(
            application: Application,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(NotificationViewModel::class.java)) {
                    val db = AppDatabase.getDatabase(application.applicationContext)
                    val repo: NotificationRepository = NotificationRepositoryImpl(db.notificationDao())
                    val getNotifications = GetNotificationsUseCase(repo)
                    return NotificationViewModel(application, getNotifications, repo) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}