package com.wanglei.regularlife.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.wanglei.regularlife.data.entity.Task

/**
 * 封装 AlarmManager，用 setAlarmClock() 绕过 Doze 模式。
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(task: Task) {
        if (!task.isEnabled || task.isCompleted) return

        val triggerAt = task.triggerTime - task.advanceMinutes * 60 * 1000L
        if (triggerAt < System.currentTimeMillis()) {
            Log.w(TAG, "schedule skip: task=${task.id} trigger in past ($triggerAt)")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarmManager.canScheduleExactAlarms()
        ) {
            Log.w(TAG, "schedule skip: cannot schedule exact alarms, task=${task.id}")
            return
        }

        val pending = buildPendingIntent(task.id, flagsForSchedule())
        val showIntent = buildShowPendingIntent(task.id)
        val info = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
        alarmManager.setAlarmClock(info, pending)
        Log.d(TAG, "scheduled task=${task.id} at=$triggerAt")
    }

    fun cancel(taskId: Long) {
        // Why nullable: FLAG_NO_CREATE returns null when the PendingIntent doesn't exist,
        // which is the normal case for "cancel" on a task that was never scheduled (e.g.
        // first save of a new task). Silently skipping is correct.
        val pending = buildPendingIntentOrNull(taskId, flagsForCancel()) ?: return
        alarmManager.cancel(pending)
        Log.d(TAG, "cancelled task=$taskId")
    }

    fun rescheduleAll(tasks: List<Task>) {
        tasks.forEach { schedule(it) }
    }

    private fun buildPendingIntent(taskId: Long, flags: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(context, taskId.toInt(), intent, flags)
    }

    private fun buildPendingIntentOrNull(taskId: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(context, taskId.toInt(), intent, flags)
    }

    private fun buildShowPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent().apply {
            setClassName(context.packageName, "$MAIN_ACTIVITY_CLASS")
            putExtra(EXTRA_TASK_ID, taskId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PendingIntent.getActivity(
            context,
            taskId.toInt() + 1_000_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun flagsForSchedule(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun flagsForCancel(): Int =
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE

    companion object {
        private const val TAG = "AlarmScheduler"
        const val ACTION_ALARM_TRIGGER = "com.wanglei.regularlife.ALARM_TRIGGER"
        const val EXTRA_TASK_ID = "extra_task_id"
        private const val MAIN_ACTIVITY_CLASS = "com.wanglei.regularlife.MainActivity"
    }
}
