package com.eduvf.ubicar.ui.main.components

import android.app.Application
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eduvf.ubicar.R
import com.eduvf.ubicar.ui.common.BottomNavigationBar
import com.eduvf.ubicar.ui.common.ReusableDeleteConfirmationDialog
import com.eduvf.ubicar.ui.main.MainViewModel
import com.eduvf.ubicar.ui.main.navigation.BottomNavRoutes
import com.eduvf.ubicar.ui.main.navigation.MainScreenRoute
import com.eduvf.ubicar.ui.main.state.MainScreenEvent
import com.eduvf.ubicar.ui.main.state.MainScreenNavigationEvent
import com.eduvf.ubicar.ui.main.state.MainScreenState
import com.eduvf.ubicar.ui.notifications.NotificationListContent
import com.eduvf.ubicar.ui.notifications.NotificationViewModel
import com.eduvf.ubicar.ui.notifications.state.NotificationScreenEvent
import com.eduvf.ubicar.ui.notifications.state.NotificationScreenState
import com.eduvf.ubicar.ui.settings.SettingsScreenContent
import com.eduvf.ubicar.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffoldScreen(
    application: Application,
    mainViewModel: MainViewModel,
    onNavigateToDetailsActivity: (vehicleId: Long) -> Unit
) {
    val mainScreenUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val isSelectionModeActive by mainViewModel.isSelectionModeActive.collectAsStateWithLifecycle()
    val selectedVehicleIds by mainViewModel.selectedVehicleIds.collectAsStateWithLifecycle()
    val currentScreenEnum by mainViewModel.currentScreen.collectAsStateWithLifecycle()

    val notificationViewModel: NotificationViewModel = viewModel(
        key = "NotificationViewModel_In_MainScaffoldScreen",
        factory = NotificationViewModel.provideFactory(application)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        key = "SettingsViewModel_In_MainScaffoldScreen",
        factory = SettingsViewModel.provideFactory(application)
    )
    val notificationListUiState by notificationViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    LaunchedEffect(mainViewModel.navigationEventFlow, lifecycleOwner) {
        mainViewModel.navigationEventFlow.flowWithLifecycle(
            lifecycleOwner.lifecycle,
            Lifecycle.State.STARTED
        ).onEach { event ->
            when (event) {
                is MainScreenNavigationEvent.ToVehicleDetails -> {
                    onNavigateToDetailsActivity(event.vehicleId)
                }
            }
        }.launchIn(this)
    }

    val requestBluetoothPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        mainViewModel.onEvent(MainScreenEvent.PermissionsRequestedResult(granted = allGranted))
    }

    LaunchedEffect(mainScreenUiState, context, snackbarHostState) {
        when (val currentState = mainScreenUiState) {
            is MainScreenState.Error -> {
                if (snackbarHostState.currentSnackbarData == null) {
                    launch {
                        snackbarHostState.showSnackbar(
                            message = currentState.message,
                            duration = SnackbarDuration.Short
                        )
                        mainViewModel.onEvent(MainScreenEvent.ErrorShown)
                    }
                }
            }
            is MainScreenState.RequestingPermissions -> {
                requestBluetoothPermissionsLauncher.launch(currentState.permissions.toTypedArray())
            }
            else -> {}
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            when (currentScreenEnum) {
                MainScreenRoute.HOME -> {
                    if (isSelectionModeActive) {
                        // Llamada al Composable externo SelectionModeTopAppBar
                        SelectionModeTopAppBar(
                            selectedCount = selectedVehicleIds.size,
                            onCloseSelectionMode = { mainViewModel.onEvent(MainScreenEvent.ExitSelectionMode) },
                            onDeleteSelected = { mainViewModel.onEvent(MainScreenEvent.DeleteSelectedVehiclesClicked) }
                        )
                    } else {
                        CenterAlignedTopAppBar(title = { Text(stringResource(id = R.string.app_name)) })
                    }
                }
                MainScreenRoute.NOTIFICATIONS -> {
                    TopAppBar(
                        title = { Text(stringResource(id = R.string.notifications_screen_title)) },
                        navigationIcon = {
                            IconButton(onClick = { mainViewModel.onEvent(MainScreenEvent.NavigateToScreen(BottomNavRoutes.HOME)) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.action_back))
                            }
                        },
                        actions = {
                            val successState = notificationListUiState as? NotificationScreenState.Success
                            if (successState != null && successState.notifications.isNotEmpty()) {
                                IconButton(onClick = {
                                    notificationViewModel.onEvent(
                                        NotificationScreenEvent.ClearAllNotificationsClicked
                                    )
                                }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteSweep,
                                        contentDescription = stringResource(id = R.string.action_clear_all_notifications),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    )
                }
                MainScreenRoute.SETTINGS -> {
                    TopAppBar(
                        title = { Text(stringResource(R.string.settings_screen_title)) },
                        navigationIcon = {
                            IconButton(onClick = { mainViewModel.onEvent(MainScreenEvent.NavigateToScreen(BottomNavRoutes.HOME)) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.action_back))
                            }
                        }
                    )
                }
            }
        },
        bottomBar = {
            if (!isSelectionModeActive || currentScreenEnum != MainScreenRoute.HOME) {
                val routeForBottomNav = when (currentScreenEnum) {
                    MainScreenRoute.HOME -> BottomNavRoutes.HOME
                    MainScreenRoute.NOTIFICATIONS -> BottomNavRoutes.NOTIFICATIONS
                    MainScreenRoute.SETTINGS -> BottomNavRoutes.SETTINGS
                }
                BottomNavigationBar(
                    currentRoute = routeForBottomNav,
                    onNavigate = { routeConstant ->
                        mainViewModel.onEvent(MainScreenEvent.NavigateToScreen(routeConstant))
                    }
                )
            }
        },
        floatingActionButton = {
            if (currentScreenEnum == MainScreenRoute.HOME && !isSelectionModeActive) {
                ExtendedFloatingActionButton(
                    onClick = { mainViewModel.onEvent(MainScreenEvent.AddVehicleClicked) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.add_vehicle_desc)) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentScreenEnum) {
                MainScreenRoute.HOME -> {
                    val vehicles by mainViewModel.vehicles.collectAsStateWithLifecycle()
                    HomeScreenContent(
                        vehicles = vehicles,
                        mainScreenUiState = mainScreenUiState,
                        isSelectionModeActive = isSelectionModeActive,
                        selectedVehicleIds = selectedVehicleIds,
                        onEvent = { mainViewModel.onEvent(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                MainScreenRoute.NOTIFICATIONS -> {
                    NotificationListContent(
                        notificationViewModel = notificationViewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                MainScreenRoute.SETTINGS -> {
                    SettingsScreenContent(settingsViewModel = settingsViewModel)
                }
            }

            val activeDialogState = mainScreenUiState
            if (currentScreenEnum == MainScreenRoute.HOME && !isSelectionModeActive) {
                when (activeDialogState) {
                    is MainScreenState.ShowingAddVehicleDialog -> {
                        AddVehicleDialog(
                            initialName = activeDialogState.name,
                            initialMatricula = activeDialogState.matricula,
                            externalMatriculaError = activeDialogState.matriculaError,
                            onDismiss = { mainViewModel.onEvent(MainScreenEvent.DismissDialog) },
                            onAddVehicle = { name, matricula ->
                                mainViewModel.onEvent(MainScreenEvent.AddVehicleConfirmed(name, matricula))
                            }
                        )
                    }
                    is MainScreenState.ShowingBluetoothDialogForCreation -> {
                        BluetoothDeviceDialog(
                            deviceList = activeDialogState.devices,
                            onDeviceSelected = { _, address ->
                                mainViewModel.onEvent(MainScreenEvent.BluetoothDeviceSelected(activeDialogState.pendingName, address))
                            },
                            onDismiss = { mainViewModel.onEvent(MainScreenEvent.DismissDialog) }
                        )
                    }
                    is MainScreenState.ShowingBluetoothDialogForUpdate -> {
                        BluetoothDeviceDialog(
                            deviceList = activeDialogState.devices,
                            onDeviceSelected = { _, address ->
                                mainViewModel.onEvent(MainScreenEvent.BluetoothDeviceSelected(activeDialogState.vehicleToUpdate.name, address))
                            },
                            onDismiss = { mainViewModel.onEvent(MainScreenEvent.DismissDialog) }
                        )
                    }
                    else -> {}
                }
            }
            if (activeDialogState is MainScreenState.ShowingDeleteMultipleConfirmDialog && currentScreenEnum == MainScreenRoute.HOME) {
                ReusableDeleteConfirmationDialog(
                    title = stringResource(R.string.delete_vehicles_title),
                    message = stringResource(R.string.delete_multiple_confirmation, activeDialogState.count),
                    onConfirm = { mainViewModel.onEvent(MainScreenEvent.DeleteSelectedVehiclesConfirmed) },
                    onDismiss = { mainViewModel.onEvent(MainScreenEvent.DismissDialog) }
                )
            }
        }
    }
}