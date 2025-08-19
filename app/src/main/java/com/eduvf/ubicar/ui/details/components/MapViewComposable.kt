package com.eduvf.ubicar.ui.details.components

import android.os.Bundle
import android.util.Log
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.eduvf.ubicar.ui.details.VehicleDetailsActivity
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import android.graphics.Color as AndroidColor

@Composable
fun MapViewComposable(
    mapView: MapView,
    modifier: Modifier = Modifier,
    onMapReady: (GoogleMap) -> Unit
) {
    val tag = VehicleDetailsActivity.MAP_UPDATE_TAG
    val currentMapView = remember { mapView }

    AndroidView(
        factory = {
            Log.d(tag, "AndroidView factory for MapView.")
            currentMapView.apply {
                getMapAsync(onMapReady)
            }
        },
        modifier = modifier,
        update = { }
    )
}

@Composable
fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    val mapView = remember {
        MapView(context).apply {
            if (isDark) {
                setBackgroundColor(AndroidColor.parseColor("#FF242f3e"))
            } else {
                setBackgroundColor(AndroidColor.WHITE)
            }
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        val lifecycle = lifecycleOwner.lifecycle
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(Bundle())
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycle.removeObserver(lifecycleObserver)
        }
    }
    return mapView
}