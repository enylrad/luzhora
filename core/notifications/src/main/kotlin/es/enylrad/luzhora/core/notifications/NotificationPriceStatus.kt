package es.enylrad.luzhora.core.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import es.enylrad.luzhora.core.designsystem.colorRes
import es.enylrad.luzhora.core.designsystem.labelRes
import es.enylrad.luzhora.core.tariff.TariffPeriod

const val ID_NOTIFICATION_PRICE = 1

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

fun Context.buildPriceNotification(period: TariffPeriod): Notification {
    val channelId = getString(R.string.channel_id)

    return NotificationCompat.Builder(this, channelId)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(getString(period.labelRes()))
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
