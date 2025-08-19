package com.eduvf.ubicar.ui.historicalmap.components

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.eduvf.ubicar.R
import com.eduvf.ubicar.ui.common.TopStartBackFab
import com.eduvf.ubicar.ui.details.components.MapViewComposable
import com.eduvf.ubicar.ui.details.components.rememberMapViewWithLifecycle
import com.eduvf.ubicar.utils.applyAppMapStyle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("PotentialBehaviorOverride")
@Composable
fun HistoricalLocationScreen(
    latitude: Double,
    longitude: Double,
    vehicleName: String,
    timestamp: Long,
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapView = rememberMapViewWithLifecycle()
    var googleMapRef by remember { mutableStateOf<GoogleMap?>(null) }
    var markerRef by remember { mutableStateOf<Marker?>(null) }

    val historicalPosition = remember(latitude, longitude) { LatLng(latitude, longitude) }
    val formattedTimestamp = remember(timestamp) {
        if (timestamp > 0L) {
            val sdf = SimpleDateFormat("dd MMM yy, HH:mm:ss", Locale.getDefault())
            sdf.format(Date(timestamp))
        } else {
            context.getString(R.string.unknown_date)
        }
    }

    val isDarkTheme = isSystemInDarkTheme()
    val mainActionFabSize = 56.dp


    LaunchedEffect(googleMapRef, historicalPosition, vehicleName, formattedTimestamp) {
        val map = googleMapRef ?: return@LaunchedEffect
        map.clear()
        val marker = map.addMarker(
            MarkerOptions()
                .position(historicalPosition)
                .title(vehicleName)
                .snippet(formattedTimestamp)
        )
        markerRef = marker
        marker?.showInfoWindow()
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(historicalPosition, 19f))
    }

    LaunchedEffect(isDarkTheme, googleMapRef) {
        applyAppMapStyle(googleMapRef, isDarkTheme, context, "HistLocationScreen")
    }

    Box(modifier = modifier.fillMaxSize()) {
        MapViewComposable(
            mapView = mapView,
            modifier = Modifier.fillMaxSize(),
            onMapReady = { map ->
                Log.d("HistLocationScreen", "Mapa listo.")
                googleMapRef = map
                applyAppMapStyle(map, isDarkTheme, context, "HistLocationScreen_onMapReady")

                map.uiSettings.isZoomControlsEnabled = false
                map.uiSettings.isMyLocationButtonEnabled = false
                map.uiSettings.isMapToolbarEnabled = false
                map.uiSettings.isCompassEnabled = true
                map.uiSettings.isRotateGesturesEnabled = true
                map.uiSettings.isScrollGesturesEnabled = true
                map.uiSettings.isTiltGesturesEnabled = true
                map.uiSettings.isZoomGesturesEnabled = true

                if (markerRef?.isInfoWindowShown == false) {
                    markerRef?.showInfoWindow()
                }
            }
        )

        TopStartBackFab(
            onClick = onBackClicked,
            modifier = Modifier.align(Alignment.TopStart)
        )

        FloatingActionButton(
            onClick = {
                val gmmIntentUri =
                    "google.navigation:q=$latitude,$longitude&mode=c".toUri()
                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                mapIntent.setPackage("com.google.android.apps.maps")
                try {
                    context.startActivity(mapIntent)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, context.getString(R.string.Maps_not_installed), Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .navigationBarsPadding()
                .size(mainActionFabSize),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            elevation = FloatingActionButtonDefaults.elevation()
        ) {
            Icon(
                imageVector = Icons.Filled.Navigation,
                contentDescription = stringResource(id = R.string.navigate_to_location_desc)
            )
        }
    }
}