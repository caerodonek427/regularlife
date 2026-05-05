package com.wanglei.regularlife

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.wanglei.regularlife.notification.VibrationService
import com.wanglei.regularlife.scheduler.ReminderForegroundService
import com.wanglei.regularlife.ui.nav.AppNavHost
import com.wanglei.regularlife.ui.theme.RegularLifeTheme
import com.wanglei.regularlife.util.NaturalTimeParser

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    private var initialDraft by mutableStateOf<NaturalTimeParser.ParsedDraft?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        maybeRequestNotificationPermission()
        // UID is TOP during Activity onCreate → allowed to start FGS on Android 14+
        ReminderForegroundService.start(this)
        // 用户打开 App（很可能是点了通知）→ 停掉循环震动
        VibrationService.stop(this)
        initialDraft = extractDraft(intent)
        setContent {
            RegularLifeTheme {
                AppNavHost(initialDraft = initialDraft)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        VibrationService.stop(this)
        initialDraft = extractDraft(intent)
    }

    private fun extractDraft(intent: Intent?): NaturalTimeParser.ParsedDraft? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                    if (text.isBlank()) null else NaturalTimeParser.parse(text)
                } else null
            }
            ACTION_VOICE_CREATE -> {
                val title = intent.getStringExtra("title").orEmpty()
                val date = intent.getStringExtra("date").orEmpty()
                val time = intent.getStringExtra("time").orEmpty()
                val free = listOf(title, date, time).filter { it.isNotBlank() }.joinToString(" ")
                if (free.isBlank()) null else NaturalTimeParser.parse(free)
            }
            else -> null
        }
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        const val ACTION_VOICE_CREATE = "com.wanglei.regularlife.ACTION_VOICE_CREATE"
    }
}
