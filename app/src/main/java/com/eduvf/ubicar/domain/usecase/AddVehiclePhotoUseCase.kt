package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.data.local.VehiclePhotoEntity
import com.eduvf.ubicar.domain.repository.VehiclePhotoRepository

class AddVehiclePhotoUseCase(
    private val vehiclePhotoRepository: VehiclePhotoRepository
) {
    suspend operator fun invoke(photo: VehiclePhotoEntity): Long {
        return vehiclePhotoRepository.insertPhoto(photo)
    }
}