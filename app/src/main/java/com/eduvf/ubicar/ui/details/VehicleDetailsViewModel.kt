package com.eduvf.ubicar.ui.details

import android.Manifest
import android.app.Application
import android.content.ContentResolver
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eduvf.ubicar.R
import com.eduvf.ubicar.data.local.AppDatabase
import com.eduvf.ubicar.data.local.NotificationEntity
import com.eduvf.ubicar.data.local.VehicleDao
import com.eduvf.ubicar.data.local.VehiclePhotoEntity
import com.eduvf.ubicar.data.preferences.AppSettingsDataStore
import com.eduvf.ubicar.data.repository.NotificationRepositoryImpl
import com.eduvf.ubicar.data.repository.VehiclePhotoRepositoryImpl
import com.eduvf.ubicar.data.repository.VehicleRepositoryImpl
import com.eduvf.ubicar.domain.repository.NotificationRepository
import com.eduvf.ubicar.domain.repository.VehiclePhotoRepository
import com.eduvf.ubicar.domain.repository.VehicleRepository
import com.eduvf.ubicar.domain.usecase.AddNotificationUseCase
import com.eduvf.ubicar.domain.usecase.AddVehiclePhotoUseCase
import com.eduvf.ubicar.domain.usecase.DeleteVehiclePhotoUseCase
import com.eduvf.ubicar.domain.usecase.GetPhotosForVehicleUseCase
import com.eduvf.ubicar.domain.usecase.GetVehicleDetailsUseCase
import com.eduvf.ubicar.domain.usecase.UpdateVehicleLocationUseCase
import com.eduvf.ubicar.ui.details.state.VehicleDetailsState
import com.eduvf.ubicar.utils.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface PhotoManagementUiEvent {
    data object Idle : PhotoManagementUiEvent
    data class ShowDeleteConfirmDialog(val count: Int) : PhotoManagementUiEvent
}

sealed interface PhotoCaptureEvent {
    data object Idle : PhotoCaptureEvent
    data object RequestCameraPermission : PhotoCaptureEvent
    data class LaunchCamera(val photoUri: Uri) : PhotoCaptureEvent
}

data class FullscreenGalleryState(
    val photos: List<VehiclePhotoEntity>,
    val initialIndex: Int
)

