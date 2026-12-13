package es.enylrad.luzhora.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class PriceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val action = intent?.action ?: return
        if (action !in HANDLED_ACTIONS) return
        if (!context.hasNotificationPermission()) return

        val serviceIntent = Intent(context, PriceForegroundService::class.java)
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Unable to start PriceForegroundService for action $action", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing permission to start PriceForegroundService for action $action", e)
        }
    }

    private companion object {
        const val TAG = "PriceBroadcastReceiver"
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            PriceForegroundService.ACTION_REFRESH_TARIFF,
        )
    }
}
