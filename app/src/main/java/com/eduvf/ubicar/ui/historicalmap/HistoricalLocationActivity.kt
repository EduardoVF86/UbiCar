package com.eduvf.ubicar.ui.historicalmap

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import com.eduvf.ubicar.R
import com.eduvf.ubicar.ui.base.BaseActivity
import com.eduvf.ubicar.ui.historicalmap.components.HistoricalLocationScreen
import com.eduvf.ubicar.ui.theme.UbiCarTheme

class HistoricalLocationActivity : BaseActivity() {

    companion object {
        const val EXTRA_LATITUDE = "extra_latitude"
        const val EXTRA_LONGITUDE = "extra_longitude"
        const val EXTRA_VEHICLE_NAME = "extra_vehicle_name"
        const val EXTRA_TIMESTAMP = "extra_timestamp"
        private const val TAG = "HistLocationActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val latitude = intent.getDoubleExtra(EXTRA_LATITUDE, 999.0)
        val longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, 999.0)
        val vehicleName = intent.getStringExtra(EXTRA_VEHICLE_NAME) ?: getString(R.string.default_vehicle_name)
        val timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, 0L)

        if (latitude == 999.0 || longitude == 999.0) {
            Log.e(TAG, "Datos de latitud/longitud histórica no válidos.")
            Toast.makeText(this, getString(R.string.error_invalid_historical_location_data), Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setContent {
            val useDarkTheme = isSystemInDarkTheme()

            LaunchedEffect(useDarkTheme) {
                val window = this@HistoricalLocationActivity.window
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }

            UbiCarTheme(darkTheme = useDarkTheme) {
                HistoricalLocationScreen(
                    latitude = latitude,
                    longitude = longitude,
                    vehicleName = vehicleName,
                    timestamp = timestamp,
                    onBackClicked = { finish() }
                )
            }
        }
    }

    override fun onAuthTimeoutExpired() {
        Log.i(TAG, "onAuthTimeoutExpired: Timeout detectado por BaseActivity. Cerrando HistoricalLocationActivity.")
        Toast.makeText(this, getString(R.string.auth_session_expired_closing), Toast.LENGTH_SHORT).show()
        finish()
    }
}