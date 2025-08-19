package com.eduvf.ubicar.auth

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Singleton para gestionar el estado de desbloqueo de la aplicación durante la sesión actual del proceso.
 */
object AppAuthStatus {

    private val _isUnlocked = AtomicBoolean(false)

    /**
     * Duración del timeout en milisegundos antes de requerir re-autenticación (5 minutos).
     */
    const val AUTH_TIMEOUT_MS = 5 * 60 * 1000L

    /**
     * Indica si la aplicación ha sido desbloqueada mediante autenticación biométrica
     * (o si la biometría está desactivada) durante la sesión actual del proceso.
     * Se reinicia a `false` cuando el proceso de la aplicación se inicia desde cero.
     */
    val isUnlocked: Boolean
        get() = _isUnlocked.get()

    /**
     * Marca de tiempo (en milisegundos) de la última vez que la aplicación, estando desbloqueada,
     * pasó a segundo plano (onStop).
     * Se utiliza para calcular si ha expirado el tiempo de sesión y se debe volver a autenticar.
     * Un valor de 0L indica que no hay una marca de tiempo válida (ej. la app está activa o se acaba de autenticar).
     */
    var lastBackgroundedTimestamp: Long = 0L

    /**
     * Establece el estado de desbloqueo de la aplicación.
     * Debería llamarse con `true` después de una autenticación exitosa o si la biometría
     * está desactivada y se concede el acceso.
     * Se podría llamar con `false` si se implementa un bloqueo explícito o un timeout de sesión.
     */
    fun setUnlocked(status: Boolean) {
        _isUnlocked.set(status)
    }
}