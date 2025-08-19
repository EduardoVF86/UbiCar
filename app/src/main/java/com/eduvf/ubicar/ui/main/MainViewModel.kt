package com.eduvf.ubicar.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eduvf.ubicar.R
import com.eduvf.ubicar.data.local.AppDatabase
import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.data.repository.VehicleRepositoryImpl
import com.eduvf.ubicar.domain.exception.MatriculaAlreadyExistsException
import com.eduvf.ubicar.domain.repository.VehicleRepository
import com.eduvf.ubicar.domain.usecase.AddVehicleUseCase
import com.eduvf.ubicar.domain.usecase.DeleteVehicleUseCase
import com.eduvf.ubicar.domain.usecase.GetVehicleDetailsUseCase
import com.eduvf.ubicar.domain.usecase.GetVehiclesUseCase
import com.eduvf.ubicar.domain.usecase.UpdateVehicleBluetoothIdUseCase
import com.eduvf.ubicar.ui.details.VehicleDetailsActivity
import com.eduvf.ubicar.ui.main.navigation.BottomNavRoutes
import com.eduvf.ubicar.ui.main.navigation.MainScreenRoute
import com.eduvf.ubicar.ui.main.state.MainScreenEvent
import com.eduvf.ubicar.ui.main.state.MainScreenNavigationEvent
import com.eduvf.ubicar.ui.main.state.MainScreenState
import com.eduvf.ubicar.ui.main.state.PendingActionContext
import com.eduvf.ubicar.utils.ValidationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.drawable.Icon as AndroidGraphicsIcon

