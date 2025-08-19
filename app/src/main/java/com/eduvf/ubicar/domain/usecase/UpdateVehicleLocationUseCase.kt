package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.domain.repository.VehicleRepository

class UpdateVehicleLocationUseCase(private val repository: VehicleRepository) {
    suspend operator fun invoke(vehicleId: Long, latitude: Double, longitude: Double) {
        repository.updateVehicleLocation(vehicleId, latitude, longitude)
    }
}