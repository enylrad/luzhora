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
import es.enylrad.luzhora.core.preferences.UserPreferencesRepository
import es.enylrad.luzhora.core.prices.PriceRepository
import es.enylrad.luzhora.core.tariff.TariffPeriod
import es.enylrad.luzhora.core.tariff.getTariffPeriod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class PriceForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var preferencesRepository: UserPreferencesRepository
    private lateinit var priceRepository: PriceRepository

    private var lastPeriod: TariffPeriod? = null
    private var lastHour: Int? = null

    private val systemEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val now = Calendar.getInstance()
            val currentPeriod = getTariffPeriod(now)
            val currentHour = now.get(Calendar.HOUR_OF_DAY)
            val clockChanged = intent?.action != Intent.ACTION_SCREEN_ON
            if (currentPeriod != lastPeriod || currentHour != lastHour || clockChanged) {
                refreshWithLivePriceAsync()
                scheduleNextHourlyRefresh()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(this)
        priceRepository = PriceRepository(this)
        registerSystemEventsReceiver()
        startPriceForeground()
        refreshWithLivePriceAsync()
        scheduleNextHourlyRefresh()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasNotificationPermission()) {
            cancelScheduledRefresh(this)
            stopSelf()
            return START_NOT_STICKY
        }
        startPriceForeground()
        refreshWithLivePriceAsync()
        scheduleNextHourlyRefresh()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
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

    private fun startPriceForeground(priceEurPerKwh: Double? = null) {
        createPriceNotificationChannel()
        val now = Calendar.getInstance()
        val period = getTariffPeriod(now)
        lastPeriod = period
        lastHour = now.get(Calendar.HOUR_OF_DAY)
        val notification = buildPriceNotification(period, priceEurPerKwh)
        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, ID_NOTIFICATION_PRICE, notification, foregroundServiceType)
    }

    private fun refreshWithLivePriceAsync() {
        serviceScope.launch {
            val now = Calendar.getInstance()
            val period = getTariffPeriod(now)
            val hour = now.get(Calendar.HOUR_OF_DAY)
            val zone = preferencesRepository.preferences.first().tariffZone
            val dailyPrices = priceRepository.getTodayPrices(zone = zone, calendar = now).getOrNull()
            val priceEurPerKwh = dailyPrices?.priceForHour(hour)?.priceEurPerKwh
            postNotification(period, hour, priceEurPerKwh)
        }
    }

    private fun postNotification(period: TariffPeriod, hour: Int, priceEurPerKwh: Double?) {
        val canPostNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        if (!canPostNotifications) return
        lastPeriod = period
        lastHour = hour
        val notification = buildPriceNotification(period, priceEurPerKwh)
        NotificationManagerCompat.from(this).notify(ID_NOTIFICATION_PRICE, notification)
    }

    private fun scheduleNextHourlyRefresh() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextHour = Calendar.getInstance().apply {
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.HOUR_OF_DAY, 1)
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextHour.timeInMillis, refreshPendingIntent(this))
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
