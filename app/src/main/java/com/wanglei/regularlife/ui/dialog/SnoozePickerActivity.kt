package com.wanglei.regularlife.ui.dialog

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.wanglei.regularlife.notification.NotificationActionReceiver
import com.wanglei.regularlife.notification.NotificationConstants
import com.wanglei.regularlife.ui.theme.RegularLifeTheme

/**
 * 透明 Activity：弹出 Snooze 时长对话框。
 * 点击选项后向 NotificationActionReceiver 发广播执行实际的 Snooze。
 */
class SnoozePickerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val taskId = intent.getLongExtra(NotificationConstants.EXTRA_TASK_ID, -1L)
        if (taskId <= 0) {
            finish()
            return
        }
        setContent {
            RegularLifeTheme {
                SnoozeDialog(
                    onPick = { minutes ->
                        sendSnooze(taskId, minutes)
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    private fun sendSnooze(taskId: Long, minutes: Int) {
        val intent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationConstants.ACTION_SNOOZE
            putExtra(NotificationConstants.EXTRA_TASK_ID, taskId)
            putExtra(NotificationConstants.EXTRA_SNOOZE_MINUTES, minutes)
        }
        sendBroadcast(intent)
    }
}

@Composable
private fun SnoozeDialog(
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(5, 10, 30, 60)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("稍后提醒") },
        text = {
            androidx.compose.foundation.layout.Column {
                options.forEach { m ->
                    TextButton(onClick = { onPick(m) }) {
                        Text("${m} 分钟后")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
