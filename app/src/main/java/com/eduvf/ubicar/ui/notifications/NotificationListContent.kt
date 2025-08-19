package com.eduvf.ubicar.ui.notifications

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eduvf.ubicar.R
import com.eduvf.ubicar.ui.common.ErrorView
import com.eduvf.ubicar.ui.common.ReusableDeleteConfirmationDialog
import com.eduvf.ubicar.ui.historicalmap.HistoricalLocationActivity
import com.eduvf.ubicar.ui.notifications.components.NotificationItem
import com.eduvf.ubicar.ui.notifications.state.NotificationScreenEvent
import com.eduvf.ubicar.ui.notifications.state.NotificationScreenState


@Composable
fun NotificationListContent(
    notificationViewModel: NotificationViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by notificationViewModel.uiState.collectAsState()
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        when (val state = uiState) {
            NotificationScreenState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            NotificationScreenState.Empty -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(id = R.string.notifications_empty_state))
                }
            }
            is NotificationScreenState.Error -> {
                ErrorView(message = state.message, modifier = Modifier.align(Alignment.Center).padding(16.dp))
            }
            is NotificationScreenState.Success -> {
                if (state.showClearAllConfirmDialog) {
                    ReusableDeleteConfirmationDialog(
                        title = stringResource(R.string.confirm_clear_all_notifications_title),
                        message = stringResource(R.string.confirm_clear_all_notifications_message),
                        onConfirm = {
                            notificationViewModel.onEvent(NotificationScreenEvent.ConfirmClearAllNotifications)
                        },
                        onDismiss = {
                            notificationViewModel.onEvent(NotificationScreenEvent.DismissClearAllConfirmDialog)
                        },
                    )
                }

                if (state.showDeleteSingleConfirmDialogForId != null) {
                    ReusableDeleteConfirmationDialog(
                        title = stringResource(R.string.confirm_delete_single_notification_title),
                        message = stringResource(R.string.confirm_delete_single_notification_message),
                        onConfirm = {
                            notificationViewModel.onEvent(NotificationScreenEvent.ConfirmDeleteSingleNotification)
                        },
                        onDismiss = {
                            notificationViewModel.onEvent(NotificationScreenEvent.DismissDeleteSingleNotificationDialog)
                        }
                    )
                }

                if (state.notifications.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(id = R.string.notifications_empty_state))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(state.notifications, key = { it.id }) { notificationEntity ->
                            NotificationItem(
                                notification = notificationEntity,
                                onNotificationClicked = { clickedNotificationId, _ ->
                                    if (!notificationEntity.isRead) {
                                        notificationViewModel.onEvent(
                                            NotificationScreenEvent.MarkNotificationAsRead(clickedNotificationId)
                                        )
                                    }
                                    val intent = Intent(context, HistoricalLocationActivity::class.java).apply {
                                        putExtra(HistoricalLocationActivity.EXTRA_LATITUDE, notificationEntity.latitude)
                                        putExtra(HistoricalLocationActivity.EXTRA_LONGITUDE, notificationEntity.longitude)
                                        putExtra(HistoricalLocationActivity.EXTRA_VEHICLE_NAME, notificationEntity.vehicleName)
                                        putExtra(HistoricalLocationActivity.EXTRA_TIMESTAMP, notificationEntity.timestamp)
                                    }
                                    context.startActivity(intent)
                                },
                                onDeleteClicked = { notificationId ->
                                    notificationViewModel.onEvent(NotificationScreenEvent.RequestDeleteSingleNotification(notificationId))
                                },
                                onToggleReadStatus = { notificationId ->
                                    notificationViewModel.onEvent(NotificationScreenEvent.MarkNotificationAsRead(notificationId))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}