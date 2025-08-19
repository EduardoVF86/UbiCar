package com.eduvf.ubicar.ui.main.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
// Importación de Text ya no es necesaria aquí si eliminamos el mensaje de vacío.
import androidx.compose.runtime.Composable
// import androidx.compose.ui.Alignment // Ya no es necesario para el Box de mensaje vacío
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eduvf.ubicar.data.local.VehicleEntity

@Composable
fun VehicleGrid(
    vehicles: List<VehicleEntity>,
    isSelectionModeActive: Boolean,
    selectedIds: Set<Long>,
    onVehicleClick: (Long) -> Unit,
    onVehicleLongClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 100.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(vehicles, key = { it.id }) { vehicle ->
            VehicleButton(
                vehicle = vehicle,
                isSelected = vehicle.id in selectedIds,
                isSelectionModeActive = isSelectionModeActive,
                onItemClick = onVehicleClick,
                onItemLongClick = onVehicleLongClick
            )
        }
    }
}