package com.eduvf.ubicar.ui.details.components

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.FmdGood
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvf.ubicar.R
import com.eduvf.ubicar.data.local.VehicleEntity
import com.eduvf.ubicar.ui.common.CustomBottomSheetDragHandle
import com.eduvf.ubicar.ui.common.ErrorView
import com.eduvf.ubicar.ui.common.FabMenuItem
import com.eduvf.ubicar.ui.common.LoadingView
import com.eduvf.ubicar.ui.common.TopStartBackFab
import com.eduvf.ubicar.ui.details.VehicleDetailsActivity
import com.eduvf.ubicar.ui.details.VehicleDetailsViewModel
import com.eduvf.ubicar.ui.details.state.VehicleDetailsState
import com.eduvf.ubicar.utils.applyAppMapStyle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter", "PotentialBehaviorOverride")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailsContent(
    viewModel: VehicleDetailsViewModel,
    onUpdateLocationClick: () -> Unit,
    onGetDirectionsClick: () -> Unit,
    onBackClicked: () -> Unit,
    onShareLocationClick: () -> Unit,
    modifier: Modifier = Modifier,
    showToast: (String) -> Unit
) {
    val state by viewModel.vehicleDetailsState.collectAsStateWithLifecycle()
    val mapView = rememberMapViewWithLifecycle()
    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var vehicleMarker by remember { mutableStateOf<Marker?>(null) }
    val tag = VehicleDetailsActivity.MAP_UPDATE_TAG
    val currentVehicleFromState = (state as? VehicleDetailsState.Success)?.vehicle

    val density = LocalDensity.current
    val sheetPeekHeightDp = 120.dp

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded
        )
    )
    val scope = rememberCoroutineScope()


    val locationNotAvailableOrMapNotReadyMsg = stringResource(R.string.vehicle_location_not_available_or_map_not_ready)

    val fullscreenGalleryState by viewModel.fullscreenGalleryState.collectAsStateWithLifecycle()
    val isDarkTheme = isSystemInDarkTheme()
    val context = LocalContext.current

    var isFabMenuExpanded by remember { mutableStateOf(false) }

    val isBottomSheetExpanded = scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded ||
            scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded

    val mainFabIsEnabled = !isBottomSheetExpanded

    fullscreenGalleryState?.let { galleryState ->
        if (galleryState.photos.isNotEmpty()) {
            FullscreenPhotoDialog(
                photoPaths = galleryState.photos.map { it.photoPath },
                initialPhotoIndex = galleryState.initialIndex,
                onDismiss = { viewModel.dismissPhotoView() }
            )
        }
    }

    LaunchedEffect(isBottomSheetExpanded, isFabMenuExpanded) {
        if (isFabMenuExpanded && isBottomSheetExpanded) {
            isFabMenuExpanded = false
        }
    }

    fun updateMapAndMarker(map: GoogleMap, vehicleData: VehicleEntity?) {
        if (vehicleData?.latitude != null && vehicleData.longitude != null) {
            val newLocation = LatLng(vehicleData.latitude, vehicleData.longitude)
            val cameraUpdate = CameraUpdateFactory.newLatLngZoom(newLocation, 18f)
            map.animateCamera(cameraUpdate, 1200, object : GoogleMap.CancelableCallback {
                override fun onFinish() {
                    vehicleMarker?.remove()
                    vehicleMarker = map.addMarker(
                        MarkerOptions()
                            .position(newLocation)
                            .title(vehicleData.name)
                    )
                    vehicleMarker?.showInfoWindow()
                }

                override fun onCancel() {
                    vehicleMarker?.remove()
                    vehicleMarker = map.addMarker(
                        MarkerOptions()
                            .position(newLocation)
                            .title(vehicleData.name)
                    )
                    vehicleMarker?.showInfoWindow()
                }
            })
        } else {
            vehicleMarker?.remove()
            vehicleMarker = null
            map.clear()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenHeightPxAsFloat: Float = constraints.maxHeight.toFloat()
        val fabMargin = 16.dp
        val reducedBottomMargin = 4.dp
        val mainFabSize = 56.dp
        val miniFabSpacing = 8.dp
        val sheetPeekHeightPx = remember(sheetPeekHeightDp, density) { with(density) { sheetPeekHeightDp.toPx() } }


        BottomSheetScaffold(
            modifier = Modifier.fillMaxSize(),
            scaffoldState = scaffoldState,
            sheetContent = {
                VehicleDetailsBottomSheetContent(
                    vehicle = currentVehicleFromState,
                    viewModel = viewModel,
                    showToast = showToast
                )
            },
            sheetPeekHeight = sheetPeekHeightDp,
            sheetShape = MaterialTheme.shapes.large,
            sheetDragHandle = { CustomBottomSheetDragHandle() }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                MapViewComposable(
                    mapView = mapView,
                    modifier = Modifier.fillMaxSize(),
                    onMapReady = { map ->
                        googleMap = map
                        applyAppMapStyle(map, isDarkTheme, context, tag)
                        map.uiSettings.isMapToolbarEnabled = false
                        map.uiSettings.isMyLocationButtonEnabled = false

                        val vehicleDataOnReady = (viewModel.vehicleDetailsState.value as? VehicleDetailsState.Success)?.vehicle
                        if ((vehicleDataOnReady?.latitude != null) && (vehicleDataOnReady.longitude != null)) {
                            val initialLocation = LatLng(vehicleDataOnReady.latitude,
                                vehicleDataOnReady.longitude
                            )
                            map.moveCamera(CameraUpdateFactory.newLatLngZoom(initialLocation, 18f))
                            vehicleMarker?.remove()
                            vehicleMarker = map.addMarker(
                                MarkerOptions().position(initialLocation).title(vehicleDataOnReady.name)
                            )
                            vehicleMarker?.showInfoWindow()
                        }

                        map.setOnMarkerClickListener { marker ->
                            marker.showInfoWindow()
                            false
                        }
                        map.setOnMapClickListener {
                            scope.launch {
                                if (scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
                                    scaffoldState.bottomSheetState.partialExpand()
                                }
                                if(isFabMenuExpanded) {
                                    isFabMenuExpanded = false
                                }
                            }
                        }
                    }
                )

                TopStartBackFab(
                    onClick = onBackClicked,
                    modifier = Modifier.align(Alignment.TopStart)
                )

                LaunchedEffect(currentVehicleFromState, googleMap) {
                    val mapInstance = googleMap ?: return@LaunchedEffect
                    updateMapAndMarker(mapInstance, currentVehicleFromState)
                }

                LaunchedEffect(isDarkTheme, googleMap) {
                    applyAppMapStyle(googleMap, isDarkTheme, context, tag)
                }

                when (val currentState = state) {
                    is VehicleDetailsState.Loading -> LoadingView(Modifier.align(Alignment.Center))
                    is VehicleDetailsState.Error -> ErrorView(
                        message = currentState.message,
                        Modifier.align(Alignment.Center).padding(16.dp)
                    )
                    is VehicleDetailsState.Success -> {}
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .offset {
                    val currentSheetOffset: Float = try {
                        scaffoldState.bottomSheetState.requireOffset()
                    } catch (e: IllegalStateException) {
                        screenHeightPxAsFloat - sheetPeekHeightPx
                    }
                    val sheetTopDistanceFromBottom: Float = screenHeightPxAsFloat - currentSheetOffset
                    val offsetY: Float = -sheetTopDistanceFromBottom.coerceAtLeast(0f)
                    IntOffset(x = 0, y = offsetY.roundToInt())
                }
                .padding(end = fabMargin, bottom = reducedBottomMargin),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(miniFabSpacing, Alignment.Bottom)
        ) {
            AnimatedVisibility(
                visible = isFabMenuExpanded,
                enter = fadeIn(animationSpec = tween(150, 50)) + expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(250))
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(miniFabSpacing)
                ) {
                    FabMenuItem(
                        labelText = stringResource(R.string.fab_label_share),
                        icon = Icons.Filled.Share,
                        onClick = {
                            if(mainFabIsEnabled) onShareLocationClick()
                            isFabMenuExpanded = false
                        }
                    )
                    FabMenuItem(
                        labelText = stringResource(R.string.fab_label_update_location),
                        icon = Icons.Filled.MyLocation,
                        onClick = {
                            if(mainFabIsEnabled) onUpdateLocationClick()
                            isFabMenuExpanded = false
                        }
                    )
                    FabMenuItem(
                        labelText = stringResource(R.string.fab_label_center_vehicle),
                        icon = Icons.Filled.FmdGood,
                        onClick = {
                            if (mainFabIsEnabled) {
                                val map = googleMap
                                val markerRef = vehicleMarker
                                if (map != null && currentVehicleFromState?.latitude != null && currentVehicleFromState.longitude != null) {
                                    val vehicleLocation = LatLng(
                                        currentVehicleFromState.latitude,
                                        currentVehicleFromState.longitude
                                    )
                                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(vehicleLocation, 18f), 1000, object : GoogleMap.CancelableCallback {
                                        override fun onFinish() { markerRef?.showInfoWindow() }
                                        override fun onCancel() { markerRef?.showInfoWindow() }
                                    })
                                } else {
                                    showToast(locationNotAvailableOrMapNotReadyMsg)
                                }
                            }
                            isFabMenuExpanded = false
                        }
                    )
                    FabMenuItem(
                        labelText = stringResource(R.string.fab_label_get_directions),
                        icon = Icons.Filled.Directions,
                        onClick = {
                            if(mainFabIsEnabled) onGetDirectionsClick()
                            isFabMenuExpanded = false
                        }
                    )
                }
            }

            ExtendedFloatingActionButton(
                onClick = {
                    if (mainFabIsEnabled) {
                        isFabMenuExpanded = !isFabMenuExpanded
                    }
                },
                modifier = Modifier
                    .heightIn(min = mainFabSize)
                    .alpha(if (mainFabIsEnabled) 1f else 0.6f),
                containerColor = if (mainFabIsEnabled) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (mainFabIsEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                icon = {
                    Icon(
                        imageVector = if (isFabMenuExpanded) Icons.Filled.Close else Icons.Filled.Tune,
                        contentDescription = null
                    )
                },
                text = {
                    Text(if (isFabMenuExpanded) stringResource(R.string.fab_label_close_menu) else stringResource(R.string.fab_label_vehicle_actions))
                },
                expanded = true
            )
        }
    }
}