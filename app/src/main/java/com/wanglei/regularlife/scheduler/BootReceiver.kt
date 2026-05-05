package com.wanglei.regularlife.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.wanglei.regularlife.ReminderApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 重启后恢复所有活动任务的闹钟。
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pending = goAsync()
        val app = context.applicationContext as ReminderApp
        val repository = app.repository
        val scheduler = AlarmScheduler(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tasks = repository.findAllActive()
                Log.d(TAG, "boot restore: action=$action count=${tasks.size}")
                scheduler.rescheduleAll(tasks)
            } catch (t: Throwable) {
                Log.e(TAG, "boot restore error", t)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
