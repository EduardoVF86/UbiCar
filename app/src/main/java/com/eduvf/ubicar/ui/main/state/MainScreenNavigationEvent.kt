package com.eduvf.ubicar.ui.main.state

sealed interface MainScreenNavigationEvent {
    data class ToVehicleDetails(val vehicleId: Long) : MainScreenNavigationEvent
}