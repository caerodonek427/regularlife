package com.wanglei.regularlife.ui.ideas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.wanglei.regularlife.data.entity.Idea
import com.wanglei.regularlife.ui.common.rememberVoiceLauncher
import com.wanglei.regularlife.ui.common.rememberVoiceRecognitionAvailable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaCaptureSheet(
    initial: Idea? = null,
    onDismiss: () -> Unit,
    onSave: (content: String, existing: Idea?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember(initial?.id) { mutableStateOf(initial?.content.orEmpty()) }
    val focusRequester = remember { FocusRequester() }

    val voiceAvailable = rememberVoiceRecognitionAvailable()
    val launchVoice = rememberVoiceLauncher(prompt = "说出你的想法") { utterance ->
        text = if (text.isBlank()) utterance else "$text\n$utterance"
    }

    // 新建场景 autoFocus 弹键盘；编辑场景用户主动修改，不抢焦点
    LaunchedEffect(initial) {
        if (initial == null) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "记个灵感" else "编辑灵感",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text("灵光一现") },
                minLines = 4,
                maxLines = 8,
                trailingIcon = if (voiceAvailable) {
                    {
                        IconButton(onClick = launchVoice) {
                            Icon(Icons.Filled.Mic, contentDescription = "语音输入")
                        }
                    }
                } else null
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                Button(
                    onClick = { onSave(text, initial) },
                    enabled = text.isNotBlank()
                ) { Text("保存") }
            }
        }
    }
}
