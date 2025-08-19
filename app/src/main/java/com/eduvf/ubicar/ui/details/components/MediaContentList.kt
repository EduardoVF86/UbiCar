package com.eduvf.ubicar.ui.details.components

import android.annotation.SuppressLint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eduvf.ubicar.R
import com.eduvf.ubicar.data.local.VehiclePhotoEntity
import com.eduvf.ubicar.ui.common.ReusableDeleteConfirmationDialog
import com.eduvf.ubicar.ui.details.PhotoManagementUiEvent
import com.eduvf.ubicar.ui.details.VehicleDetailsViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PhotoCarouselItem(
    photoEntity: VehiclePhotoEntity,
    isSelected: Boolean,
    isSelectionModeActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sdf = remember { SimpleDateFormat("dd MMM yy", Locale.getDefault()) }
    val dateString = remember(photoEntity.timestamp) { sdf.format(Date(photoEntity.timestamp)) }

    Card(
        modifier = modifier
            .width(160.dp)
            .height(200.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected && isSelectionModeActive) 3.dp else 0.dp,
                color = if (isSelected && isSelectionModeActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = File(photoEntity.photoPath),
                contentDescription = stringResource(R.string.vehicle_photo_content_desc, photoEntity.id),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                            startY = 0f,
                        )
                    )
                    .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
            ) {
                Text(
                    text = dateString,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }

            if (isSelectionModeActive && isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = stringResource(R.string.photo_selected_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape)
                        .padding(3.dp)
                        .size(22.dp)
                )
            }
        }
    }
}


@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MediaContentList(
    mediaType: MediaType,
    viewModel: VehicleDetailsViewModel,
    onAddPhotoClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photos by viewModel.vehiclePhotos.collectAsState()
    val photoManagementEvent by viewModel.photoManagementEvent.collectAsState()
    val isPhotoSelectionModeActive by viewModel.isPhotoSelectionModeActive.collectAsState()
    val selectedPhotoIds by viewModel.selectedPhotoIds.collectAsState()

    val event = photoManagementEvent
    if (event is PhotoManagementUiEvent.ShowDeleteConfirmDialog) {
        ReusableDeleteConfirmationDialog(
            title = stringResource(R.string.delete_photo_dialog_title),
            message = pluralStringResource(R.plurals.delete_selected_photos_dialog_message, event.count, event.count),
            onConfirm = { viewModel.confirmDeleteSelectedPhotos() },
            onDismiss = { viewModel.cancelDeleteSelectedPhotos() }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp)
                    .height(56.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (mediaType == MediaType.PHOTOS) {
                    if (isPhotoSelectionModeActive && selectedPhotoIds.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.photo_selection_mode_title,
                                    selectedPhotoIds.size,
                                    selectedPhotoIds.size
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            FloatingActionButton(
                                onClick = { viewModel.requestDeleteSelectedPhotos() },
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.delete_selected_photos_desc)
                                )
                            }
                        }
                    } else if (!isPhotoSelectionModeActive) {
                        FloatingActionButton(
                            onClick = onAddPhotoClicked,
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = stringResource(R.string.media_add_photo_desc)
                            )
                        }
                    }
                } else {
                    val fabIcon: ImageVector
                    val fabContentDescResId: Int
                    val finalOnClickAction: () -> Unit

                    when (mediaType) {
                        MediaType.VIDEOS -> {
                            fabIcon = Icons.Filled.Videocam
                            fabContentDescResId = R.string.media_add_video_desc
                            finalOnClickAction = {
                                viewModel.postUserMessage("Selector de vídeos no implementado (TODO)")
                            }
                        }
                        MediaType.AUDIOS -> {
                            fabIcon = Icons.Filled.Mic
                            fabContentDescResId = R.string.media_add_audio_desc
                            finalOnClickAction = {
                                viewModel.postUserMessage("Selector de audios no implementado (TODO)")
                            }
                        }
                        else -> return@Box
                    }
                    FloatingActionButton(
                        onClick = finalOnClickAction,
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                    ) {
                        Icon(imageVector = fabIcon, contentDescription = stringResource(fabContentDescResId))
                    }
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Box(
            modifier = Modifier
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection)
                )
                .padding(bottom = 72.dp)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when (mediaType) {
                MediaType.PHOTOS -> {
                    if (photos.isEmpty()) {
                        Text(stringResource(R.string.no_photos_available))
                    } else {
                        val carouselState = rememberCarouselState { photos.size }
                        val itemWidth = 160.dp
                        val itemHeight = 200.dp

                        HorizontalMultiBrowseCarousel(
                            state = carouselState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight + 16.dp)
                                .padding(vertical = 8.dp),
                            preferredItemWidth = itemWidth,
                            itemSpacing = 8.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) { index ->
                            val photoEntity = photos[index]
                            val isSelected = photoEntity.id in selectedPhotoIds
                            PhotoCarouselItem(
                                photoEntity = photoEntity,
                                isSelected = isSelected,
                                isSelectionModeActive = isPhotoSelectionModeActive,
                                onClick = { viewModel.onPhotoClicked(photoEntity) },
                                onLongClick = { viewModel.onPhotoLongClicked(photoEntity.id) }
                            )
                        }
                    }
                }
                MediaType.VIDEOS, MediaType.AUDIOS -> {
                    Text(stringResource(R.string.media_content_placeholder, mediaType.name))
                }
            }
        }
    }
}