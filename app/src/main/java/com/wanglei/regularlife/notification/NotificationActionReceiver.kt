package com.wanglei.regularlife.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.scheduler.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 处理通知 Action（完成 / 稍后提醒）。
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val taskId = intent.getLongExtra(NotificationConstants.EXTRA_TASK_ID, -1L)
        if (taskId <= 0) return

        val pending = goAsync()
        val app = context.applicationContext as ReminderApp
        val repository = app.repository
        val scheduler = AlarmScheduler(context.applicationContext)
        val helper = NotificationHelper(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    NotificationConstants.ACTION_COMPLETE -> {
                        repository.markCompleted(taskId)
                        scheduler.cancel(taskId)
                        helper.cancel(taskId)
                        Log.d(TAG, "completed task=$taskId")
                    }
                    NotificationConstants.ACTION_SNOOZE -> {
                        val minutes = intent.getIntExtra(
                            NotificationConstants.EXTRA_SNOOZE_MINUTES,
                            NotificationConstants.DEFAULT_SNOOZE_MINUTES
                        )
                        val newTime = System.currentTimeMillis() + minutes * 60 * 1000L
                        repository.updateTriggerTime(taskId, newTime)
                        val task = repository.findById(taskId)
                        if (task != null) scheduler.schedule(task)
                        helper.cancel(taskId)
                        Log.d(TAG, "snoozed task=$taskId by ${minutes}m")
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "action error", t)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "NotifActionReceiver"
    }
}
