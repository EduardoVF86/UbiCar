package com.eduvf.ubicar.ui.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eduvf.ubicar.data.preferences.AppSettingsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class SettingsViewModel(
    application: Application,
    private val appSettingsDataStore: AppSettingsDataStore
) : AndroidViewModel(application) {

    private val _isBiometricAuthEnabled = MutableStateFlow(true)
    val isBiometricAuthEnabled: StateFlow<Boolean> = _isBiometricAuthEnabled.asStateFlow()

    private val _isSaveNotificationsEnabled = MutableStateFlow(true)
    val isSaveNotificationsEnabled: StateFlow<Boolean> = _isSaveNotificationsEnabled.asStateFlow()

    init {
        viewModelScope.launch {
            appSettingsDataStore.biometricAuthEnabledFlow
                .catch { exception ->
                    Log.e("SettingsViewModel", "Error al leer preferencia de biometría de DataStore", exception)
                }
                .collect { storedValue ->
                    _isBiometricAuthEnabled.value = storedValue
                }
        }

        viewModelScope.launch {
            appSettingsDataStore.saveNotificationsEnabledFlow
                .catch { exception ->
                    Log.e("SettingsViewModel", "Error al leer preferencia de guardar notificaciones de DataStore", exception)
                }
                .collect { storedValue ->
                    _isSaveNotificationsEnabled.value = storedValue
                }
        }
    }

    fun updateBiometricAuthPreference(isEnabled: Boolean) {
        viewModelScope.launch {
            try {
                appSettingsDataStore.setBiometricAuthEnabled(isEnabled)
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Error al guardar preferencia de biometría en DataStore", e)
            }
        }
    }

    fun updateSaveNotificationsPreference(isEnabled: Boolean) {
        viewModelScope.launch {
            try {
                appSettingsDataStore.setSaveNotificationsEnabled(isEnabled)
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Error al guardar preferencia de guardar notificaciones en DataStore", e)
            }
        }
    }

    companion object {
        fun provideFactory(
            application: Application
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    val dataStore = AppSettingsDataStore(application.applicationContext)
                    return SettingsViewModel(application, dataStore) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
    }
}