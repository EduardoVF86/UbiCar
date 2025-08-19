package com.eduvf.ubicar.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Query("SELECT * FROM vehicles WHERE id = :vehicleId")
    fun getVehicleById(vehicleId: Long): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles")
    fun getAllVehicles(): Flow<List<VehicleEntity>>

    @Query("UPDATE vehicles SET bluetoothId = :bluetoothId WHERE id = :vehicleId")
    suspend fun updateBluetoothId(vehicleId: Long, bluetoothId: String)

    @Query("UPDATE vehicles SET latitude = :lat, longitude = :lng WHERE id = :vehicleId")
    suspend fun updateVehicleLocation(vehicleId: Long, lat: Double, lng: Double)

    @Query("SELECT EXISTS(SELECT 1 FROM vehicles WHERE matricula = :matricula LIMIT 1)")
    suspend fun checkIfMatriculaExists(matricula: String): Boolean

    @Query("SELECT * FROM vehicles WHERE matricula = :matricula LIMIT 1")
    suspend fun getVehicleByMatricula(matricula: String): VehicleEntity?
}