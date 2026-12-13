package es.enylrad.luzhora.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import es.enylrad.luzhora.core.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PriceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val action = intent?.action ?: return
        if (action !in HANDLED_ACTIONS) return
        if (!context.hasNotificationPermission()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!UserPreferencesRepository(appContext).isNotificationsEnabled()) return@launch
                PriceForegroundService.start(appContext)
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Unable to start PriceForegroundService for action $action", e)
            } catch (e: SecurityException) {
                Log.w(TAG, "Missing permission to start PriceForegroundService for action $action", e)
            } finally {
                pendingResult.finish()
            }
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