class MainViewModel(
    private val app: Application,
    private val getVehiclesUseCase: GetVehiclesUseCase,
    private val addVehicleUseCase: AddVehicleUseCase,
    private val deleteVehicleUseCase: DeleteVehicleUseCase,
    private val updateVehicleBluetoothIdUseCase: UpdateVehicleBluetoothIdUseCase,
    private val getVehicleDetailsUseCase: GetVehicleDetailsUseCase
) : AndroidViewModel(app) {

    private val _vehicles = MutableStateFlow<List<VehicleEntity>>(emptyList())
    val vehicles: StateFlow<List<VehicleEntity>> = _vehicles.asStateFlow()

    private val _uiState = MutableStateFlow<MainScreenState>(MainScreenState.Loading)
    val uiState: StateFlow<MainScreenState> = _uiState.asStateFlow()

    private val _isSelectionModeActive = MutableStateFlow(false)
    val isSelectionModeActive: StateFlow<Boolean> = _isSelectionModeActive.asStateFlow()

    private val _selectedVehicleIds = MutableStateFlow(emptySet<Long>())
    val selectedVehicleIds: StateFlow<Set<Long>> = _selectedVehicleIds.asStateFlow()

    private val _navigationEventChannel = Channel<MainScreenNavigationEvent>(Channel.BUFFERED)
    val navigationEventFlow = _navigationEventChannel.receiveAsFlow()

    private val _currentScreen = MutableStateFlow(MainScreenRoute.HOME)
    val currentScreen: StateFlow<MainScreenRoute> = _currentScreen.asStateFlow()

    private val requiredBluetoothPermissions = listOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT
    )

    init {
        loadVehiclesAndPublishShortcuts()
    }

    private fun loadVehiclesAndPublishShortcuts() {
        viewModelScope.launch {
            getVehiclesUseCase()
                .flowOn(Dispatchers.IO)
                .catch { e ->
                    Log.e("MainVM_Flow", "Error loading vehicles", e)
                    _uiState.value = MainScreenState.Error(app.getString(R.string.error_loading_vehicles) + ": ${e.message}")
                }
                .collect { vehicleList ->
                    _vehicles.value = vehicleList
                    publishVehicleShortcuts(vehicleList)

                    if (_uiState.value !is MainScreenState.Error) {
                        _uiState.value = MainScreenState.Idle
                    }

                    val currentSelection = _selectedVehicleIds.value
                    val existingIds = vehicleList.map { it.id }.toSet()
                    val updatedSelection = currentSelection.intersect(existingIds)
                    if (updatedSelection != currentSelection) {
                        _selectedVehicleIds.value = updatedSelection
                        if (updatedSelection.isEmpty() && _isSelectionModeActive.value) {
                            exitSelectionModeInternal()
                        }
                    }
                }
        }
    }

    private fun publishVehicleShortcuts(vehicles: List<VehicleEntity>) {
        val shortcutManager = app.getSystemService<ShortcutManager>()
        if (shortcutManager == null) {
            Log.e("MainVM_Shortcut", "ShortcutManager no disponible.")
            return
        }

        val shortcutsToPublish = vehicles.take(shortcutManager.maxShortcutCountPerActivity)
            .mapIndexed { index, vehicle ->
                val intent = Intent(app, VehicleDetailsActivity::class.java).apply {
                    action = VehicleDetailsActivity.ACTION_UPDATE_LOCATION_FROM_SHORTCUT
                    putExtra(VehicleDetailsActivity.EXTRA_VEHICLE_ID, vehicle.id)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY
                }

                val shortcutIcon = AndroidGraphicsIcon.createWithResource(app,
                    R.drawable.baseline_directions_car_24 // Asegúrate que este drawable existe
                )


                ShortcutInfo.Builder(app.applicationContext, "vehicle_${vehicle.id}")
                    .setShortLabel(app.getString(R.string.shortcut_vehicle_short_label, vehicle.name))
                    .setLongLabel(app.getString(R.string.shortcut_vehicle_long_label, vehicle.name))
                    .setIcon(shortcutIcon)
                    .setIntent(intent)
                    .setRank(index)
                    .build()
            }

        try {
            shortcutManager.dynamicShortcuts = shortcutsToPublish
        } catch (e: Exception) {
            Log.e("MainVM_Shortcut", "Error al publicar accesos directos: ${e.message}", e)
        }
    }


    fun onEvent(event: MainScreenEvent) {
        when (event) {
            MainScreenEvent.AddVehicleClicked -> {
                if (!_isSelectionModeActive.value) {
                    _uiState.value = MainScreenState.ShowingAddVehicleDialog()
                }
            }
            is MainScreenEvent.AddVehicleConfirmed -> {
                requestBluetoothDeviceSelection(
                    actionContext = PendingActionContext.CreateVehicle(event.name, event.matricula)
                )
            }
            is MainScreenEvent.UpdateBluetoothForVehicleClicked -> {
                viewModelScope.launch {
                    _uiState.value = MainScreenState.Loading
                    getVehicleDetailsUseCase(event.vehicleId).firstOrNull()?.let { vehicle ->
                        requestBluetoothDeviceSelection(
                            actionContext = PendingActionContext.UpdateVehicleBluetooth(vehicle)
                        )
                    } ?: run {
                        _uiState.value = MainScreenState.Error(app.getString(R.string.error_vehicle_not_found))
                    }
                }
            }
            is MainScreenEvent.BluetoothDeviceSelected -> {
                when (val currentUiState: MainScreenState = _uiState.value) {
                    is MainScreenState.ShowingBluetoothDialogForCreation -> {
                        createVehicleWithBluetooth(
                            name = currentUiState.pendingName,
                            matricula = currentUiState.pendingMatricula,
                            bluetoothId = event.deviceAddress,
                            countryCode = ValidationUtils.CountryCodes.SPAIN
                        )
                    }
                    is MainScreenState.ShowingBluetoothDialogForUpdate -> {
                        updateVehicleBluetoothId(currentUiState.vehicleToUpdate, event.deviceAddress)
                    }
                    else -> {
                        _uiState.value = MainScreenState.Idle
                    }
                }
            }
            MainScreenEvent.DismissDialog -> {
                if (_uiState.value !is MainScreenState.Error) {
                    _uiState.value = MainScreenState.Idle
                } else {
                    _uiState.value = MainScreenState.Idle
                }
            }
            is MainScreenEvent.PermissionsRequestedResult -> {
                val stateWhenPermissionsWereRequested = _uiState.value
                if (stateWhenPermissionsWereRequested is MainScreenState.RequestingPermissions) {
                    val contextAction = stateWhenPermissionsWereRequested.pendingActionContext
                    if (event.granted) {
                        loadPairedDevicesAndShowDialog(actionContext = contextAction)
                    } else {
                        _uiState.value = MainScreenState.Error(app.getString(R.string.bluetooth_permission_denied_message))
                    }
                } else {
                    _uiState.value = MainScreenState.Idle
                }
            }
            MainScreenEvent.ErrorShown -> {
                if (_uiState.value is MainScreenState.Error) {
                    if (_vehicles.value.isEmpty() && _currentScreen.value == MainScreenRoute.HOME) {
                        _uiState.value = MainScreenState.Loading
                        loadVehiclesAndPublishShortcuts()
                    } else {
                        _uiState.value = MainScreenState.Idle
                    }
                }
            }
            is MainScreenEvent.EnterSelectionMode -> {
                _isSelectionModeActive.value = true
                _selectedVehicleIds.value = setOf(event.initialVehicleId)
                _uiState.value = MainScreenState.Idle
            }
            MainScreenEvent.ExitSelectionMode -> exitSelectionModeInternal()
            is MainScreenEvent.VehicleClicked -> {
                if (_isSelectionModeActive.value) {
                    toggleVehicleSelection(event.vehicleId)
                } else {
                    navigateToDetails(event.vehicleId)
                }
            }
            MainScreenEvent.DeleteSelectedVehiclesClicked -> {
                val count = _selectedVehicleIds.value.size
                if (count > 0) {
                    _uiState.value = MainScreenState.ShowingDeleteMultipleConfirmDialog(count)
                }
            }
            MainScreenEvent.DeleteSelectedVehiclesConfirmed -> {
                _uiState.value = MainScreenState.Idle
                deleteSelectedVehicles()
            }
            is MainScreenEvent.NavigateToScreen -> {
                if (!_isSelectionModeActive.value) {
                    when (event.route) {
                        BottomNavRoutes.HOME -> {
                            _currentScreen.value = MainScreenRoute.HOME
                            if (_vehicles.value.isEmpty()) {
                                if (_uiState.value !is MainScreenState.Loading) {
                                    _uiState.value = MainScreenState.Loading
                                    loadVehiclesAndPublishShortcuts()
                                }
                            } else {
                                _uiState.value = MainScreenState.Idle
                            }
                        }
                        BottomNavRoutes.NOTIFICATIONS -> {
                            _currentScreen.value = MainScreenRoute.NOTIFICATIONS
                            if (_uiState.value !is MainScreenState.Error) {
                                _uiState.value = MainScreenState.Idle
                            }
                        }
                        BottomNavRoutes.SETTINGS -> {
                            _currentScreen.value = MainScreenRoute.SETTINGS
                            if (_uiState.value !is MainScreenState.Error) {
                                _uiState.value = MainScreenState.Idle
                            }
                        }
                    }
                }
            }
        }
    }

    private fun exitSelectionModeInternal() {
        _isSelectionModeActive.value = false
        _selectedVehicleIds.value = emptySet()
        if (_uiState.value is MainScreenState.ShowingDeleteMultipleConfirmDialog) {
            _uiState.value = MainScreenState.Idle
        }
    }

    private fun toggleVehicleSelection(vehicleId: Long) {
        val currentSelection = _selectedVehicleIds.value.toMutableSet()
        if (vehicleId in currentSelection) {
            currentSelection.remove(vehicleId)
        } else {
            currentSelection.add(vehicleId)
        }
        _selectedVehicleIds.value = currentSelection
        if (_selectedVehicleIds.value.isEmpty() && _isSelectionModeActive.value) {
            exitSelectionModeInternal()
        }
    }

    private fun deleteSelectedVehicles() {
        val idsToDelete = _selectedVehicleIds.value.toList()
        if (idsToDelete.isEmpty()) {
            exitSelectionModeInternal()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val vehiclesInDb = _vehicles.value
                val vehiclesToDelete = vehiclesInDb.filter { it.id in idsToDelete }

                if (vehiclesToDelete.isNotEmpty()) {
                    vehiclesToDelete.forEach { vehicle ->
                        deleteVehicleUseCase(vehicle)
                    }
                }
                withContext(Dispatchers.Main) {
                    exitSelectionModeInternal()
                    if (_vehicles.value.isEmpty() && _currentScreen.value == MainScreenRoute.HOME) {
                        _uiState.value = MainScreenState.Idle
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.value = MainScreenState.Error(app.getString(R.string.error_generic) + ": ${e.message}")
                    exitSelectionModeInternal()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestBluetoothDeviceSelection(actionContext: PendingActionContext) {
        val context = app.applicationContext
        val missingPermissions = requiredBluetoothPermissions.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            _uiState.value = MainScreenState.RequestingPermissions(missingPermissions, actionContext)
        } else {
            loadPairedDevicesAndShowDialog(actionContext)
        }
    }

    @SuppressLint("MissingPermission")
    private fun loadPairedDevicesAndShowDialog(actionContext: PendingActionContext) {
        val bluetoothManager = app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: android.bluetooth.BluetoothAdapter? = bluetoothManager?.adapter

        if (adapter == null) {
            _uiState.value = MainScreenState.Error(app.getString(R.string.bluetooth_device_not_compatible))
            return
        }
        if (!adapter.isEnabled) {
            _uiState.value = MainScreenState.Error(app.getString(R.string.bluetooth_disabled_message))
            return
        }

        val pairedDevicesList: List<Pair<String, String>> = try {
            adapter.bondedDevices?.mapNotNull { device ->
                // Asegurarse de que el nombre no sea nulo, si lo es, usar un placeholder
                (device.name ?: app.getString(R.string.unknown_bluetooth_device)) to device.address
            } ?: emptyList()
        } catch (_: SecurityException) {
            _uiState.value = MainScreenState.Error(app.getString(R.string.bluetooth_permission_denied_message))
            return
        } catch (e: Exception) {
            Log.e("MainVM_Bluetooth", "Error inesperado obteniendo bondedDevices", e)
            _uiState.value = MainScreenState.Error(app.getString(R.string.bluetooth_error_fetching_devices))
            return
        }


        if (pairedDevicesList.isNotEmpty()) {
            when (actionContext) {
                is PendingActionContext.CreateVehicle -> {
                    _uiState.value = MainScreenState.ShowingBluetoothDialogForCreation(
                        pendingName = actionContext.name,
                        pendingMatricula = actionContext.matricula,
                        devices = pairedDevicesList
                    )
                }
                is PendingActionContext.UpdateVehicleBluetooth -> {
                    _uiState.value = MainScreenState.ShowingBluetoothDialogForUpdate(
                        vehicleToUpdate = actionContext.vehicle,
                        devices = pairedDevicesList
                    )
                }
            }
        } else {
            _uiState.value = MainScreenState.Error(app.getString(R.string.no_paired_devices_found))
        }
    }

    private fun createVehicleWithBluetooth(name: String, matricula: String, bluetoothId: String, countryCode: String) {
        viewModelScope.launch {
            _uiState.value = MainScreenState.Loading
            try {
                addVehicleUseCase(
                    name = name,
                    matricula = matricula,
                    countryCode = countryCode,
                    bluetoothId = bluetoothId
                )

            } catch (e: MatriculaAlreadyExistsException) {
                val errorMessageKey = e.message?.split(":")?.firstOrNull()
                val plateFromError = e.message?.split(":")?.getOrNull(1)

                val displayMessage = if (errorMessageKey == "ERROR_PLATE_ALREADY_EXISTS" && plateFromError != null) {
                    app.getString(R.string.error_matricula_already_exists, plateFromError)
                } else if (errorMessageKey == "ERROR_PLATE_ALREADY_EXISTS_CONSTRAINT" && plateFromError != null) {
                    app.getString(R.string.error_matricula_already_exists_constraint, plateFromError)
                }
                else {
                    e.message ?: app.getString(R.string.error_matricula_already_exists_default)
                }
                _uiState.value = MainScreenState.ShowingAddVehicleDialog(
                    name = name,
                    matricula = matricula,
                    matriculaError = displayMessage
                )
            } catch (e: IllegalArgumentException) {
                val displayMessage = when (e.message) {
                    "ERROR_NAME_BLANK" -> app.getString(R.string.error_add_vehicle_name_blank)
                    "ERROR_PLATE_BLANK" -> app.getString(R.string.error_add_vehicle_plate_blank)
                    "ERROR_PLATE_INVALID_FORMAT" -> app.getString(R.string.error_add_vehicle_plate_invalid_format_generic)
                    "ERROR_PLATE_NORMALIZATION" -> app.getString(R.string.error_add_vehicle_plate_normalization)
                    else -> e.message ?: app.getString(R.string.error_vehicle_data_invalid)
                }
                if (e.message == "ERROR_PLATE_INVALID_FORMAT") {
                    _uiState.value = MainScreenState.ShowingAddVehicleDialog(
                        name = name,
                        matricula = matricula,
                        matriculaError = displayMessage
                    )
                } else {
                    _uiState.value = MainScreenState.Error(displayMessage)
                }
            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                Log.e("MainVM_DB", "SQLiteConstraintException al crear vehículo: ${e.message}")
                _uiState.value = MainScreenState.ShowingAddVehicleDialog(
                    name = name,
                    matricula = matricula,
                    matriculaError = app.getString(R.string.error_matricula_already_exists_constraint, matricula)
                )
            } catch (e: Exception) {
                Log.e("MainVM_Create", "Excepción general al crear vehículo: ${e.message}", e)
                _uiState.value = MainScreenState.Error(app.getString(R.string.error_creating_vehicle_generic, e.localizedMessage ?: app.getString(R.string.error_unknown_default)))
            }
        }
    }

    private fun updateVehicleBluetoothId(vehicle: VehicleEntity, bluetoothAddress: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                updateVehicleBluetoothIdUseCase(vehicle.id, bluetoothAddress)
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.value = MainScreenState.Error(app.getString(R.string.error_updating_vehicle_bt))
                }
            }
        }
    }

    private fun navigateToDetails(vehicleId: Long) {
        viewModelScope.launch {
            _navigationEventChannel.send(MainScreenNavigationEvent.ToVehicleDetails(vehicleId))
        }
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                        val db = AppDatabase.getDatabase(application.applicationContext)
                        val vehicleDao = db.vehicleDao()
                        val vehicleRepository: VehicleRepository = VehicleRepositoryImpl(vehicleDao)

                        val getVehiclesUseCase = GetVehiclesUseCase(vehicleRepository)
                        val addVehicleUseCase = AddVehicleUseCase(vehicleRepository)
                        val deleteVehicleUseCase = DeleteVehicleUseCase(vehicleRepository)
                        val updateBtUseCase = UpdateVehicleBluetoothIdUseCase(vehicleRepository)
                        val getDetailsUseCase = GetVehicleDetailsUseCase(vehicleRepository)

                        return MainViewModel(
                            application,
                            getVehiclesUseCase,
                            addVehicleUseCase,
                            deleteVehicleUseCase,
                            updateBtUseCase,
                            getDetailsUseCase
                        ) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}