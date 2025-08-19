package com.eduvf.ubicar.utils

import android.content.Context
import android.util.Log
import com.eduvf.ubicar.R
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.MapStyleOptions

fun applyAppMapStyle(
    map: GoogleMap?,
    isDark: Boolean,
    context: Context,
    logTag: String = "MapStyle"
) {
    map?.let { currentMap ->
        val styleSuccessfullyApplied: Boolean
        try {
            styleSuccessfullyApplied = if (isDark) {
                currentMap.setMapStyle(
                    MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_dark)
                )
            } else {
                currentMap.setMapStyle(null)
            }

            if (!styleSuccessfullyApplied) {
                Log.e(logTag, "Error aplicando el estilo del mapa (oscuro: $isDark).")
            } else {

            }
        } catch (e: Exception) {
            Log.e(logTag, "Excepción aplicando el estilo del mapa (oscuro: $isDark).", e)
        }
    }
}