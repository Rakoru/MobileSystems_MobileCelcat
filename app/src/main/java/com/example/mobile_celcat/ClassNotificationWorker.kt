package com.example.mobile_celcat

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.io.File
import java.util.Calendar

class ClassNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        try {
            val context = applicationContext

            val prefs = context.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
            val cachedGroupId = prefs.getString("cached_group_id", null) ?: return Result.success()
            val isPermanent = prefs.getBoolean("is_permanent_notif", false)

            val file = File(context.filesDir, "cached_schedule.json")
            if (!file.exists()) return Result.success()
            val rawJson = file.readText()

            val repository = CelcatRepository()
            val (parsedEvents, _) = repository.parseCelcatResponse(rawJson, cachedGroupId)

            val now = Calendar.getInstance()
            val currentDayOfWeek = now.get(Calendar.DAY_OF_WEEK)

            val currentMsFromMidnight = (
                    now.get(Calendar.HOUR_OF_DAY) * 3600_000 +
                            now.get(Calendar.MINUTE) * 60_000 +
                            now.get(Calendar.SECOND) * 1_000
                    ).toLong()

            val todayEvents = parsedEvents.filter { event ->
                event.dayOfWeek == (currentDayOfWeek - 2 + 7) % 7
            }.sortedBy { it.startMs }

            val upcomingEvent = todayEvents.firstOrNull { it.startMs > currentMsFromMidnight }
            val notificationManager = MobileCelcatNotificationManager(context)

            if (upcomingEvent != null) {
                val diffMs = upcomingEvent.startMs - currentMsFromMidnight
                val diffMinutes = diffMs / (1000 * 60)

                val offsetText = when {
                    diffMinutes >= 60 -> "${diffMinutes / 60}h ${diffMinutes % 60}m"
                    else -> "${diffMinutes}m"
                }

                if (isPermanent || diffMinutes <= 30) {
                    notificationManager.showUpcomingClassNotification(
                        subject = upcomingEvent.title.ifBlank { "Class" },
                        room = upcomingEvent.location,
                        offsetText = offsetText,
                        isPermanent = isPermanent
                    )
                    return Result.success()
                }
            }

            notificationManager.dismissNotification()
            return Result.success()

        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }
}