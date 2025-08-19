package com.eduvf.ubicar.data.repository

import com.eduvf.ubicar.data.local.VehiclePhotoDao
import com.eduvf.ubicar.data.local.VehiclePhotoEntity
import com.eduvf.ubicar.domain.repository.VehiclePhotoRepository
import kotlinx.coroutines.flow.Flow

class VehiclePhotoRepositoryImpl(
    private val vehiclePhotoDao: VehiclePhotoDao
) : VehiclePhotoRepository {

    override suspend fun insertPhoto(photo: VehiclePhotoEntity): Long {
        return vehiclePhotoDao.insertPhoto(photo)
    }

    override fun getPhotosForVehicle(vehicleId: Long): Flow<List<VehiclePhotoEntity>> {
        return vehiclePhotoDao.getPhotosForVehicle(vehicleId)
    }

    override suspend fun getPhotoById(photoId: Long): VehiclePhotoEntity? {
        return vehiclePhotoDao.getPhotoById(photoId)
    }

    override suspend fun deletePhoto(photo: VehiclePhotoEntity) {
        vehiclePhotoDao.deletePhoto(photo)
    }

    override suspend fun deletePhotoById(photoId: Long) {
        vehiclePhotoDao.deletePhotoById(photoId)
    }

    override suspend fun deleteAllPhotosForVehicle(vehicleId: Long) {
        vehiclePhotoDao.deleteAllPhotosForVehicle(vehicleId)
    }
}