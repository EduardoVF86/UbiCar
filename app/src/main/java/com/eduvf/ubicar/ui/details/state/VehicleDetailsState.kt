package com.eduvf.ubicar.ui.details.state

import com.eduvf.ubicar.data.local.VehicleEntity

sealed interface VehicleDetailsState {
    data object Loading : VehicleDetailsState
    data class Success(val vehicle: VehicleEntity) : VehicleDetailsState
    data class Error(val message: String) : VehicleDetailsState
}