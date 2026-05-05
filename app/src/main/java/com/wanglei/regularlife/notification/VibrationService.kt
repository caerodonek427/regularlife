package com.wanglei.regularlife.notification

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * 持续震动直到被 stop 或 30 秒自动超时（保底防电量意外）。
 * NotificationActionReceiver 处理 complete/snooze 时会 stopService，
 * 用户点击通知 contentIntent 打开 MainActivity 时也应 stopService。
 */
class VibrationService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val vibrator = vibrator()
        if (vibrator == null || !vibrator.hasVibrator()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val pattern = longArrayOf(0, 500, 300, 500, 300, 500, 300)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, 0)
        }
        Log.d(TAG, "vibrate loop start")

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        vibrator()?.cancel()
        Log.d(TAG, "vibrate stop")
        super.onDestroy()
    }

    private fun vibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    companion object {
        private const val TAG = "VibrationService"

        fun start(context: Context) {
            context.startService(Intent(context, VibrationService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VibrationService::class.java))
        }
    }
}
