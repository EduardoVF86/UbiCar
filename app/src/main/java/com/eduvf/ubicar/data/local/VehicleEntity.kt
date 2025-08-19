package com.eduvf.ubicar.data.local

import androidx.room.Entity
import androidx.room.Index // Asegúrate de importar Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["matricula"], unique = true)]
)
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val matricula: String,
    val bluetoothId: String,
    val latitude: Double? = null,
    val longitude: Double? = null
)