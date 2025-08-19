package com.eduvf.ubicar.domain.repository

import com.eduvf.ubicar.data.local.VehicleEntity
import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    fun getAllVehicles(): Flow<List<VehicleEntity>>
    fun getVehicleById(id: Long): Flow<VehicleEntity?>
    suspend fun insertVehicle(vehicle: VehicleEntity): Long
    suspend fun updateVehicle(vehicle: VehicleEntity)
    suspend fun deleteVehicle(vehicle: VehicleEntity)
    suspend fun updateVehicleLocation(vehicleId: Long, latitude: Double, longitude: Double)
    suspend fun updateBluetoothId(vehicleId: Long, bluetoothId: String)
    suspend fun isMatriculaRegistered(matricula: String): Boolean
    suspend fun getVehicleByMatricula(matricula: String): VehicleEntity?
}