class VehicleDetailsViewModel(
    private val application: Application,
    private val vehicleId: Long,
    private val getVehicleDetailsUseCase: GetVehicleDetailsUseCase,
    private val updateVehicleLocationUseCase: UpdateVehicleLocationUseCase,
    private val addNotificationUseCase: AddNotificationUseCase,
    private val notificationHelper: NotificationHelper,
    private val addVehiclePhotoUseCase: AddVehiclePhotoUseCase,
    private val getPhotosForVehicleUseCase: GetPhotosForVehicleUseCase,
    private val deleteVehiclePhotoUseCase: DeleteVehiclePhotoUseCase,
    private val appSettingsDataStore: AppSettingsDataStore
) : ViewModel() {

    private val _vehicleDetailsState = MutableStateFlow<VehicleDetailsState>(VehicleDetailsState.Loading)
    val vehicleDetailsState: StateFlow<VehicleDetailsState> = _vehicleDetailsState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    private val _vehiclePhotos = MutableStateFlow<List<VehiclePhotoEntity>>(emptyList())
    val vehiclePhotos: StateFlow<List<VehiclePhotoEntity>> = _vehiclePhotos.asStateFlow()

    private val _photoManagementEvent = MutableStateFlow<PhotoManagementUiEvent>(PhotoManagementUiEvent.Idle)
    val photoManagementEvent: StateFlow<PhotoManagementUiEvent> = _photoManagementEvent.asStateFlow()

    private val _fullscreenGalleryState = MutableStateFlow<FullscreenGalleryState?>(null)
    val fullscreenGalleryState: StateFlow<FullscreenGalleryState?> = _fullscreenGalleryState.asStateFlow()

    private val _isPhotoSelectionModeActive = MutableStateFlow(false)
    val isPhotoSelectionModeActive: StateFlow<Boolean> = _isPhotoSelectionModeActive.asStateFlow()

    private val _selectedPhotoIds = MutableStateFlow(emptySet<Long>())
    val selectedPhotoIds: StateFlow<Set<Long>> = _selectedPhotoIds.asStateFlow()

    private var tempPhotoCaptureFile: File? = null
    private val _photoCaptureEvent = MutableStateFlow<PhotoCaptureEvent>(PhotoCaptureEvent.Idle)
    val photoCaptureEvent: StateFlow<PhotoCaptureEvent> = _photoCaptureEvent.asStateFlow()


    init {
        if (vehicleId != 0L && vehicleId != -1L) {
            loadVehicleDetails()
            loadVehiclePhotos()
        } else {
            _vehicleDetailsState.value = VehicleDetailsState.Error(application.getString(R.string.error_invalid_vehicle_id_generic))
            viewModelScope.launch { postUserMessage(application.getString(R.string.error_invalid_vehicle_id_toast)) }
        }
    }

    private fun loadVehicleDetails() {
        viewModelScope.launch {
            if (_vehicleDetailsState.value !is VehicleDetailsState.Error) {
                _vehicleDetailsState.value = VehicleDetailsState.Loading
            }
            getVehicleDetailsUseCase(vehicleId)
                .flowOn(Dispatchers.IO)
                .catch { e ->
                    val errorMessage = e.message ?: application.getString(R.string.error_unknown_default)
                    _vehicleDetailsState.value =
                        VehicleDetailsState.Error(application.getString(R.string.error_loading_details_param, errorMessage))
                    postUserMessage(application.getString(R.string.error_loading_details_param, errorMessage))
                }
                .collect { vehicle ->
                    if (vehicle != null) {
                        _vehicleDetailsState.value = VehicleDetailsState.Success(vehicle)
                    } else {
                        if (_vehicleDetailsState.value is VehicleDetailsState.Loading) {
                            _vehicleDetailsState.value =
                                VehicleDetailsState.Error(application.getString(R.string.error_vehicle_with_id_not_found, vehicleId))
                            postUserMessage(application.getString(R.string.error_vehicle_not_found))
                        }
                    }
                }
        }
    }

    private fun loadVehiclePhotos() {
        if (vehicleId == 0L || vehicleId == -1L) return
        viewModelScope.launch {
            getPhotosForVehicleUseCase(vehicleId)
                .flowOn(Dispatchers.IO)
                .catch { e ->
                    Log.e("VehicleDetailsVM", application.getString(R.string.error_loading_photos_log_prefix), e)
                    postUserMessage(application.getString(R.string.error_loading_photos_param, e.message ?: application.getString(R.string.error_unknown_default)))
                }
                .collectLatest { photos ->
                    _vehiclePhotos.value = photos
                    val currentSelectedIds = _selectedPhotoIds.value
                    val validSelectedIds = photos.map { it.id }.toSet().intersect(currentSelectedIds)
                    if (validSelectedIds.size != currentSelectedIds.size) {
                        _selectedPhotoIds.value = validSelectedIds
                    }
                    if (_isPhotoSelectionModeActive.value && validSelectedIds.isEmpty()) {
                        exitPhotoSelectionMode()
                    }
                }
        }
    }

    fun updateVehicleLocation(newLatitude: Double, newLongitude: Double) {
        if (vehicleId == 0L || vehicleId == -1L) {
            postUserMessage(application.getString(R.string.error_update_location_invalid_id))
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val previousVehicleState = _vehicleDetailsState.value
                val vehicleNameForNotification: String?
                val vehicleMatriculaForNotification: String?
                val oldLatitude: Double?
                val oldLongitude: Double?

                if (previousVehicleState is VehicleDetailsState.Success) {
                    vehicleNameForNotification = previousVehicleState.vehicle.name
                    vehicleMatriculaForNotification = previousVehicleState.vehicle.matricula
                    oldLatitude = previousVehicleState.vehicle.latitude
                    oldLongitude = previousVehicleState.vehicle.longitude
                } else {
                    val vehicleDetails = getVehicleDetailsUseCase(vehicleId).firstOrNull()
                    vehicleNameForNotification = vehicleDetails?.name
                    vehicleMatriculaForNotification = vehicleDetails?.matricula
                    oldLatitude = vehicleDetails?.latitude
                    oldLongitude = vehicleDetails?.longitude
                }

                if (vehicleNameForNotification == null || vehicleMatriculaForNotification == null) {
                    postUserMessage(application.getString(R.string.error_get_vehicle_data_for_notification))
                    return@launch
                }

                val locationHasChanged = (oldLatitude == null || oldLongitude == null) ||
                        (oldLatitude != newLatitude || oldLongitude != newLongitude)

                if (locationHasChanged) {
                    updateVehicleLocationUseCase(vehicleId, newLatitude, newLongitude)

                    val saveNotificationsEnabled = appSettingsDataStore.saveNotificationsEnabledFlow.first()

                    if (saveNotificationsEnabled) {
                        val latFormatted = String.format(Locale.US, "%.5f", newLatitude)
                        val lngFormatted = String.format(Locale.US, "%.5f", newLongitude)
                        val notificationDisplayMessage = application.getString(R.string.notification_location_message_format, latFormatted, lngFormatted)
                        val eventTimestamp = System.currentTimeMillis()

                        val newNotification = NotificationEntity(
                            vehicleId = vehicleId,
                            vehicleName = vehicleNameForNotification,
                            vehicleMatricula = vehicleMatriculaForNotification,
                            message = notificationDisplayMessage,
                            latitude = newLatitude,
                            longitude = newLongitude,
                            timestamp = eventTimestamp
                        )
                        val notificationDbId = addNotificationUseCase(newNotification)

                        withContext(Dispatchers.Main) {
                            notificationHelper.showLocationUpdateNotification(
                                notificationDbId = notificationDbId,
                                vehicleId = vehicleId,
                                vehicleName = vehicleNameForNotification,
                                vehicleMatricula = vehicleMatriculaForNotification,
                                messageForNotificationShade = notificationDisplayMessage,
                                eventLatitude = newLatitude,
                                eventLongitude = newLongitude,
                                eventTimestamp = eventTimestamp
                            )
                            postUserMessage(application.getString(R.string.toast_location_updated_notified))
                        }
                    } else {
                        postUserMessage(application.getString(R.string.toast_location_updated))
                    }
                } else {
                    postUserMessage(application.getString(R.string.toast_location_not_changed))
                }
            } catch (e: Exception) {
                postUserMessage(application.getString(R.string.toast_location_update_error) + ": " + (e.localizedMessage ?: application.getString(R.string.error_unknown_default)))
            }
        }
    }

    fun onPhotoPicked(uri: Uri?, isFromCamera: Boolean = false) {
        if (vehicleId == 0L || vehicleId == -1L) {
            postUserMessage(application.getString(R.string.error_add_photo_invalid_id))
            return
        }

        val currentPhotoFileFromCamera = if (isFromCamera) tempPhotoCaptureFile else null

        if (isFromCamera && currentPhotoFileFromCamera == null) {
            postUserMessage(application.getString(R.string.error_camera_temp_file_not_found))
            resetPhotoCaptureEvent()
            return
        }

        if (!isFromCamera && uri == null) {
            postUserMessage(application.getString(R.string.no_photo_selected_feedback))
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            var finalPhotoPath: String? = null
            var galleryCopyFailed = false
            var cameraFileIssueHandled = false
            try {
                if (isFromCamera) {
                    if (currentPhotoFileFromCamera != null) {
                        if (currentPhotoFileFromCamera.exists() && currentPhotoFileFromCamera.length() > 0) {
                            finalPhotoPath = currentPhotoFileFromCamera.absolutePath
                        } else {
                            Log.e("VehicleDetailsVM", "La foto de la cámara no existe o está vacía: ${currentPhotoFileFromCamera.absolutePath}")
                            postUserMessage(application.getString(R.string.error_getting_camera_photo))
                            cameraFileIssueHandled = true
                        }
                    }
                } else {
                    if (uri != null) {
                        finalPhotoPath = copyPhotoToAppStorage(uri)
                        if (finalPhotoPath == null) {
                            galleryCopyFailed = true
                        }
                    }
                }

                if (finalPhotoPath != null) {
                    val newPhotoEntity = VehiclePhotoEntity(
                        vehicleId = vehicleId,
                        photoPath = finalPhotoPath,
                        timestamp = System.currentTimeMillis()
                    )
                    addVehiclePhotoUseCase(newPhotoEntity)
                    postUserMessage(application.getString(R.string.photo_saved_successfully_feedback))
                } else {
                    if (galleryCopyFailed) {
                        postUserMessage(application.getString(R.string.error_saving_gallery_photo))
                    } else if (!cameraFileIssueHandled) {
                        postUserMessage(application.getString(R.string.error_getting_camera_photo))
                    }
                }
            } catch (e: Exception) {
                Log.e("VehicleDetailsVM", "Error procesando foto de ${if(isFromCamera) "cámara" else "galería"}", e)
                postUserMessage(application.getString(R.string.error_processing_photo_param, e.localizedMessage ?: application.getString(R.string.error_unknown_default)))
            } finally {
                if (isFromCamera) {
                    tempPhotoCaptureFile = null
                }
                resetPhotoCaptureEvent()
            }
        }
    }

    @Throws(IOException::class)
    private fun copyPhotoToAppStorage(uri: Uri): String? {
        val contentResolver: ContentResolver = application.contentResolver
        val inputStream: InputStream = contentResolver.openInputStream(uri) ?: return null
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val imageFileName = "UbiCar_Gallery_${vehicleId}_${timeStamp}_${uri.lastPathSegment?.replace("[^a-zA-Z0-9._-]".toRegex(), "_")?.takeLast(20)}"
        val storageDir = File(application.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "UbiCarPhotos")
        if (!storageDir.exists()) {
            if (!storageDir.mkdirs()) {
                Log.e("VehicleDetailsVM", "No se pudo crear el directorio de almacenamiento: ${storageDir.absolutePath}")
                return null
            }
        }
        val photoFile = File(storageDir, "$imageFileName.jpg")
        FileOutputStream(photoFile).use { outputStream ->
            val buffer = ByteArray(4 * 1024)
            var bytesRead: Int
            while (inputStream.read(buffer).also { bytesRead = it } > 0) {
                outputStream.write(buffer, 0, bytesRead)
            }
        }
        inputStream.close()
        return photoFile.absolutePath
    }

    fun postUserMessage(message: String) {
        viewModelScope.launch {
            _userMessage.emit(message)
        }
    }

    fun onPhotoClicked(photo: VehiclePhotoEntity) {
        if (_isPhotoSelectionModeActive.value) {
            togglePhotoSelection(photo.id)
        } else {
            val currentPhotos = _vehiclePhotos.value
            val clickedIndex = currentPhotos.indexOf(photo)
            if (clickedIndex != -1) {
                _fullscreenGalleryState.value = FullscreenGalleryState(
                    photos = currentPhotos,
                    initialIndex = clickedIndex
                )
            }
        }
    }

    fun onPhotoLongClicked(photoId: Long) {
        if (!_isPhotoSelectionModeActive.value) {
            _isPhotoSelectionModeActive.value = true
        }
        togglePhotoSelection(photoId)
    }

    private fun togglePhotoSelection(photoId: Long) {
        val currentSelection = _selectedPhotoIds.value.toMutableSet()
        if (photoId in currentSelection) {
            currentSelection.remove(photoId)
        } else {
            currentSelection.add(photoId)
        }
        _selectedPhotoIds.value = currentSelection

        if (_isPhotoSelectionModeActive.value && currentSelection.isEmpty()) {
            exitPhotoSelectionMode()
        }
    }

    fun exitPhotoSelectionMode() {
        _isPhotoSelectionModeActive.value = false
        _selectedPhotoIds.value = emptySet()
        if (_photoManagementEvent.value is PhotoManagementUiEvent.ShowDeleteConfirmDialog) {
            _photoManagementEvent.value = PhotoManagementUiEvent.Idle
        }
    }

    fun requestDeleteSelectedPhotos() {
        val count = _selectedPhotoIds.value.size
        if (count > 0) {
            _photoManagementEvent.value = PhotoManagementUiEvent.ShowDeleteConfirmDialog(count)
        }
    }

    fun confirmDeleteSelectedPhotos() {
        val event = _photoManagementEvent.value
        if (event is PhotoManagementUiEvent.ShowDeleteConfirmDialog && event.count > 0) {
            val idsToDelete = _selectedPhotoIds.value.toList()
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val deleteJobs = idsToDelete.map { photoId ->
                        async { deleteVehiclePhotoUseCase(photoId) }
                    }
                    val results = deleteJobs.awaitAll()
                    val allSucceeded = results.all { it }

                    if (allSucceeded) {
                        postUserMessage(application.resources.getQuantityString(R.plurals.delete_photos_success, idsToDelete.size, idsToDelete.size))
                    } else {
                        val successfulDeletes = results.count { it }
                        if (successfulDeletes > 0) {
                            postUserMessage(application.getString(R.string.delete_photos_partial_success, successfulDeletes, idsToDelete.size))
                        } else {
                            postUserMessage(application.getString(R.string.delete_photo_error))
                        }
                    }
                } catch (e: Exception) {
                    Log.e("VehicleDetailsVM", "Error eliminando fotos seleccionadas", e)
                    postUserMessage(application.getString(R.string.delete_photo_error))
                } finally {
                    exitPhotoSelectionMode()
                    _photoManagementEvent.value = PhotoManagementUiEvent.Idle
                }
            }
        } else {
            _photoManagementEvent.value = PhotoManagementUiEvent.Idle
        }
    }

    fun cancelDeleteSelectedPhotos() {
        _photoManagementEvent.value = PhotoManagementUiEvent.Idle
    }

    fun dismissPhotoView() {
        _fullscreenGalleryState.value = null
    }

    fun prepareToCapturePhoto() {
        if (ContextCompat.checkSelfPermission(application, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            try {
                val photoFile = createImageFileForCapture()
                this.tempPhotoCaptureFile = photoFile
                val photoUri = FileProvider.getUriForFile(
                    application,
                    "${application.packageName}.provider",
                    photoFile
                )
                _photoCaptureEvent.value = PhotoCaptureEvent.LaunchCamera(photoUri)
            } catch (ex: IOException) {
                Log.e("VehicleDetailsVM", "Error creando archivo para foto", ex)
                postUserMessage(application.getString(R.string.error_preparing_camera_param, ex.localizedMessage ?: application.getString(R.string.error_unknown_default)))
                resetPhotoCaptureEvent()
            }
        } else {
            _photoCaptureEvent.value = PhotoCaptureEvent.RequestCameraPermission
        }
    }

    @Throws(IOException::class)
    private fun createImageFileForCapture(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val imageFileName = "UbiCar_Camera_${vehicleId}_${timeStamp}_"
        val storageDir = File(application.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "UbiCarPhotos/Captures")
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        return File.createTempFile(
            imageFileName,
            ".jpg",
            storageDir
        ).apply {
            Log.d("VehicleDetailsVM", "Archivo temporal de cámara creado: $absolutePath")
        }
    }

    fun onCameraPermissionResult(isGranted: Boolean) {
        if (isGranted) {
            prepareToCapturePhoto()
        } else {
            postUserMessage(application.getString(R.string.camera_permission_denied_feedback))
            resetPhotoCaptureEvent()
        }
    }

    fun resetPhotoCaptureEvent() {
        _photoCaptureEvent.value = PhotoCaptureEvent.Idle
    }

    companion object {
        fun provideFactory(
            application: Application,
            vehicleDao: VehicleDao,
            vehicleId: Long
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(VehicleDetailsViewModel::class.java)) {
                    val db = AppDatabase.getDatabase(application.applicationContext)
                    val vehicleRepository: VehicleRepository = VehicleRepositoryImpl(vehicleDao)
                    val notificationRepository: NotificationRepository = NotificationRepositoryImpl(db.notificationDao())
                    val photoRepository: VehiclePhotoRepository = VehiclePhotoRepositoryImpl(db.vehiclePhotoDao())
                    val dataStore = AppSettingsDataStore(application.applicationContext)

                    val getDetailsUseCase = GetVehicleDetailsUseCase(vehicleRepository)
                    val updateLocationUseCase = UpdateVehicleLocationUseCase(vehicleRepository)
                    val addNotificationUseCase = AddNotificationUseCase(notificationRepository)
                    val notificationHelper = NotificationHelper(application.applicationContext)
                    val addPhotoUseCase = AddVehiclePhotoUseCase(photoRepository)
                    val getPhotosUseCase = GetPhotosForVehicleUseCase(photoRepository)
                    val deletePhotoUseCase = DeleteVehiclePhotoUseCase(photoRepository)

                    return VehicleDetailsViewModel(
                        application,
                        vehicleId,
                        getDetailsUseCase,
                        updateLocationUseCase,
                        addNotificationUseCase,
                        notificationHelper,
                        addPhotoUseCase,
                        getPhotosUseCase,
                        deletePhotoUseCase,
                        dataStore
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}