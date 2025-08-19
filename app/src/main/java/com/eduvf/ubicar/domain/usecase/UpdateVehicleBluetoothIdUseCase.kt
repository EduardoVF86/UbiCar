package com.eduvf.ubicar.domain.usecase

import com.eduvf.ubicar.domain.repository.VehicleRepository

class UpdateVehicleBluetoothIdUseCase(private val repository: VehicleRepository) {
    suspend operator fun invoke(vehicleId: Long, bluetoothId: String) {
        repository.updateBluetoothId(vehicleId, bluetoothId)
    }
}