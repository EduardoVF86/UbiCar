package com.eduvf.ubicar.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.eduvf.ubicar.R
import com.eduvf.ubicar.auth.AppAuthStatus
import com.eduvf.ubicar.data.preferences.AppSettingsDataStore
import com.eduvf.ubicar.ui.base.BaseActivity
import com.eduvf.ubicar.ui.details.VehicleDetailsActivity
import com.eduvf.ubicar.ui.main.components.LoadingAuthScreen
import com.eduvf.ubicar.ui.main.components.LockedAppScreen
import com.eduvf.ubicar.ui.main.components.MainScaffoldScreen
import com.eduvf.ubicar.ui.theme.UbiCarTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.Executor

private enum class MainActivityUiState {
    INITIAL_LOADING,
    AUTH_PROMPT_PENDING,
    AUTH_FAILED,
    UNLOCKED
}

class MainActivity : BaseActivity() {

    private val mainViewModel: MainViewModel by viewModels { MainViewModel.provideFactory(application) }
    private lateinit var appSettingsDataStore: AppSettingsDataStore

    private lateinit var executor: Executor
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    private var mainActivityUiState by mutableStateOf(MainActivityUiState.INITIAL_LOADING)

    private var canUseBiometricsHardware by mutableStateOf(false)


    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d("MainActivity_Perms", "Permiso POST_NOTIFICATIONS concedido.")
        } else {
            Log.w("MainActivity_Perms", "Permiso POST_NOTIFICATIONS denegado.")
        }
        performInitialAppSetup()
    }

    private fun askNotificationPermissionOrProceed() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            Log.d("MainActivity_Perms", "Permiso POST_NOTIFICATIONS ya estaba concedido.")
            performInitialAppSetup()
        } else {
            Log.i("MainActivity_Perms", "Solicitando permiso POST_NOTIFICATIONS.")
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun performInitialAppSetup() {
        if (mainActivityUiState != MainActivityUiState.AUTH_PROMPT_PENDING) {
            mainActivityUiState = MainActivityUiState.INITIAL_LOADING
        }

        lifecycleScope.launch {
            val biometricsEnabledBySetting = appSettingsDataStore.biometricAuthEnabledFlow.first()

            if (!biometricsEnabledBySetting) {
                Log.d("MainActivity_Auth", "Biometría desactivada por configuración. Acceso concedido.")
                AppAuthStatus.setUnlocked(true)
                AppAuthStatus.lastBackgroundedTimestamp = 0L
                mainActivityUiState = MainActivityUiState.UNLOCKED
            } else {
                checkHardwareAndPromptUser()
            }
        }
    }

    private fun checkHardwareAndPromptUser() {
        val biometricManager = BiometricManager.from(this)
        val authenticators = BIOMETRIC_STRONG or DEVICE_CREDENTIAL

        when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS, BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                Log.d("MainActivity_Auth", "Hardware biométrico/credenciales disponibles. Mostrando prompt.")
                canUseBiometricsHardware = true
                if (!AppAuthStatus.isUnlocked) {
                    mainActivityUiState = MainActivityUiState.AUTH_PROMPT_PENDING
                    biometricPrompt.authenticate(promptInfo)
                } else {
                    Log.d("MainActivity_Auth", "AppAuthStatus ya está desbloqueado, no se muestra prompt.")
                    mainActivityUiState = MainActivityUiState.UNLOCKED
                }
            }
            else -> {
                Log.w("MainActivity_Auth", "Biometría/Credenciales no disponibles. Accediendo directamente (tratado como desactivado).")
                Toast.makeText(this, getString(R.string.biometric_error_unavailable_skipping), Toast.LENGTH_LONG).show()
                canUseBiometricsHardware = false
                AppAuthStatus.setUnlocked(true)
                AppAuthStatus.lastBackgroundedTimestamp = 0L
                mainActivityUiState = MainActivityUiState.UNLOCKED
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appSettingsDataStore = AppSettingsDataStore(applicationContext)
        executor = ContextCompat.getMainExecutor(this)

        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Log.e("MainActivity_Auth", "Error de autenticación: $errorCode - $errString")

                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_TIMEOUT) {
                        Toast.makeText(applicationContext, getString(R.string.biometric_auth_cancelled_or_failed) + " ($errString)", Toast.LENGTH_SHORT).show()
                    }

                    AppAuthStatus.setUnlocked(false)
                    mainActivityUiState = MainActivityUiState.AUTH_FAILED

                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_LOCKOUT ||
                        errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT) {

                        if (errorCode == BiometricPrompt.ERROR_LOCKOUT || errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT) {
                            finish()
                        }
                    }
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    Log.i("MainActivity_Auth", "Autenticación exitosa!")
                    Toast.makeText(applicationContext, getString(R.string.biometric_auth_succeeded), Toast.LENGTH_SHORT).show()
                    AppAuthStatus.setUnlocked(true)
                    AppAuthStatus.lastBackgroundedTimestamp = 0L
                    mainActivityUiState = MainActivityUiState.UNLOCKED
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Log.w("MainActivity_Auth", "Autenticación fallida (intento no reconocido).")
                    Toast.makeText(applicationContext, getString(R.string.biometric_auth_failed_unrecognized), Toast.LENGTH_SHORT).show()
                }
            })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_auth_title))
            .setSubtitle(getString(R.string.biometric_auth_subtitle))
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .build()

        setContent {
            UbiCarTheme {
                val biometricSettingFromDataStore by appSettingsDataStore.biometricAuthEnabledFlow.collectAsState(initial = true)

                LaunchedEffect(biometricSettingFromDataStore, mainActivityUiState) {
                    if (mainActivityUiState == MainActivityUiState.UNLOCKED && !biometricSettingFromDataStore) {
                        if (!AppAuthStatus.isUnlocked) AppAuthStatus.setUnlocked(true)
                    }
                    else if (mainActivityUiState != MainActivityUiState.UNLOCKED && mainActivityUiState != MainActivityUiState.INITIAL_LOADING) {
                        val currentSetting = appSettingsDataStore.biometricAuthEnabledFlow.first()
                        if (biometricSettingFromDataStore != currentSetting) {
                            Log.d("MainActivity_Auth", "Configuración de biometría cambiada dinámicamente. Reevaluando.")
                            performInitialAppSetup()
                        }
                    }
                }


                when (mainActivityUiState) {
                    MainActivityUiState.INITIAL_LOADING -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    MainActivityUiState.AUTH_PROMPT_PENDING -> {
                        LoadingAuthScreen()
                    }
                    MainActivityUiState.AUTH_FAILED -> {
                        LockedAppScreen(
                            onRetryAuth = {
                                Log.d("MainActivity_Auth", "Reintentando autenticación desde LockedAppScreen.")
                                lifecycleScope.launch{
                                    if (appSettingsDataStore.biometricAuthEnabledFlow.first() && canUseBiometricsHardware) {
                                        mainActivityUiState = MainActivityUiState.AUTH_PROMPT_PENDING
                                        biometricPrompt.authenticate(promptInfo)
                                    } else {
                                        performInitialAppSetup()
                                    }
                                }
                            },
                            onExitApp = { finish() }
                        )
                    }
                    MainActivityUiState.UNLOCKED -> {
                        MainScaffoldScreen(
                            application = application,
                            mainViewModel = mainViewModel,
                            onNavigateToDetailsActivity = { vehicleId ->
                                val intent = Intent(this, VehicleDetailsActivity::class.java).apply {
                                    putExtra(VehicleDetailsActivity.EXTRA_VEHICLE_ID, vehicleId)
                                }
                                startActivity(intent)
                            }
                        )
                    }
                }
            }
        }
        askNotificationPermissionOrProceed()
    }

    override fun onResume() {
        super.onResume()

        Log.d("MainActivity_Lifecycle", "onResume: Current State: $mainActivityUiState, AppAuthStatus: ${AppAuthStatus.isUnlocked}")

        if (AppAuthStatus.isUnlocked && mainActivityUiState != MainActivityUiState.UNLOCKED) {
            Log.i("MainActivity_Lifecycle", "onResume: AppAuthStatus está desbloqueado. Sincronizando MainActivityUiState a UNLOCKED.")
            mainActivityUiState = MainActivityUiState.UNLOCKED
            return
        }

        if (!AppAuthStatus.isUnlocked &&
            (mainActivityUiState == MainActivityUiState.AUTH_FAILED || mainActivityUiState == MainActivityUiState.AUTH_PROMPT_PENDING)) {
            lifecycleScope.launch {
                val biometricsEnabledBySetting = appSettingsDataStore.biometricAuthEnabledFlow.first()
                if (biometricsEnabledBySetting && canUseBiometricsHardware) {
                    Log.d("MainActivity_Lifecycle", "onResume: App bloqueada, biometría activada. Reintentando prompt.")
                    mainActivityUiState = MainActivityUiState.AUTH_PROMPT_PENDING
                    biometricPrompt.authenticate(promptInfo)
                } else if (!biometricsEnabledBySetting) {
                    Log.d("MainActivity_Lifecycle", "onResume: App bloqueada, pero biometría ahora desactivada. Desbloqueando.")
                    AppAuthStatus.setUnlocked(true)
                    mainActivityUiState = MainActivityUiState.UNLOCKED
                }
            }
        }
    }

    override fun onAuthTimeoutExpired() {
        Log.i("MainActivity_Lifecycle", "onAuthTimeoutExpired: Timeout detectado por BaseActivity. Reiniciando flujo de autenticación.")
        mainActivityUiState = MainActivityUiState.INITIAL_LOADING
        performInitialAppSetup()
    }
}