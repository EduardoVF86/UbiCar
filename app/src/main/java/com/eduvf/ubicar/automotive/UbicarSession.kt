package com.eduvf.ubicar.automotive

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session
import com.eduvf.ubicar.automotive.screens.LoadingScreen

class UbicarSession : Session() {

    // Devuelve la pantalla inicial que se mostrará en Android Auto
    override fun onCreateScreen(intent: Intent): Screen {

        return LoadingScreen(carContext)
    }
}