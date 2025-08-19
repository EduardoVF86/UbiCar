package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow

class GetVehicleDetailsUseCase(private val repository: VehicleRepository) {
    operator fun invoke(vehicleId: Long): Flow<VehicleEntity?> {
        return repository.getVehicleById(vehicleId)
    }
}