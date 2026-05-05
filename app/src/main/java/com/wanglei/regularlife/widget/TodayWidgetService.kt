package com.wanglei.regularlife.widget

import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.wanglei.regularlife.R
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.data.entity.Task
import com.wanglei.regularlife.util.DateUtils
import kotlinx.coroutines.runBlocking
import java.util.Calendar

class TodayWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        TodayWidgetFactory(applicationContext as ReminderApp)
}

private class TodayWidgetFactory(private val app: ReminderApp) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<Task> = emptyList()

    override fun onCreate() { /* lazy load in onDataSetChanged */ }

    override fun onDataSetChanged() {
        val (start, end) = todayRange()
        tasks = runBlocking {
            app.database.taskDao().findAllActive()
        }.filter { it.triggerTime in start until end }.sortedBy { it.triggerTime }
    }

    override fun onDestroy() { tasks = emptyList() }

    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews {
        val task = tasks[position]
        val views = RemoteViews(app.packageName, R.layout.widget_item)
        views.setTextViewText(R.id.item_title, task.title)
        views.setTextViewText(R.id.item_time, DateUtils.formatTime(task.triggerTime))
        val fill = Intent()
        views.setOnClickFillInIntent(R.id.item_title, fill)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = tasks.getOrNull(position)?.id ?: position.toLong()
    override fun hasStableIds(): Boolean = true

    private fun todayRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = start + 24 * 60 * 60 * 1000L
        return start to end
    }
}
