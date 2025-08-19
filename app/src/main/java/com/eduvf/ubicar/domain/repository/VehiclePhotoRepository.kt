package com.eduvf.ubicar.domain.repository

import com.eduvf.ubicar.data.local.VehiclePhotoEntity
import kotlinx.coroutines.flow.Flow

interface VehiclePhotoRepository {
    suspend fun insertPhoto(photo: VehiclePhotoEntity): Long
    fun getPhotosForVehicle(vehicleId: Long): Flow<List<VehiclePhotoEntity>>
    suspend fun getPhotoById(photoId: Long): VehiclePhotoEntity?
    suspend fun deletePhoto(photo: VehiclePhotoEntity)
    suspend fun deletePhotoById(photoId: Long)
    suspend fun deleteAllPhotosForVehicle(vehicleId: Long)
}