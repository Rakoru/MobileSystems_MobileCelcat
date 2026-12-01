package com.example.mobile_celcat

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

class MobileCelcatNotificationManager(context: Context) {

    private val appContext = context.applicationContext
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_ID = "upcoming_class_channel_v2"
        const val NOTIFICATION_ID = 1001
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Upcoming Classes",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Shows notifications for upcoming scheduled classes."
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun showUpcomingClassNotification(
        subject: String,
        room: String,
        offsetText: String,
        isPermanent: Boolean
    ) {
        val locationText = if (room.isNotBlank()) " in $room" else ""
        val contentText = "$subject$locationText will begin in $offsetText"

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Next Class")
            .setContentText(contentText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(contentText)
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(isPermanent)
            .setOnlyAlertOnce(false)

        notificationManager.notify(NOTIFICATION_ID, builder.build())
    }

    fun dismissNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }
}