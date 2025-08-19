package com.eduvf.ubicar.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ubicar_app_settings")

class AppSettingsDataStore(private val context: Context) {

    private object PreferenceKeys {
        val BIOMETRIC_AUTHENTICATION_ENABLED = booleanPreferencesKey("biometric_authentication_enabled")
        val SAVE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("save_notifications_enabled")
    }

    val biometricAuthEnabledFlow: Flow<Boolean> = context.appSettingsDataStore.data
        .map { preferences ->
            preferences[PreferenceKeys.BIOMETRIC_AUTHENTICATION_ENABLED] ?: false
        }

    suspend fun setBiometricAuthEnabled(isEnabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferenceKeys.BIOMETRIC_AUTHENTICATION_ENABLED] = isEnabled
        }
    }

    val saveNotificationsEnabledFlow: Flow<Boolean> = context.appSettingsDataStore.data
        .map { preferences ->
            preferences[PreferenceKeys.SAVE_NOTIFICATIONS_ENABLED] ?: true
        }

    suspend fun setSaveNotificationsEnabled(isEnabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferenceKeys.SAVE_NOTIFICATIONS_ENABLED] = isEnabled
        }
    }
}