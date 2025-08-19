package com.eduvf.ubicar.automotive

import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import com.eduvf.ubicar.R

class UbicarCarAppService : CarAppService() {

    // Validador de Host (necesario por seguridad)
    override fun createHostValidator(): HostValidator {
        // Permite conexiones desde cualquier host en modo debug,
        // pero en producción deberías restringirlo.
        // return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR // Desaconsejado para producción
        return if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(R.array.custom_hosts_allowlist)
                .build()
        }
    }

    override fun onCreateSession(): Session {
        return UbicarSession()
    }
}