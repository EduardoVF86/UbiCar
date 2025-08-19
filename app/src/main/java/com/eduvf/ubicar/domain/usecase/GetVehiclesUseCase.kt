package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow

class GetVehiclesUseCase(private val repository: VehicleRepository) {
    operator fun invoke(): Flow<List<VehicleEntity>> {
        return repository.getAllVehicles()
    }
}