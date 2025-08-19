package com.eduvf.ubicar.ui.main.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eduvf.ubicar.R
import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.ui.common.LoadingView
import com.eduvf.ubicar.ui.main.state.MainScreenEvent
import com.eduvf.ubicar.ui.main.state.MainScreenState

@Composable
fun HomeScreenContent(
    vehicles: List<VehicleEntity>,
    mainScreenUiState: MainScreenState,
    isSelectionModeActive: Boolean,
    selectedVehicleIds: Set<Long>,
    onEvent: (MainScreenEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (mainScreenUiState is MainScreenState.Loading && !isSelectionModeActive) {
            LoadingView()
        } else if (vehicles.isEmpty() && !isSelectionModeActive) {
            if (mainScreenUiState is MainScreenState.Idle) {
                Text(stringResource(id = R.string.no_vehicles_added_message))
            }
        } else {
            VehicleGrid(
                vehicles = vehicles,
                isSelectionModeActive = isSelectionModeActive,
                selectedIds = selectedVehicleIds,
                onVehicleClick = { vehicleId ->
                    onEvent(MainScreenEvent.VehicleClicked(vehicleId))
                },
                onVehicleLongClick = { vehicleId ->
                    onEvent(MainScreenEvent.EnterSelectionMode(vehicleId))
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}