package es.enylrad.luzhora.core.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import es.enylrad.luzhora.core.designsystem.colorRes
import es.enylrad.luzhora.core.designsystem.labelRes
import es.enylrad.luzhora.core.tariff.TariffPeriod
import java.util.Locale

const val ID_NOTIFICATION_PRICE = 1

fun Context.hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

fun Context.createPriceNotificationChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channelId = getString(R.string.channel_id)
    val channel = NotificationChannel(
        channelId,
        getString(R.string.channel_title),
        NotificationManager.IMPORTANCE_LOW,
    ).apply {
        description = getString(R.string.channel_description)
        setShowBadge(false)
    }
    notificationManager.createNotificationChannel(channel)
}

fun Context.buildPriceNotification(
    period: TariffPeriod,
    priceEurPerKwh: Double? = null,
): Notification {
    val channelId = getString(R.string.channel_id)
    val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
    val contentIntent = launchIntent?.let { intent ->
        PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN_APP,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
    val baseTitle = getString(period.labelRes())
    val title = if (priceEurPerKwh != null) {
        "$baseTitle · ${String.format(Locale.getDefault(), "%.3f €/kWh", priceEurPerKwh)}"
    } else {
        baseTitle
    }

    return NotificationCompat.Builder(this, channelId)
        .apply {
            if (priceEurPerKwh != null) {
                setSmallIcon(createPriceStatusIcon(priceEurPerKwh))
            } else {
                setSmallIcon(R.drawable.ic_notification)
            }
        }
        .setLargeIcon(createTariffOrbBitmap(this, period))
        .setContentTitle(title)
        .setContentIntent(contentIntent)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setColor(ContextCompat.getColor(this, period.colorRes()))
        .setLocalOnly(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(true)
        .setAutoCancel(false)
        .setOngoing(true)
        .build()
}

private const val REQUEST_CODE_OPEN_APP = 100
