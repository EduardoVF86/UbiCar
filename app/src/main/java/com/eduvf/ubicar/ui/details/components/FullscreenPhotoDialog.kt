package com.eduvf.ubicar.ui.details.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.eduvf.ubicar.R
import kotlinx.coroutines.launch
import java.io.File

private const val MIN_SCALE = 1f
private const val MAX_SCALE = 4f
private const val DOUBLE_TAP_ZOOM_SCALE = 2f

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FullscreenPhotoDialog(
    photoPaths: List<String>,
    initialPhotoIndex: Int,
    onDismiss: () -> Unit
) {
    if (photoPaths.isEmpty()) {
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialPhotoIndex.coerceIn(0, photoPaths.size - 1),
        pageCount = { photoPaths.size }
    )
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            dismissOnBackPress = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { index -> photoPaths[index] },
                userScrollEnabled = false
            ) { pageIndex ->
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    ZoomableImage(
                        photoPath = photoPaths[pageIndex],
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            FilledIconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(40.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.close_fullscreen_photo_desc)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    FilledIconButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.previous_photo_desc)
                        )
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                if (pagerState.currentPage < pagerState.pageCount - 1) {
                    FilledIconButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.next_photo_desc)
                        )
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }
        }
    }
}

@Composable
private fun ZoomableImage(
    modifier: Modifier = Modifier,
    photoPath: String
) {
    var scale by remember { mutableFloatStateOf(MIN_SCALE) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(photoPath) {
        scale = MIN_SCALE
        offset = Offset.Zero
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        if (scale > MIN_SCALE) {
                            scale = MIN_SCALE
                            offset = Offset.Zero
                        } else {
                            val newScale = DOUBLE_TAP_ZOOM_SCALE
                            val newOffsetX = (size.width / 2f - tapOffset.x) * (newScale - 1f)
                            val newOffsetY = (size.height / 2f - tapOffset.y) * (newScale - 1f)
                            offset = Offset(newOffsetX, newOffsetY).coerceInBounds(size.width.toFloat(), size.height.toFloat(), newScale)
                            scale = newScale
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoomGestureDelta, _ ->
                    val oldScale = scale
                    val newTargetScale = (scale * zoomGestureDelta).coerceIn(MIN_SCALE, MAX_SCALE)

                    if (newTargetScale > MIN_SCALE) {
                        scale = newTargetScale
                        offset = ((offset + centroid - Offset(size.width / 2f, size.height / 2f)) * (scale / oldScale)) -
                                (centroid - Offset(size.width / 2f, size.height / 2f)) + pan
                        offset = offset.coerceInBounds(size.width.toFloat(), size.height.toFloat(), scale)
                    } else {
                        if (scale != MIN_SCALE || offset != Offset.Zero) {
                            scale = MIN_SCALE
                            offset = Offset.Zero
                        }
                    }
                }
            }
    ) {
        Image(
            painter = rememberAsyncImagePainter(File(photoPath)),
            contentDescription = stringResource(R.string.fullscreen_photo_desc),
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

private fun Offset.coerceInBounds(viewWidth: Float, viewHeight: Float, scale: Float): Offset {
    val maxX = (viewWidth * (scale - 1f)).coerceAtLeast(0f) / 2f
    val maxY = (viewHeight * (scale - 1f)).coerceAtLeast(0f) / 2f
    return Offset(
        x = x.coerceIn(-maxX, maxX),
        y = y.coerceIn(-maxY, maxY)
    )
}