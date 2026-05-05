package com.wanglei.regularlife.notification

object NotificationConstants {

    const val CHANNEL_DEFAULT = "reminder_default"
    const val CHANNEL_HIGH = "reminder_high"
    const val CHANNEL_URGENT = "reminder_urgent"

    const val GROUP_REMINDERS = "reminders_group"

    const val ACTION_COMPLETE = "com.wanglei.regularlife.ACTION_COMPLETE"
    const val ACTION_SNOOZE = "com.wanglei.regularlife.ACTION_SNOOZE"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

    const val DEFAULT_SNOOZE_MINUTES = 10
}
