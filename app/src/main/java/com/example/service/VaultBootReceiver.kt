package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.security.VaultCryptoStore

/**
 * Persists VaultMode protection across device restarts when Restricted Mode is active.
 */
class VaultBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }
        val store = VaultCryptoStore(context.applicationContext)
        val session = store.getSessionState()
        if (!session.isRestrictedActive) return

        val now = System.currentTimeMillis()
        if (session.sessionExpiresAtMs > 0L && now >= session.sessionExpiresAtMs) {
            store.deactivateRestrictedSession()
            return
        }

        VaultWatchdogService.start(context.applicationContext)
    }
}
