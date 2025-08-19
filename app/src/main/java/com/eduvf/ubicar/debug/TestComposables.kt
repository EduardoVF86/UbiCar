package com.eduvf.ubicar.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun MinimalSwitchTestScreen() {
    var isSwitchChecked by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Prueba de Switch Aislado",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(24.dp))
        Switch(
            checked = isSwitchChecked,
            onCheckedChange = { newCheckedState ->
                isSwitchChecked = newCheckedState
            }
        )
        Spacer(Modifier.height(16.dp))
        Text("Estado del Switch: $isSwitchChecked")
    }
}

@Preview(showBackground = true)
@Composable
fun MinimalSwitchTestScreenPreview() {
    com.eduvf.ubicar.ui.theme.UbiCarTheme {
        MinimalSwitchTestScreen()
    }
}