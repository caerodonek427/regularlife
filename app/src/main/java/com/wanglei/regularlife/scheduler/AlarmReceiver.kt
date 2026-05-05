package com.wanglei.regularlife.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.data.entity.RepeatType
import com.wanglei.regularlife.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 闹钟触发接收器。使用 goAsync() 让短时协程得以完成。
 * 通知逻辑占位，06 模块接入 NotificationHelper 后补齐。
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_ALARM_TRIGGER) return
        val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0) return

        val pending = goAsync()
        val app = context.applicationContext as ReminderApp
        val repository = app.repository
        val scheduler = AlarmScheduler(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = repository.findById(taskId) ?: run {
                    Log.w(TAG, "onReceive: task not found, id=$taskId")
                    return@launch
                }
                Log.d(TAG, "trigger task=${task.id} title=${task.title}")

                NotificationHelper(context.applicationContext).showReminder(task)

                if (task.repeatType != RepeatType.NONE) {
                    val next = RepeatCalculator.nextTriggerTime(task)
                    if (next != null) {
                        repository.updateTriggerTime(task.id, next)
                        val refreshed = repository.findById(task.id)
                        if (refreshed != null) scheduler.schedule(refreshed)
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "onReceive error", t)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
    }
}
