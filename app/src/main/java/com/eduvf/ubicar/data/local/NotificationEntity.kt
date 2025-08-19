package com.eduvf.ubicar.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleId"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val vehicleId: Long,
    val vehicleName: String,
    val vehicleMatricula: String,

    val message: String,

    val latitude: Double,
    val longitude: Double,

    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
