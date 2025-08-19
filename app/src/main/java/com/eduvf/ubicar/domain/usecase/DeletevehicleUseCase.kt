package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.domain.repository.VehicleRepository

class DeleteVehicleUseCase(private val repository: VehicleRepository) {
    suspend operator fun invoke(vehicle: VehicleEntity) {
        repository.deleteVehicle(vehicle)
    }
}