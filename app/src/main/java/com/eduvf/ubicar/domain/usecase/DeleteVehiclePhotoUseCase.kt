package com.eduvf.ubicar.domain.usecase

import android.util.Log
import com.eduvf.ubicar.data.local.VehiclePhotoEntity
import com.eduvf.ubicar.domain.repository.VehiclePhotoRepository
import java.io.File

class DeleteVehiclePhotoUseCase(
    private val vehiclePhotoRepository: VehiclePhotoRepository
) {
    private val tag = "DeletePhotoUseCase"

    suspend operator fun invoke(photo: VehiclePhotoEntity): Boolean {
        val file = File(photo.photoPath)

        val fileHandledSuccessfully: Boolean = if (file.exists()) {
            try {
                val deleted = file.delete()
                if (!deleted) {
                    Log.w(tag, "No se pudo eliminar el archivo: ${photo.photoPath}")
                }
                deleted
            } catch (e: SecurityException) {
                Log.e(tag, "Excepción de seguridad al eliminar el archivo: ${photo.photoPath}", e)
                false
            }
        } else {
            Log.i(tag, "El archivo no existía, se considera manejado: ${photo.photoPath}")
            true
        }

        if (fileHandledSuccessfully) {
            try {
                vehiclePhotoRepository.deletePhoto(photo)
                Log.i(tag, "Foto eliminada de la BD: ${photo.id}, ruta: ${photo.photoPath}")
                return true
            } catch (e: Exception) {
                Log.e(tag, "Error al eliminar el registro de la foto de la BD: ${photo.id}", e)
                return false
            }
        } else {
            return false
        }
    }

    suspend operator fun invoke(photoId: Long): Boolean {
        val photoEntity = vehiclePhotoRepository.getPhotoById(photoId)
        return if (photoEntity != null) {
            invoke(photoEntity)
        } else {
            Log.w(tag, "No se encontró la foto con ID: $photoId para eliminar.")
            false
        }
    }
}