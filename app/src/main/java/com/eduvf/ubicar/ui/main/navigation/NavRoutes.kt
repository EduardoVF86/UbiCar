package com.eduvf.ubicar.ui.main.navigation

/**
 * Define las pantallas principales de la aplicación para la lógica de navegación interna del ViewModel.
 */
enum class MainScreenRoute {
    HOME,
    NOTIFICATIONS,
    SETTINGS
}

/**
 * Define las cadenas de ruta únicas utilizadas por BottomNavigationBar y para la comunicación
 * con el MainViewModel. Estas son independientes del texto visible de las etiquetas.
 */
object BottomNavRoutes {
    const val HOME = "home_route"
    const val NOTIFICATIONS = "notifications_route"
    const val SETTINGS = "settings_route"
}