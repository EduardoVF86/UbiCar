package com.eduvf.ubicar.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VehiclePhotoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: VehiclePhotoEntity): Long

    @Query("SELECT * FROM vehicle_photos WHERE vehicleId = :vehicleId ORDER BY timestamp DESC")
    fun getPhotosForVehicle(vehicleId: Long): Flow<List<VehiclePhotoEntity>>

    @Query("SELECT * FROM vehicle_photos WHERE id = :photoId")
    suspend fun getPhotoById(photoId: Long): VehiclePhotoEntity?

    @Delete
    suspend fun deletePhoto(photo: VehiclePhotoEntity)

    @Query("DELETE FROM vehicle_photos WHERE id = :photoId")
    suspend fun deletePhotoById(photoId: Long)

    @Query("DELETE FROM vehicle_photos WHERE vehicleId = :vehicleId")
    suspend fun deleteAllPhotosForVehicle(vehicleId: Long)
}