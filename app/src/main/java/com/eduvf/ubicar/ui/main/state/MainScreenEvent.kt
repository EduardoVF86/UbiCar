package com.eduvf.ubicar.ui.main.state

sealed interface MainScreenEvent {
    data object AddVehicleClicked : MainScreenEvent
    data object DismissDialog : MainScreenEvent
    data class AddVehicleConfirmed(val name: String, val matricula: String) : MainScreenEvent
    data class BluetoothDeviceSelected(val deviceName: String, val deviceAddress: String) : MainScreenEvent
    data class PermissionsRequestedResult(val granted: Boolean) : MainScreenEvent
    data object ErrorShown : MainScreenEvent
    data class VehicleClicked(val vehicleId: Long) : MainScreenEvent

    // Eventos para Selección Múltiple
    data class EnterSelectionMode(val initialVehicleId: Long) : MainScreenEvent
    data object ExitSelectionMode : MainScreenEvent
    data object DeleteSelectedVehiclesClicked : MainScreenEvent
    data object DeleteSelectedVehiclesConfirmed : MainScreenEvent

    // Navegación
    data class NavigateToScreen(val route: String) : MainScreenEvent

    // Evento para iniciar la actualización del BT de un vehículo ya existente
    data class UpdateBluetoothForVehicleClicked(val vehicleId: Long) : MainScreenEvent
}