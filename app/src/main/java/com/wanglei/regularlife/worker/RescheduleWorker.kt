package com.wanglei.regularlife.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.data.entity.RepeatType
import com.wanglei.regularlife.scheduler.AlarmScheduler
import com.wanglei.regularlife.scheduler.RepeatCalculator
import java.util.concurrent.TimeUnit

/**
 * 每日兜底：扫描所有活动任务，把过期或未登记的闹钟重新登记。
 * 防止系统清理 Alarm 后任务静默失效。
 */
class RescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as ReminderApp
        val repository = app.repository
        val scheduler = AlarmScheduler(applicationContext)
        val now = System.currentTimeMillis()

        return try {
            val tasks = repository.findAllActive()
            for (task in tasks) {
                var current = task
                // 过期且为重复任务：顺延到未来首个时间点
                if (current.triggerTime < now && current.repeatType != RepeatType.NONE) {
                    var next = current.triggerTime
                    while (next < now) {
                        val calc = RepeatCalculator.nextTriggerTime(current.copy(triggerTime = next))
                        if (calc == null || calc <= next) break
                        next = calc
                    }
                    if (next != current.triggerTime) {
                        repository.updateTriggerTime(current.id, next)
                        current = current.copy(triggerTime = next)
                    }
                }
                scheduler.schedule(current)
            }
            Log.d(TAG, "reschedule ${tasks.size} tasks")
            Result.success()
        } catch (t: Throwable) {
            Log.e(TAG, "reschedule error", t)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "RescheduleWorker"
        const val WORK_NAME = "periodic_reschedule"

        // Why 15min: OEM (Magic OS/MIUI) freezes the app within seconds of backgrounding and can
        // reclaim pending AlarmManager alarms; WorkManager's minimum periodic interval is 15min,
        // and it survives app freezing as a JobScheduler job. Used as a safety net to re-register.
        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<RescheduleWorker>(
                repeatInterval = 15,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }
    }
}
