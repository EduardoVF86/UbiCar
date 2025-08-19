package com.eduvf.ubicar.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.eduvf.ubicar.R

/**
 * Define los identificadores de ruta para la navegación.
 * Estos son independientes del texto visible y son más robustos para la lógica de navegación.
 */
object BottomNavRoutes {
    const val HOME = "home_route"
    const val NOTIFICATIONS = "notifications_route"
    const val SETTINGS = "settings_route"
}

/**
 * Define la estructura de un ítem de navegación inferior.
 * @param labelResId El ID del recurso de string para la etiqueta visible.
 * @param icon El vector del icono a mostrar.
 * @param route La cadena de ruta única asociada con este ítem para la lógica de navegación.
 */
data class BottomNavItemData(
    @StringRes val labelResId: Int,
    val icon: ImageVector,
    val route: String
)


val bottomNavItemsList = listOf(
    BottomNavItemData(
        labelResId = R.string.bottom_nav_vehicles,
        icon = Icons.Filled.DirectionsCar,
        route = BottomNavRoutes.HOME
    ),
    BottomNavItemData(
        labelResId = R.string.bottom_nav_notifications,
        icon = Icons.Filled.Notifications,
        route = BottomNavRoutes.NOTIFICATIONS
    ),
    BottomNavItemData(
        labelResId = R.string.bottom_nav_settings,
        icon = Icons.Filled.Settings,
        route = BottomNavRoutes.SETTINGS
    )
)

@Composable
fun BottomNavigationBar(
    modifier: Modifier = Modifier,
    currentRoute: String?,
    onNavigate: (route: String) -> Unit
) {
    NavigationBar(modifier = modifier.fillMaxWidth()) {
        bottomNavItemsList.forEach { item ->
            val labelText = stringResource(id = item.labelResId)
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = labelText) },
                label = { Text(labelText) },
                selected = (item.route == currentRoute),
                onClick = { onNavigate(item.route) }
            )
        }
    }
}