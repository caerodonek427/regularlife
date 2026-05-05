package com.wanglei.regularlife.ui.common

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

private const val TAG = "VoiceInput"

/**
 * 共享麦克风语音识别 — Activity Intent 模式。
 *
 * 直接 startActivityForResult(ACTION_RECOGNIZE_SPEECH)，由系统挑 RecognitionService
 * 并自带识别 UI。不走 SpeechRecognizer.createSpeechRecognizer 因为墙内环境下：
 * - 荣耀 MagicVoice 要 BIND_VOICE_INTERACTION 签名权限，第三方绑不上
 * - Google TTS 连不上服务器
 *
 * Intent 模式把选服务、UI、权限都交给系统处理，走得通的机型直接能用。
 *
 * @param prompt 系统 UI 里展示的提示文案
 * @param onResult 识别出的第一条文本（非空）
 */
@Composable
fun rememberVoiceLauncher(
    prompt: String = "说出内容",
    onResult: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            Log.d(TAG, "voice result canceled resultCode=${result.resultCode}")
            return@rememberLauncherForActivityResult
        }
        val text = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            .orEmpty()
        if (text.isNotBlank()) onResult(text)
    }

    return launch@{
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.SIMPLIFIED_CHINESE.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
        runCatching { launcher.launch(intent) }
            .onFailure {
                Log.w(TAG, "launch ACTION_RECOGNIZE_SPEECH failed", it)
                Toast.makeText(
                    context,
                    "此机型未装应用内识别，改用键盘麦克风说话即可",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}

/**
 * 当前机型是否有 Activity 响应 `ACTION_RECOGNIZE_SPEECH`。
 *
 * 实测 ColorOS (PGX110) 没有任何 Activity 注册这个 Intent —— 小布/云之声只给系统助手用，
 * 百度输入法走 IME 路径。返回 false 时 UI 应直接隐藏麦克风图标，避免用户点完才看到 Toast。
 * 华为 HarmonyOS 国行、部分 Magic OS 旧版也有同样情况。
 */
@Composable
fun rememberVoiceRecognitionAvailable(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        context.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
    }
}
