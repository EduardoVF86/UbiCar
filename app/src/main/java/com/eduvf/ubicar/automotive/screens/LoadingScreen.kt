package com.eduvf.ubicar.automotive.screens

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import com.eduvf.ubicar.R

class LoadingScreen(carContext: CarContext) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        return MessageTemplate.Builder(carContext.getString(R.string.auto_loading_vehicles))
            .setHeaderAction(Action.APP_ICON)
            .setLoading(true)
            .build()

        // Alternativa con PaneTemplate:
        // return PaneTemplate.Builder(
        //     Pane.Builder()
        //         .setLoading(true)
        //         .build()
        // )
        //     .setHeaderAction(Action.APP_ICON)
        //     .setTitle(carContext.getString(R.string.auto_app_name_title))
        //     .build()
    }
}