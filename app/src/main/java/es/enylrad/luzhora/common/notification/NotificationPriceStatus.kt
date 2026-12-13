package es.enylrad.luzhora.common.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import es.enylrad.luzhora.R
import es.enylrad.luzhora.data.model.Price
import es.enylrad.luzhora.data.util.supportsOreo

const val ID_NOTIFICATION_PRICE = 1

fun Context.createPriceNotificationChannel() {
    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channelId = getString(R.string.channel_id)

    supportsOreo {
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
}

fun Context.buildPriceNotification(price: Price): Notification {
    val channelId = getString(R.string.channel_id)

    return NotificationCompat.Builder(this, channelId)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(getString(price.type))
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setColor(getColor(price.color))
        .setLocalOnly(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(true)
        .setAutoCancel(false)
        .setOngoing(true)
        .build()
}

fun Context.launchNotificationPrice() {
    createPriceNotificationChannel()
    val price = es.enylrad.luzhora.data.util.getPrice()
    val notification = buildPriceNotification(price)
    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.notify(ID_NOTIFICATION_PRICE, notification)
}
