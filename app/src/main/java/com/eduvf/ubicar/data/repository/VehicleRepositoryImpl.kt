package com.eduvf.ubicar.data.repository

import com.eduvf.ubicar.data.local.VehicleDao
import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow

class VehicleRepositoryImpl(private val vehicleDao: VehicleDao) : VehicleRepository {

    override fun getAllVehicles(): Flow<List<VehicleEntity>> {
        return vehicleDao.getAllVehicles()
    }

    override fun getVehicleById(id: Long): Flow<VehicleEntity?> {
        return vehicleDao.getVehicleById(id)
    }

    override suspend fun insertVehicle(vehicle: VehicleEntity): Long {

        return vehicleDao.insertVehicle(vehicle)
    }

    override suspend fun updateVehicle(vehicle: VehicleEntity) {
        vehicleDao.updateVehicle(vehicle)
    }

    override suspend fun deleteVehicle(vehicle: VehicleEntity) {
        vehicleDao.deleteVehicle(vehicle)
    }

    override suspend fun updateVehicleLocation(vehicleId: Long, latitude: Double, longitude: Double) {
        vehicleDao.updateVehicleLocation(vehicleId, latitude, longitude)
    }

    override suspend fun updateBluetoothId(vehicleId: Long, bluetoothId: String) {
        vehicleDao.updateBluetoothId(vehicleId, bluetoothId)
    }

    override suspend fun isMatriculaRegistered(matricula: String): Boolean {
        return vehicleDao.checkIfMatriculaExists(matricula)
    }

    override suspend fun getVehicleByMatricula(matricula: String): VehicleEntity? {
        return vehicleDao.getVehicleByMatricula(matricula)
    }
}