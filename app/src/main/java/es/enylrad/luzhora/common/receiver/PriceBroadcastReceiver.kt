package es.enylrad.luzhora.common.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import es.enylrad.luzhora.common.service.PriceForegroundService

class PriceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val serviceIntent = Intent(context, PriceForegroundService::class.java)
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Unable to start PriceForegroundService from boot receiver", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing permission to start PriceForegroundService from boot receiver", e)
        }
    }

    private companion object {
        const val TAG = "PriceBroadcastReceiver"
    }
}
