package com.eduvf.ubicar.ui.main.state

import com.eduvf.ubicar.data.local.VehicleEntity

sealed interface PendingActionContext {
    data class CreateVehicle(val name: String, val matricula: String) : PendingActionContext
    data class UpdateVehicleBluetooth(val vehicle: VehicleEntity) : PendingActionContext
}

sealed interface MainScreenState {
    data object Loading : MainScreenState
    data object Idle : MainScreenState

    data class RequestingPermissions(
        val permissions: List<String>,
        val pendingActionContext: PendingActionContext
    ) : MainScreenState

    data class ShowingAddVehicleDialog(
        val name: String = "",
        val matricula: String = "",
        val matriculaError: String? = null,
        val generalError: String? = null
    ) : MainScreenState

    data class ShowingBluetoothDialogForCreation(
        val pendingName: String,
        val pendingMatricula: String,
        val devices: List<Pair<String, String>>
    ) : MainScreenState

    data class ShowingBluetoothDialogForUpdate(
        val vehicleToUpdate: VehicleEntity,
        val devices: List<Pair<String, String>>
    ) : MainScreenState

    data class Error(val message: String) : MainScreenState
    data class ShowingDeleteMultipleConfirmDialog(val count: Int) : MainScreenState
}