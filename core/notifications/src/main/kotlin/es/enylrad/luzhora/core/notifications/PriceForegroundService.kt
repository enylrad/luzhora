package es.enylrad.luzhora.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import es.enylrad.luzhora.core.tariff.TariffPeriod
import es.enylrad.luzhora.core.tariff.getTariffPeriod
import es.enylrad.luzhora.core.tariff.nextTariffChangeMillis

class PriceForegroundService : Service() {

    private var lastPeriod: TariffPeriod? = null

    private val systemEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val currentPeriod = getTariffPeriod()
            val clockChanged = intent?.action != Intent.ACTION_SCREEN_ON
            if (currentPeriod != lastPeriod || clockChanged) {
                refreshNotification(currentPeriod)
                scheduleNextRefresh()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        registerSystemEventsReceiver()
        startPriceForeground()
        scheduleNextRefresh()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasNotificationPermission()) {
            cancelScheduledRefresh(this)
            stopSelf()
            return START_NOT_STICKY
        }
        startPriceForeground()
        scheduleNextRefresh()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterReceiver(systemEventsReceiver)
        super.onDestroy()
    }

    private fun registerSystemEventsReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            systemEventsReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    private fun startPriceForeground() {
        createPriceNotificationChannel()
        val period = getTariffPeriod()
        lastPeriod = period
        val notification = buildPriceNotification(period)
        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, ID_NOTIFICATION_PRICE, notification, foregroundServiceType)
    }

    private fun refreshNotification(period: TariffPeriod) {
        val canPostNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        if (!canPostNotifications) return
        lastPeriod = period
        val notification = buildPriceNotification(period)
        NotificationManagerCompat.from(this).notify(ID_NOTIFICATION_PRICE, notification)
    }

    private fun scheduleNextRefresh() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMillis = nextTariffChangeMillis()
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAtMillis, refreshPendingIntent(this))
    }

    companion object {
        const val ACTION_REFRESH_TARIFF = "es.enylrad.luzhora.action.REFRESH_TARIFF"
        private const val REQUEST_CODE_REFRESH = 101

        fun start(context: Context) {
            val intent = Intent(context, PriceForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            cancelScheduledRefresh(context)
            context.stopService(Intent(context, PriceForegroundService::class.java))
        }

        private fun cancelScheduledRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(refreshPendingIntent(context))
        }

        private fun refreshPendingIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_REFRESH,
                Intent(context, PriceBroadcastReceiver::class.java).setAction(ACTION_REFRESH_TARIFF),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
    }
}
