package com.eduvf.ubicar.ui.details

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.eduvf.ubicar.R
import com.eduvf.ubicar.auth.AppAuthStatus
import com.eduvf.ubicar.data.local.AppDatabase
import com.eduvf.ubicar.data.preferences.AppSettingsDataStore
import com.eduvf.ubicar.ui.base.BaseActivity
import com.eduvf.ubicar.ui.details.components.VehicleDetailsContent
import com.eduvf.ubicar.ui.details.state.VehicleDetailsState
import com.eduvf.ubicar.ui.theme.UbiCarTheme
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.OnMapsSdkInitializedCallback
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.Executor


private enum class VehicleDetailsAuthStatus {
    CHECKING,
    AUTH_REQUIRED_PROMPT_PENDING,
    GRANTED,
    DENIED
}

class VehicleDetailsActivity : BaseActivity(), OnMapsSdkInitializedCallback {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentVehicleId: Long = 0L

    private val viewModel: VehicleDetailsViewModel by viewModels {
        val dao = AppDatabase.getDatabase(applicationContext).vehicleDao()
        VehicleDetailsViewModel.provideFactory(application, dao, currentVehicleId)
    }

    private var mapsSdkInitialized by mutableStateOf(false)
    private var mapsRendererResult: MapsInitializer.Renderer? by mutableStateOf(null)
    private var shortcutActionHandledForCurrentIntent = false

