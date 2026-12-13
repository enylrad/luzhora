package es.enylrad.luzhora.common.service

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import es.enylrad.luzhora.common.notification.ID_NOTIFICATION_PRICE
import es.enylrad.luzhora.common.notification.buildPriceNotification
import es.enylrad.luzhora.common.notification.createPriceNotificationChannel
import es.enylrad.luzhora.data.util.getPrice
import java.util.concurrent.TimeUnit

class PriceForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            val canPostNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    this@PriceForegroundService,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            if (canPostNotifications) {
                val price = getPrice()
                val notification = buildPriceNotification(price)
                NotificationManagerCompat.from(this@PriceForegroundService)
                    .notify(ID_NOTIFICATION_PRICE, notification)
            }
            handler.postDelayed(this, TimeUnit.HOURS.toMillis(1))
        }
    }

    override fun onCreate() {
        super.onCreate()
        startPriceForeground()
        handler.postDelayed(updateRunnable, TimeUnit.HOURS.toMillis(1))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startPriceForeground()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(updateRunnable)
        super.onDestroy()
    }

    private fun startPriceForeground() {
        createPriceNotificationChannel()
        val price = getPrice()
        val notification = buildPriceNotification(price)
        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, ID_NOTIFICATION_PRICE, notification, foregroundServiceType)
    }
}
