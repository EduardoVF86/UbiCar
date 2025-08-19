package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.data.local.VehiclePhotoEntity
import com.eduvf.ubicar.domain.repository.VehiclePhotoRepository
import kotlinx.coroutines.flow.Flow

class GetPhotosForVehicleUseCase(
    private val vehiclePhotoRepository: VehiclePhotoRepository
) {
    operator fun invoke(vehicleId: Long): Flow<List<VehiclePhotoEntity>> {
        return vehiclePhotoRepository.getPhotosForVehicle(vehicleId)
    }
}