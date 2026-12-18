package com.netvpn.app

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

/**
 * Cortar = abrir una VPN que captura todo el tráfico y no lo reenvía a ningún lado.
 * Devolver = cerrar esa VPN (stopService).
 */
class CutVpnService : VpnService() {

    private var tunnel: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (tunnel == null) {
            try {
                tunnel = Builder()
                    .setSession("NET VPN")
                    .addAddress("10.255.0.2", 32)
                    .addAddress("fd00:255::2", 128)
                    .addRoute("0.0.0.0", 0)
                    .addRoute("::", 0)
                    .establish()
            } catch (e: Exception) {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun closeTunnel() {
        try {
            tunnel?.close()
        } catch (e: Exception) {
        }
        tunnel = null
    }

    override fun onRevoke() {
        closeTunnel()
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        closeTunnel()
        super.onDestroy()
    }
}
