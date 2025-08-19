package com.eduvf.ubicar.domain.usecase

import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.domain.repository.VehicleRepository
import com.eduvf.ubicar.utils.ValidationUtils
import com.eduvf.ubicar.domain.exception.MatriculaAlreadyExistsException

class AddVehicleUseCase(
    private val repository: VehicleRepository
) {
    /**
     * Añade un nuevo vehículo después de validar nombre, matrícula (formato y unicidad).
     * @param name Nombre del vehículo.
     * @param matricula Matrícula del vehículo (entrada cruda del usuario).
     * @param countryCode Código ISO del país para la validación de la matrícula.
     * @param bluetoothId ID del dispositivo Bluetooth a asociar.
     * @return El ID del vehículo insertado.
     * @throws IllegalArgumentException si el nombre o matrícula están vacíos o formato inválido.
     * @throws MatriculaAlreadyExistsException si la matrícula ya existe en la base de datos.
     * @throws SQLiteConstraintException si hay otro conflicto de constraint en la BD (propagada).
     */
    suspend operator fun invoke(
        name: String,
        matricula: String,
        countryCode: String,
        bluetoothId: String
    ): Long {
        val trimmedName = name.trim()
        val rawMatricula = matricula.trim()

        if (trimmedName.isBlank()) {
            throw IllegalArgumentException("ERROR_NAME_BLANK")
        }
        if (rawMatricula.isBlank()) {
            throw IllegalArgumentException("ERROR_PLATE_BLANK")
        }

        if (!ValidationUtils.isValidPlateNumber(rawMatricula, countryCode)) {
            throw IllegalArgumentException("ERROR_PLATE_INVALID_FORMAT")
        }

        val canonicalMatricula = ValidationUtils.getCanonicalPlateFormat(rawMatricula, countryCode)
            ?: throw IllegalArgumentException("ERROR_PLATE_NORMALIZATION")

        if (repository.isMatriculaRegistered(canonicalMatricula)) {
            throw MatriculaAlreadyExistsException("ERROR_PLATE_ALREADY_EXISTS:$canonicalMatricula")
        }

        val newVehicle = VehicleEntity(
            name = trimmedName,
            matricula = canonicalMatricula,
            bluetoothId = bluetoothId,
            latitude = null,
            longitude = null
        )

        try {
            return repository.insertVehicle(newVehicle)
        } catch (e: SQLiteConstraintException) {
            Log.e("AddVehicleUseCase", "SQLiteConstraintException durante la inserción: ${e.message}")

            if (repository.isMatriculaRegistered(canonicalMatricula)) {
                throw MatriculaAlreadyExistsException("ERROR_PLATE_ALREADY_EXISTS_CONSTRAINT:$canonicalMatricula")
            }
            throw e
        }
    }
}