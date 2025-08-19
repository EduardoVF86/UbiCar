package com.eduvf.ubicar.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eduvf.ubicar.R

@Composable
fun SettingsScreenContent(
    modifier: Modifier = Modifier,
    settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.provideFactory(
            (androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application)
        )
    )
) {
    val biometricAuthEnabledFromDataStore by settingsViewModel.isBiometricAuthEnabled.collectAsState()
    val saveNotificationsEnabledFromDataStore by settingsViewModel.isSaveNotificationsEnabled.collectAsState()

    var localBiometricSwitchState by remember {
        mutableStateOf(biometricAuthEnabledFromDataStore)
    }
    var localSaveNotificationsSwitchState by remember {
        mutableStateOf(saveNotificationsEnabledFromDataStore)
    }

    LaunchedEffect(biometricAuthEnabledFromDataStore) {
        if (localBiometricSwitchState != biometricAuthEnabledFromDataStore) {
            localBiometricSwitchState = biometricAuthEnabledFromDataStore
        }
    }

    LaunchedEffect(saveNotificationsEnabledFromDataStore) {
        if (localSaveNotificationsSwitchState != saveNotificationsEnabledFromDataStore) {
            localSaveNotificationsSwitchState = saveNotificationsEnabledFromDataStore
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_section_security),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val newCheckedState = !localBiometricSwitchState
                    localBiometricSwitchState = newCheckedState
                    settingsViewModel.updateBiometricAuthPreference(newCheckedState)
                }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.setting_enable_biometric_auth),
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(
                checked = localBiometricSwitchState,
                onCheckedChange = { newCheckedState ->
                    localBiometricSwitchState = newCheckedState
                    settingsViewModel.updateBiometricAuthPreference(newCheckedState)
                }
            )
        }
        HorizontalDivider()

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.settings_section_notifications),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val newCheckedState = !localSaveNotificationsSwitchState
                    localSaveNotificationsSwitchState = newCheckedState
                    settingsViewModel.updateSaveNotificationsPreference(newCheckedState)
                }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.setting_enable_save_notifications),
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(
                checked = localSaveNotificationsSwitchState,
                onCheckedChange = { newCheckedState ->
                    localSaveNotificationsSwitchState = newCheckedState
                    settingsViewModel.updateSaveNotificationsPreference(newCheckedState)
                }
            )
        }
        HorizontalDivider()
    }
}