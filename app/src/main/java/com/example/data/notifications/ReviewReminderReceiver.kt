package com.example.data.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.home.TaskCategory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ReviewReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val categoryName = intent?.getStringExtra(EXTRA_CATEGORY) ?: TaskCategory.WORK.name
        val category = runCatching { TaskCategory.valueOf(categoryName) }.getOrDefault(TaskCategory.WORK)
        val useAlarmSound = intent?.getBooleanExtra(EXTRA_ALARM_SOUND, true) ?: true
        val hour = intent?.getIntExtra(EXTRA_HOUR, -1) ?: -1
        val minute = intent?.getIntExtra(EXTRA_MINUTE, -1) ?: -1

        val withinWindow = if (hour >= 0 && minute >= 0) {
            val cal = Calendar.getInstance()
            ReviewReminderHelper.isWithinScheduledWindow(
                nowHour = cal.get(Calendar.HOUR_OF_DAY),
                nowMinute = cal.get(Calendar.MINUTE),
                scheduledHour = hour,
                scheduledMinute = minute,
                maxDeltaMinutes = 2,
            )
        } else {
            false
        }
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val alreadyNotified = hour >= 0 && minute >= 0 &&
            ReviewReminderHelper.wasNotifiedForSchedule(context, category, todayKey, hour, minute)

        if (withinWindow && !alreadyNotified) {
            val posted = ReviewReminderHelper.showReviewNotification(
                context = context,
                category = category,
                useAlarmSound = useAlarmSound,
            )
            if (posted) {
                ReviewReminderHelper.markNotifiedForSchedule(context, category, todayKey, hour, minute)
            }
        }
        if (hour >= 0 && minute >= 0) {
            ReviewReminderHelper.scheduleDailyReview(
                context = context,
                category = category,
                enabled = true,
                hour = hour,
                minute = minute,
                useAlarmSound = useAlarmSound,
                forceNextDay = true,
            )
        }
    }

    companion object {
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_ALARM_SOUND = "extra_alarm_sound"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
    }
}

object ReviewReminderHelper {
    private const val LEGACY_CHANNEL_ALARM = "noor_review_alarm_channel"
    private const val LEGACY_CHANNEL_STANDARD = "noor_review_standard_channel"
    private const val CHANNEL_ID_ALARM = "md_review_alarm_v2"
    private const val CHANNEL_ID_STANDARD = "md_review_alert_v2"
    private const val ALERT_PREFS = "md_review_alert_prefs"

    fun isWithinScheduledWindow(
        nowHour: Int,
        nowMinute: Int,
        scheduledHour: Int,
        scheduledMinute: Int,
        maxDeltaMinutes: Int = 2,
    ): Boolean {
        val nowTotal = nowHour.coerceIn(0, 23) * 60 + nowMinute.coerceIn(0, 59)
        val schedTotal = scheduledHour.coerceIn(0, 23) * 60 + scheduledMinute.coerceIn(0, 59)
        val diff = kotlin.math.abs(nowTotal - schedTotal)
        val circularDiff = minOf(diff, 1440 - diff)
        return circularDiff <= maxDeltaMinutes
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        val permGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!permGranted) return false
        return runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
    }

    private fun resolveToneUri(context: Context, useAlarmSound: Boolean): Uri {
        val candidates = if (useAlarmSound) {
            listOf(
                runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM) }.getOrNull(),
                runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION) }.getOrNull(),
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                Settings.System.DEFAULT_NOTIFICATION_URI,
            )
        } else {
            listOf(
                runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION) }.getOrNull(),
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                Settings.System.DEFAULT_NOTIFICATION_URI,
            )
        }
        return candidates.firstOrNull { it != null } ?: Settings.System.DEFAULT_NOTIFICATION_URI
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_ALARM) }
        runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_STANDARD) }

        val alarmTone = resolveToneUri(context, useAlarmSound = true)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ID_ALARM,
            "Daily Review Alarms",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Daily Work, Personal, and Goals review alarm reminders"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 280L, 140L, 280L)
            enableLights(true)
            setSound(alarmTone, alarmAttrs)
        }
        nm.createNotificationChannel(alarmChannel)

        val stdTone = resolveToneUri(context, useAlarmSound = false)
        val stdAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val stdChannel = NotificationChannel(
            CHANNEL_ID_STANDARD,
            "Daily Review Alerts",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Daily review reminders with notification tone"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 200L, 120L, 200L)
            enableLights(true)
            setSound(stdTone, stdAttrs)
        }
        nm.createNotificationChannel(stdChannel)
    }

    fun showReviewNotification(
        context: Context,
        category: TaskCategory,
        useAlarmSound: Boolean,
        pendingTaskCount: Int? = null,
    ): Boolean {
        if (!hasPostNotificationPermission(context)) {
            return false
        }
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReviewReminderReceiver.EXTRA_CATEGORY, category.name)
        }
        val pi = PendingIntent.getActivity(
            context,
            category.ordinal + 100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = "${category.label} Daily Review Due"
        val body = if (pendingTaskCount != null && pendingTaskCount > 0) {
            "You have $pendingTaskCount active ${category.label.lowercase()} task${if (pendingTaskCount == 1) "" else "s"} — tap to check your tasks list."
        } else {
            "Tap to open Workspace and check today's ${category.label.lowercase()} tasks list."
        }
        val channelId = if (useAlarmSound) CHANNEL_ID_ALARM else CHANNEL_ID_STANDARD
        val toneUri = resolveToneUri(context, useAlarmSound = useAlarmSound)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_review_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSound(toneUri)
            .setVibrate(longArrayOf(0L, 260L, 130L, 260L))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(if (useAlarmSound) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .addAction(
                R.drawable.ic_review_notification,
                "Check Tasks",
                pi,
            )
            .build()

        return runCatching {
            nm.notify(4000 + category.ordinal, notification)
            true
        }.getOrDefault(false)
    }

    fun wasNotifiedForSchedule(
        context: Context,
        category: TaskCategory,
        todayKey: String,
        hour: Int,
        minute: Int,
    ): Boolean {
        val prefs = context.getSharedPreferences(ALERT_PREFS, Context.MODE_PRIVATE)
        val expected = "${todayKey}_${hour}_$minute"
        return prefs.getString("notified_${category.name}", null) == expected
    }

    fun markNotifiedForSchedule(
        context: Context,
        category: TaskCategory,
        todayKey: String,
        hour: Int,
        minute: Int,
    ) {
        val prefs = context.getSharedPreferences(ALERT_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString("notified_${category.name}", "${todayKey}_${hour}_$minute").apply()
    }

    fun clearNotifiedForCategory(context: Context, category: TaskCategory) {
        val prefs = context.getSharedPreferences(ALERT_PREFS, Context.MODE_PRIVATE)
        prefs.edit().remove("notified_${category.name}").apply()
    }

    fun scheduleDailyReview(
        context: Context,
        category: TaskCategory,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        useAlarmSound: Boolean,
        forceNextDay: Boolean = false,
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val intent = Intent(context, ReviewReminderReceiver::class.java).apply {
            putExtra(ReviewReminderReceiver.EXTRA_CATEGORY, category.name)
            putExtra(ReviewReminderReceiver.EXTRA_ALARM_SOUND, useAlarmSound)
            putExtra(ReviewReminderReceiver.EXTRA_HOUR, safeHour)
            putExtra(ReviewReminderReceiver.EXTRA_MINUTE, safeMinute)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            3000 + category.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
        if (!enabled) return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }

    fun cancelNotification(context: Context, category: TaskCategory) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(4000 + category.ordinal)
    }
}
