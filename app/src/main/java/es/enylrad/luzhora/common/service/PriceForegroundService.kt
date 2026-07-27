package es.enylrad.luzhora.common.service

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationManagerCompat
import es.enylrad.luzhora.common.notification.ID_NOTIFICATION_PRICE
import es.enylrad.luzhora.common.notification.buildPriceNotification
import es.enylrad.luzhora.common.notification.createPriceNotificationChannel
import es.enylrad.luzhora.data.util.getPrice
import java.util.concurrent.TimeUnit

class PriceForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            val price = getPrice()
            val notification = buildPriceNotification(price)
            NotificationManagerCompat.from(this@PriceForegroundService)
                .notify(ID_NOTIFICATION_PRICE, notification)
            handler.postDelayed(this, TimeUnit.HOURS.toMillis(1))
        }
    }

    override fun onCreate() {
        super.onCreate()
        createPriceNotificationChannel()
        val price = getPrice()
        val notification = buildPriceNotification(price)
        startForeground(ID_NOTIFICATION_PRICE, notification)
        handler.postDelayed(updateRunnable, TimeUnit.HOURS.toMillis(1))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(updateRunnable)
        super.onDestroy()
    }
}