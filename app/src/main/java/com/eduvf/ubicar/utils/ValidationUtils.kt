package com.eduvf.ubicar.utils

import android.util.Log // Para logs de advertencia
import java.util.Locale // Importar Locale para toUpperCase
import java.util.regex.Pattern

object ValidationUtils {

    /**
     * Códigos de país ISO 3166-1 alfa-2 que podríamos soportar.
     * Esto facilita la referencia y la adición de nuevos países.
     */
    object CountryCodes {
        const val SPAIN = "ES"
        // const val GERMANY = "DE" // Ejemplo para futura expansión
        // const val FRANCE = "FR"  // Ejemplo para futura expansión
        // const val PORTUGAL = "PT"// Ejemplo para futura expansión
    }

    // Expresión regular para el formato estándar español (NNNN LLL) después de normalizar.
    // NNNN: 4 dígitos.
    // LLL: 3 letras consonantes (B,C,D,F,G,H,J,K,L,M,N,P,R,S,T,V,W,X,Y,Z).
    // No se incluyen vocales (A,E,I,O,U), ni Ñ, ni Q.
    private const val SPANISH_PLATE_REGEX_PATTERN = "^\\d{4}[BCDFGHJKLMNPRSTVWXYZ]{3}$"
    private val spanishPlatePattern: Pattern = Pattern.compile(SPANISH_PLATE_REGEX_PATTERN)

    // Podría tener un Map para otros patrones de regex si añades más países:
    // private val regexPatternsByCountry = mapOf(
    //     CountryCodes.SPAIN to spanishPlatePattern,
    //     // CountryCodes.GERMANY to Pattern.compile("...regex para Alemania...")
    // )

    /**
     * Normaliza una cadena de matrícula a un formato base para la validación:
     * la convierte a mayúsculas y elimina espacios en blanco y guiones.
     * @param plate La matrícula original.
     * @return La matrícula normalizada.
     */
    private fun normalizePlateInput(plate: String): String {
        return plate.uppercase(Locale.getDefault()).replace(" ", "").replace("-", "")
    }

    /**
     * Valida si una matrícula dada es válida para un país específico.
     * @param plate La matrícula a validar.
     * @param countryCode El código ISO del país (ej. "ES" de CountryCodes).
     * @return `true` si es válida para ese país y formato conocido, `false` en caso contrario.
     */
    fun isValidPlateNumber(plate: String?, countryCode: String): Boolean {
        if (plate.isNullOrBlank()) {
            return false
        }
        val normalizedPlate = normalizePlateInput(plate)

        return when (countryCode) {
            CountryCodes.SPAIN -> {
                spanishPlatePattern.matcher(normalizedPlate).matches()
            }
            // --- Casos para otros países europeos irían aquí ---
            // CountryCodes.GERMANY -> {
            //     val pattern = regexPatternsByCountry[CountryCodes.GERMANY]
            //     return pattern?.matcher(normalizedPlate)?.matches() ?: false
            // }
            else -> {
                // Comportamiento por defecto para códigos de país no implementados:
                // Por ahora, si el país no es España, consideramos la matrícula como no válida.
                Log.w("ValidationUtils", "Validación no implementada para el código de país: $countryCode. Matrícula '$plate' se considera inválida.")
                false
            }
        }
    }

    /**
     * Obtiene la matrícula en un formato canónico/estándar para almacenamiento,
     * si la matrícula es válida para el país dado.
     * @param plate La matrícula original.
     * @param countryCode El código ISO del país.
     * @return La matrícula en formato canónico (ej. "1234BCD" para España) si es válida,
     * o null si no es válida o el formato no se puede normalizar.
     */
    fun getCanonicalPlateFormat(plate: String?, countryCode: String): String? {
        if (plate.isNullOrBlank()) {
            return null
        }

        val normalizedForValidation = normalizePlateInput(plate)

        if (!isValidPlateNumber(normalizedForValidation, countryCode)) {
            return null
        }

        // Podría añadir lógica para formatear de manera diferente para almacenamiento si es necesario
        // (ej. añadir un espacio "NNNN LLL" para España si lo prefieres para guardar).
        return when (countryCode) {
            CountryCodes.SPAIN -> {
                normalizedForValidation
            }
            // --- Lógica para formato canónico de otros países ---
            else -> {
                // Si isValidPlateNumber se modificara para devolver true para otros países no definidos,
                // aquí decidirías qué devolver. Como actualmente devuelve false, este 'else' no se alcanzaría
                // para countryCodes desconocidos si la validación falla.
                // Si la validación pasara, devolver la entrada normalizada podría ser un default razonable.
                normalizedForValidation
            }
        }
    }
}