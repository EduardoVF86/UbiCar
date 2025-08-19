package com.eduvf.ubicar.ui.base

import android.util.Log
import androidx.fragment.app.FragmentActivity
import com.eduvf.ubicar.auth.AppAuthStatus

abstract class BaseActivity : FragmentActivity() {

    /**
     * Método abstracto que las subclases deben implementar para manejar
     * la lógica de re-autenticación cuando el timeout ha expirado.
     * Esto típicamente implicará reiniciar el flujo de autenticación local de la Activity.
     */
    protected abstract fun onAuthTimeoutExpired()

    override fun onStop() {
        super.onStop()
        if (AppAuthStatus.isUnlocked) {
            AppAuthStatus.lastBackgroundedTimestamp = System.currentTimeMillis()
            Log.d("BaseActivity_Lifecycle", "onStop: App desbloqueada. Guardando marca de tiempo de segundo plano: ${AppAuthStatus.lastBackgroundedTimestamp}")
        }
    }

    override fun onResume() {
        super.onResume()

        if (AppAuthStatus.isUnlocked) {
            if (AppAuthStatus.lastBackgroundedTimestamp > 0L) {
                val timeInBackground = System.currentTimeMillis() - AppAuthStatus.lastBackgroundedTimestamp
                if (timeInBackground > AppAuthStatus.AUTH_TIMEOUT_MS) {
                    Log.i("BaseActivity_Lifecycle", "Timeout de autenticación después de ${timeInBackground}ms. Forzando re-autenticación.")
                    AppAuthStatus.setUnlocked(false)
                    AppAuthStatus.lastBackgroundedTimestamp = 0L
                    onAuthTimeoutExpired()
                }
            }
        }

        if (AppAuthStatus.isUnlocked) {
            AppAuthStatus.lastBackgroundedTimestamp = 0L
            Log.d("BaseActivity_Lifecycle", "onResume: App desbloqueada. Reiniciando marca de tiempo de segundo plano.")
        }
    }
}