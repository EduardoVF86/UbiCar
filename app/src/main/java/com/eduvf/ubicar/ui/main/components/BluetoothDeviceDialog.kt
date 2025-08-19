package com.eduvf.ubicar.ui.main.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties // IMPORTANTE: Añadir esta importación
import com.eduvf.ubicar.R

@Composable
fun BluetoothDeviceDialog(
    deviceList: List<Pair<String, String>>,
    onDeviceSelected: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            onDismiss()
        },
        title = { Text(stringResource(R.string.select_bluetooth_device_title)) },
        text = {
            if (deviceList.isEmpty()) {
                Text(stringResource(R.string.no_paired_devices_found))
            } else {
                LazyColumn {
                    items(deviceList) { (deviceName, deviceAddress) ->
                        TextButton(
                            onClick = {
                                onDeviceSelected(deviceName, deviceAddress)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Text(deviceName)
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(stringResource(R.string.cancel_button))
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    )
}