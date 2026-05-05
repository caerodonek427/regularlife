package com.wanglei.regularlife.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.wanglei.regularlife.MainActivity
import com.wanglei.regularlife.R
import com.wanglei.regularlife.data.entity.Priority
import com.wanglei.regularlife.data.entity.Task
import com.wanglei.regularlife.ui.dialog.SnoozePickerActivity

/**
 * 通知发送与渠道管理。
 */
class NotificationHelper(private val context: Context) {

    private val manager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        // One-time migration: recreate urgent channel so USAGE_ALARM audio attributes take
        // effect. Android's createNotificationChannels is a no-op on channels that already
        // exist, so we must delete-then-recreate. Guarded by prefs so we only do it once.
        val prefs = context.getSharedPreferences("regularlife_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("urgent_alarm_migrated_v1", false)) {
            manager.deleteNotificationChannel(NotificationConstants.CHANNEL_URGENT)
            prefs.edit().putBoolean("urgent_alarm_migrated_v1", true).apply()
        }

        val notifSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: notifSound
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(
                NotificationConstants.CHANNEL_DEFAULT,
                "常规提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "普通优先级任务提醒"
                enableVibration(true)
                setSound(notifSound, null)
            },
            NotificationChannel(
                NotificationConstants.CHANNEL_HIGH,
                "重要提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "高优先级任务，横幅弹出"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 300, 500)
                setSound(notifSound, null)
            },
            // Why USAGE_ALARM on urgent channel: Magic OS/HyperOS downgrade 3rd-party HIGH
            // channels to DEFAULT(3), which normally silences sound. USAGE_ALARM stream is
            // routed through the alarm volume path that survives the downgrade and DND.
            NotificationChannel(
                NotificationConstants.CHANNEL_URGENT,
                "紧急提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "紧急任务，全屏 + 持续震动"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 500)
                setSound(alarmSound, alarmAttrs)
                setBypassDnd(true)
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun showReminder(task: Task) {
        // Why all priorities funnel into CHANNEL_URGENT: Magic OS/HyperOS silently downgrade
        // 3rd-party IMPORTANCE_HIGH channels to DEFAULT(3), killing sound/vibrate even after
        // user manually enables them. Only CHANNEL_URGENT (which the user has validated in
        // system settings on 2026-04-20) reliably rings. Per-task soundEnabled/vibrateEnabled
        // + category=ALARM still give users the same control surface.
        val channelId = NotificationConstants.CHANNEL_URGENT

        val notificationId = task.id.toInt()

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(task.title)
            .setContentText(task.notes.ifBlank { "到点啦" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(task.notes.ifBlank { task.title }))
            .setContentIntent(buildContentIntent(task.id))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setGroup(NotificationConstants.GROUP_REMINDERS)
            .setPriority(priorityFor(task))
            .addAction(
                android.R.drawable.ic_menu_save,
                "完成",
                buildActionIntent(task.id, NotificationConstants.ACTION_COMPLETE, 0)
            )
            .addAction(
                android.R.drawable.ic_menu_recent_history,
                "稍后提醒",
                buildSnoozePickerIntent(task.id)
            )

        if (!task.soundEnabled) builder.setSilent(true)
        // Why setVibrate([0]) instead of a pattern: vibration is handed off to VibrationService
        // so it can loop until the user taps Complete/Snooze/opens the app. If we also pass a
        // pattern here, the system fires a one-shot burst that overlaps the service's loop.
        if (task.vibrateEnabled) builder.setVibrate(longArrayOf(0))

        if (task.priority == Priority.URGENT) {
            builder.setFullScreenIntent(buildContentIntent(task.id), true)
        }

        NotificationManagerCompat.from(context).apply {
            try {
                notify(notificationId, builder.build())
            } catch (_: SecurityException) {
                // 未授予 POST_NOTIFICATIONS 权限，静默忽略
            }
        }

        if (task.vibrateEnabled) VibrationService.start(context)
    }

    fun cancel(taskId: Long) {
        NotificationManagerCompat.from(context).cancel(taskId.toInt())
        VibrationService.stop(context)
    }

    private fun priorityFor(task: Task): Int = when (task.priority) {
        Priority.URGENT -> NotificationCompat.PRIORITY_MAX
        Priority.HIGH -> NotificationCompat.PRIORITY_HIGH
        Priority.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
        Priority.LOW -> NotificationCompat.PRIORITY_LOW
    }

    private fun buildContentIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(NotificationConstants.EXTRA_TASK_ID, taskId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildSnoozePickerIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, SnoozePickerActivity::class.java).apply {
            putExtra(NotificationConstants.EXTRA_TASK_ID, taskId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        return PendingIntent.getActivity(
            context,
            taskId.toInt() + 2_000_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionIntent(taskId: Long, action: String, snoozeMinutes: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationConstants.EXTRA_TASK_ID, taskId)
            if (snoozeMinutes > 0) {
                putExtra(NotificationConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
        }
        val requestCode = (taskId.toInt() * 10) + when (action) {
            NotificationConstants.ACTION_COMPLETE -> 1
            NotificationConstants.ACTION_SNOOZE -> 2
            else -> 0
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
