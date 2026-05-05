package com.wanglei.regularlife

import android.app.Application
import com.wanglei.regularlife.data.database.AppDatabase
import com.wanglei.regularlife.data.repository.IdeaRepository
import com.wanglei.regularlife.data.repository.TaskRepository
import com.wanglei.regularlife.notification.NotificationHelper
import com.wanglei.regularlife.scheduler.ReminderForegroundService
import com.wanglei.regularlife.worker.RescheduleWorker

class ReminderApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: TaskRepository by lazy { TaskRepository(database.taskDao()) }
    val ideaRepository: IdeaRepository by lazy { IdeaRepository(database.ideaDao()) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper(this).ensureChannels()
        RescheduleWorker.schedule(this)
        // ReminderForegroundService.start() 改从 MainActivity.onCreate 触发，
        // 避免 Android 14+ "后台启动前台服务" 限制 (uidState=CEM 下 FGS DENIED)
    }
}
