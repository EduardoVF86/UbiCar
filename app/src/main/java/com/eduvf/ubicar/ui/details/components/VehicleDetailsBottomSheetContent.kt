package com.eduvf.ubicar.ui.details.components

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.ui.details.PhotoCaptureEvent
import com.eduvf.ubicar.ui.details.VehicleDetailsViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailsBottomSheetContent(
    vehicle: VehicleEntity?,
    viewModel: VehicleDetailsViewModel,
    showToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(MediaType.PHOTOS) }
    val isPhotoSelectionModeActive by viewModel.isPhotoSelectionModeActive.collectAsState()

    var showPhotoSourceOptionsSheet by remember { mutableStateOf(false) }
    val photoOptionsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val photoCaptureEvent by viewModel.photoCaptureEvent.collectAsState()

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            viewModel.onPhotoPicked(uri, isFromCamera = false)
        }
    )

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { _: Boolean ->
            viewModel.onPhotoPicked(uri = null, isFromCamera = true)
        }
    )

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted: Boolean ->
            viewModel.onCameraPermissionResult(isGranted)
        }
    )

    LaunchedEffect(Unit) {
        viewModel.userMessage.collectLatest { message ->
            showToast(message)
        }
    }

    LaunchedEffect(photoCaptureEvent) {
        when (val event = photoCaptureEvent) {
            is PhotoCaptureEvent.RequestCameraPermission -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                viewModel.resetPhotoCaptureEvent()
            }
            is PhotoCaptureEvent.LaunchCamera -> {
                cameraLauncher.launch(event.photoUri)
                viewModel.resetPhotoCaptureEvent()
            }
            PhotoCaptureEvent.Idle -> { }
        }
    }

    if (showPhotoSourceOptionsSheet) {
        PhotoSourceOptionsBottomSheet(
            sheetState = photoOptionsSheetState,
            onDismissRequest = {
                scope.launch {
                    photoOptionsSheetState.hide()
                    showPhotoSourceOptionsSheet = false
                }
            },
            onTakePhotoClick = {
                scope.launch {
                    photoOptionsSheetState.hide()
                    showPhotoSourceOptionsSheet = false
                }
                viewModel.prepareToCapturePhoto()
            },
            onChooseFromGalleryClick = {
                scope.launch {
                    photoOptionsSheetState.hide()
                    showPhotoSourceOptionsSheet = false
                }
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        VehicleDetailsBottomSheetHeader(
            vehicle = vehicle,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 2.dp)
        )
        MediaTabs(
            selectedTab = selectedTab,
            onTabSelected = { tab ->
                if (isPhotoSelectionModeActive && tab != MediaType.PHOTOS) {
                    viewModel.exitPhotoSelectionMode()
                }
                selectedTab = tab
            },
            modifier = Modifier.padding(top = 32.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = if (isPhotoSelectionModeActive && selectedTab == MediaType.PHOTOS) 500.dp else 400.dp)
                .padding(bottom = 16.dp)
        ) {
            MediaContentList(
                mediaType = selectedTab,
                viewModel = viewModel,
                onAddPhotoClicked = {
                    if (selectedTab == MediaType.PHOTOS) {
                        scope.launch {
                            if (!photoOptionsSheetState.isVisible) {
                                photoOptionsSheetState.show()
                            }
                        }
                        showPhotoSourceOptionsSheet = true
                    }
                }
            )
        }
    }
}