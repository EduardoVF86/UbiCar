package com.eduvf.ubicar.ui.main.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.eduvf.ubicar.R
import com.eduvf.ubicar.utils.ValidationUtils
import android.util.Log

@Composable
fun AddVehicleDialog(
    onDismiss: () -> Unit,
    onAddVehicle: (name: String, matricula: String) -> Unit,
    externalMatriculaError: String? = null,
    initialName: String = "",
    initialMatricula: String = ""
) {
    var vehicleName by remember { mutableStateOf(initialName) }
    var matriculaInput by remember { mutableStateOf(initialMatricula) }


    var isMatriculaFormatValid by remember { mutableStateOf(true) }
    var matriculaHasBeenFocused by remember { mutableStateOf(false) }


    val displayMatriculaError: String? = if (externalMatriculaError != null && matriculaInput == initialMatricula) {
        externalMatriculaError
    } else if (!isMatriculaFormatValid && matriculaHasBeenFocused && matriculaInput.isNotEmpty()) {
        stringResource(R.string.error_add_vehicle_plate_invalid_format_generic) // CAMBIADO AQUÍ
    } else {
        null
    }

    val nameIsNotBlank = vehicleName.isNotBlank()

    val isExternalErrorObsoleteOrAbsent = externalMatriculaError == null || matriculaInput != initialMatricula
    val canSubmit = nameIsNotBlank &&
            matriculaInput.isNotBlank() &&
            isMatriculaFormatValid &&
            isExternalErrorObsoleteOrAbsent

    fun validateMatriculaFormatLocally(input: String) {
        isMatriculaFormatValid = if (input.isNotEmpty()) {
            ValidationUtils.isValidPlateNumber(input, ValidationUtils.CountryCodes.SPAIN)
        } else {
            true
        }
    }

    LaunchedEffect(matriculaInput, matriculaHasBeenFocused) {
        if (matriculaHasBeenFocused) {
            validateMatriculaFormatLocally(matriculaInput)
        }
    }


    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_vehicle_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = vehicleName,
                    onValueChange = { vehicleName = it },
                    label = { Text(stringResource(R.string.vehicle_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = false
                )
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = matriculaInput,
                    onValueChange = {
                        matriculaInput = it.uppercase().filter { char -> char.isLetterOrDigit() }
                        if (!matriculaHasBeenFocused) matriculaHasBeenFocused = true
                    },
                    label = { Text(stringResource(R.string.vehicle_plate_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = displayMatriculaError != null,
                    supportingText = {
                        if (displayMatriculaError != null) {
                            Text(displayMatriculaError, color = MaterialTheme.colorScheme.error)
                        } else {
                            Text(stringResource(R.string.info_matricula_format))
                        }
                    },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        capitalization = KeyboardCapitalization.Characters
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    matriculaHasBeenFocused = true
                    validateMatriculaFormatLocally(matriculaInput)

                    val currentCanSubmit = vehicleName.isNotBlank() &&
                            matriculaInput.isNotBlank() &&
                            isMatriculaFormatValid &&
                            (externalMatriculaError == null || matriculaInput != initialMatricula)

                    if (currentCanSubmit) {
                        onAddVehicle(vehicleName.trim(), matriculaInput.trim())

                    } else {
                        Log.d("AddVehicleDialog", "Submit bloqueado. NameNotBlank: ${vehicleName.isNotBlank()}, MatriculaNotBlank: ${matriculaInput.isNotBlank()}, FormatValid: $isMatriculaFormatValid, ExternalErrorRelevant: ${!(externalMatriculaError == null || matriculaInput != initialMatricula)}")
                    }
                },
                enabled = canSubmit
            ) {
                Text(stringResource(R.string.add_button))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(stringResource(R.string.cancel_button))
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    )
}