    private lateinit var appSettingsDataStore: AppSettingsDataStore
    private lateinit var localExecutor: Executor
    private lateinit var localBiometricPrompt: BiometricPrompt
    private lateinit var localPromptInfo: BiometricPrompt.PromptInfo
    private var authStatus by mutableStateOf(VehicleDetailsAuthStatus.CHECKING)


    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
            permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)
        ) {
            fetchLocationAndUpdateMap()
        } else {
            showPermissionDeniedMessage()
        }
    }

    companion object {
        const val EXTRA_VEHICLE_ID = "vehicle_id"
        internal const val MAP_UPDATE_TAG = "VehicleDetailsMap"
        const val ACTION_UPDATE_LOCATION_FROM_SHORTCUT = "com.eduvf.ubicar.action.UPDATE_LOCATION_FROM_SHORTCUT"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState) // Llama al onCreate de BaseActivity
        WindowCompat.setDecorFitsSystemWindows(window, false)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        currentVehicleId = intent.getLongExtra(EXTRA_VEHICLE_ID, 0L)

        if (intent.action == ACTION_UPDATE_LOCATION_FROM_SHORTCUT) {
            shortcutActionHandledForCurrentIntent = false
        }

        if (currentVehicleId == 0L) {
            Toast.makeText(this, getString(R.string.error_vehicle_not_found), Toast.LENGTH_LONG).show()
            finish()
            return
        }

        appSettingsDataStore = AppSettingsDataStore(applicationContext)
        localExecutor = ContextCompat.getMainExecutor(this)
        setupLocalBiometricPrompt()

        if (authStatus == VehicleDetailsAuthStatus.CHECKING) {
            lifecycleScope.launch {
                checkAuthStatusAndProceed()
            }
        }


        MapsInitializer.initialize(applicationContext, MapsInitializer.Renderer.LATEST, this)

        setContent {
            val useDarkTheme = isSystemInDarkTheme()

            LaunchedEffect(useDarkTheme) {
                val window = this@VehicleDetailsActivity.window
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }

            UbiCarTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (authStatus) {
                        VehicleDetailsAuthStatus.CHECKING, VehicleDetailsAuthStatus.AUTH_REQUIRED_PROMPT_PENDING -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        VehicleDetailsAuthStatus.GRANTED -> {
                            if (mapsSdkInitialized) {
                                VehicleDetailsContent(
                                    viewModel = viewModel,
                                    onUpdateLocationClick = {
                                        val currentShortcutFlagState = shortcutActionHandledForCurrentIntent
                                        shortcutActionHandledForCurrentIntent = true
                                        checkLocationPermissionsAndUpdateMap()
                                        shortcutActionHandledForCurrentIntent = currentShortcutFlagState
                                    },
                                    onGetDirectionsClick = { handleGetDirectionsClick() },
                                    onBackClicked = { finish() },
                                    onShareLocationClick = { handleShareVehicleLocation() },
                                    showToast = ::showToast
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                        VehicleDetailsAuthStatus.DENIED -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(stringResource(R.string.auth_denied_details_view_message))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onAuthTimeoutExpired() {
        Log.i(MAP_UPDATE_TAG, "onAuthTimeoutExpired: Timeout detectado por BaseActivity. Reiniciando flujo de autenticación para VehicleDetails.")
        authStatus = VehicleDetailsAuthStatus.CHECKING
        lifecycleScope.launch {
            checkAuthStatusAndProceed()
        }
    }

    private suspend fun checkAuthStatusAndProceed() {
        val biometricsEnabledInSettings = appSettingsDataStore.biometricAuthEnabledFlow.first()
        val isAppGloballyUnlocked = AppAuthStatus.isUnlocked

        if (biometricsEnabledInSettings && !isAppGloballyUnlocked) {
            val biometricManager = BiometricManager.from(this)
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            when (biometricManager.canAuthenticate(authenticators)) {
                BiometricManager.BIOMETRIC_SUCCESS, BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                    authStatus = VehicleDetailsAuthStatus.AUTH_REQUIRED_PROMPT_PENDING
                    localBiometricPrompt.authenticate(localPromptInfo)
                }
                else -> {
                    Toast.makeText(applicationContext, getString(R.string.biometric_auth_not_available_details), Toast.LENGTH_LONG).show()
                    authStatus = VehicleDetailsAuthStatus.DENIED
                    finish()
                }
            }
        } else {
            AppAuthStatus.setUnlocked(true)
            AppAuthStatus.lastBackgroundedTimestamp = 0L
            authStatus = VehicleDetailsAuthStatus.GRANTED
            handleIntentAction(intent)
        }
    }

    private fun setupLocalBiometricPrompt() {
        localBiometricPrompt = BiometricPrompt(this, localExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Log.e(MAP_UPDATE_TAG, "Biometric Auth Error (Details): $errorCode - $errString")
                    Toast.makeText(applicationContext, getString(R.string.biometric_auth_failed_details_exit), Toast.LENGTH_SHORT).show()
                    AppAuthStatus.setUnlocked(false)
                    AppAuthStatus.lastBackgroundedTimestamp = 0L
                    authStatus = VehicleDetailsAuthStatus.DENIED
                    finish()
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    Log.i(MAP_UPDATE_TAG, "Biometric Auth Succeeded (Details)")
                    AppAuthStatus.setUnlocked(true)
                    AppAuthStatus.lastBackgroundedTimestamp = 0L
                    authStatus = VehicleDetailsAuthStatus.GRANTED
                    handleIntentAction(intent)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Log.w(MAP_UPDATE_TAG, "Biometric Auth Failed (Details)")
                }
            })

        localPromptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_auth_title_details))
            .setSubtitle(getString(R.string.biometric_auth_subtitle_details))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentVehicleId = intent.getLongExtra(EXTRA_VEHICLE_ID, 0L)

        if (intent.action == ACTION_UPDATE_LOCATION_FROM_SHORTCUT) {
            shortcutActionHandledForCurrentIntent = false
        }
        authStatus = VehicleDetailsAuthStatus.CHECKING
        lifecycleScope.launch {
            checkAuthStatusAndProceed()
        }
    }

    private fun handleIntentAction(intent: Intent) {
        if (authStatus != VehicleDetailsAuthStatus.GRANTED) {
            return
        }
        if (intent.action == ACTION_UPDATE_LOCATION_FROM_SHORTCUT) {
            Log.d(MAP_UPDATE_TAG, "handleIntentAction: Shortcut intent received. AuthStatus: $authStatus, HandledFlag: $shortcutActionHandledForCurrentIntent")
            if (!shortcutActionHandledForCurrentIntent) {
                if (mapsSdkInitialized) {
                    Log.d(MAP_UPDATE_TAG, "handleIntentAction: Maps SDK ready, calling checkLocationPermissionsAndUpdateMap for shortcut.")
                    checkLocationPermissionsAndUpdateMap()
                    shortcutActionHandledForCurrentIntent = true
                } else {
                    Log.w(MAP_UPDATE_TAG, "SDK de mapas no inicializado aún al manejar intent para shortcut. Se reintentará en onMapsSdkInitialized.")
                }
            }
        }
    }

    override fun onMapsSdkInitialized(renderer: MapsInitializer.Renderer) {
        mapsRendererResult = renderer
        mapsSdkInitialized = true

        if (authStatus != VehicleDetailsAuthStatus.GRANTED) {
            return
        }
        if (this.intent.action == ACTION_UPDATE_LOCATION_FROM_SHORTCUT) {
            Log.d(MAP_UPDATE_TAG, "onMapsSdkInitialized: Shortcut intent active. AuthStatus: $authStatus, HandledFlag: $shortcutActionHandledForCurrentIntent")
            if (!shortcutActionHandledForCurrentIntent) {
                Log.d(MAP_UPDATE_TAG, "onMapsSdkInitialized: Action not handled yet, calling checkLocationPermissionsAndUpdateMap for shortcut.")
                checkLocationPermissionsAndUpdateMap()
                shortcutActionHandledForCurrentIntent = true
            }
        }
    }

    private fun handleGetDirectionsClick() {
        lifecycleScope.launch {
            val currentState = viewModel.vehicleDetailsState.value
            if (currentState is VehicleDetailsState.Success) {
                val vehicle = currentState.vehicle
                if (vehicle.latitude != null && vehicle.longitude != null) {
                    val gmmIntentUri = Uri.parse("google.navigation:q=${vehicle.latitude},${vehicle.longitude}&mode=w")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).setPackage("com.google.android.apps.maps")
                    try {
                        startActivity(mapIntent)
                    } catch (e: ActivityNotFoundException) {
                        showToast(getString(R.string.Maps_not_installed))
                    }
                } else {
                    showToast(getString(R.string.vehicle_location_not_available))
                }
            } else {
                showToast(getString(R.string.waiting_for_vehicle_details))
            }
        }
    }

    private fun handleShareVehicleLocation() {
        val currentState = viewModel.vehicleDetailsState.value
        if (currentState is VehicleDetailsState.Success) {
            val vehicle = currentState.vehicle
            if (vehicle.latitude != null && vehicle.longitude != null) {
                val gmapsLink = "https://maps.google.com/?q=${vehicle.latitude},${vehicle.longitude}"
                val vehicleName = vehicle.name

                val shareSubject = getString(R.string.share_vehicle_location_subject, vehicleName)
                val shareMessage = getString(R.string.share_vehicle_location_message, vehicleName, gmapsLink)

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                    putExtra(Intent.EXTRA_TEXT, shareMessage)
                }
                startActivity(Intent.createChooser(shareIntent, getString(R.string.share_location_via)))
            } else {
                showToast(getString(R.string.cannot_share_location_no_data))
            }
        } else {
            showToast(getString(R.string.cannot_share_location_no_data))
        }
    }


    private fun checkLocationPermissionsAndUpdateMap() {
        Log.d(MAP_UPDATE_TAG, "checkLocationPermissionsAndUpdateMap llamado.")
        when {
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                fetchLocationAndUpdateMap()
            }
            else -> {
                locationPermissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchLocationAndUpdateMap() {
        Log.d(MAP_UPDATE_TAG, "fetchLocationAndUpdateMap: Solicitando última ubicación conocida.")
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.updateVehicleLocation(location.latitude, location.longitude)
                } else {
                    showErrorFetchingLocation()
                }
            }
            .addOnFailureListener { e ->
                Log.e(MAP_UPDATE_TAG, "fetchLocationAndUpdateMap: Error al obtener ubicación.", e)
                showErrorFetchingLocation()
            }
    }

    private fun showPermissionDeniedMessage() {
        if (!ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
            Toast.makeText(this, getString(R.string.location_permission_denied_permanently_toast), Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, getString(R.string.location_permission_denied), Toast.LENGTH_LONG).show()
        }
    }

    private fun showErrorFetchingLocation() {
        Toast.makeText(this, getString(R.string.error_fetching_location), Toast.LENGTH_SHORT).show()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}