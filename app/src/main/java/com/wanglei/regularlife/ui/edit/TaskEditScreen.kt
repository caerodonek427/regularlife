package com.wanglei.regularlife.ui.edit

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wanglei.regularlife.data.entity.Priority
import com.wanglei.regularlife.ui.common.CategoryField
import com.wanglei.regularlife.ui.common.ColorPalette
import com.wanglei.regularlife.ui.common.RepeatSelector
import com.wanglei.regularlife.ui.common.rememberVoiceLauncher
import com.wanglei.regularlife.ui.common.rememberVoiceRecognitionAvailable
import com.wanglei.regularlife.util.DateUtils
import com.wanglei.regularlife.util.NaturalTimeParser
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditScreen(
    taskId: Long,
    onBack: () -> Unit,
    vm: TaskEditViewModel = viewModel()
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(taskId) {
        if (taskId > 0) vm.load(taskId)
    }
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    val voiceAvailable = rememberVoiceRecognitionAvailable()
    val launchVoice = rememberVoiceLauncher(
        prompt = "说出提醒内容，例如：明天早上8点开会"
    ) { utterance ->
        if (state.title.isBlank()) {
            val draft = NaturalTimeParser.parse(utterance)
            vm.update {
                copy(
                    title = draft.title,
                    triggerTime = draft.triggerTime,
                    repeatType = draft.repeatType,
                    weekDays = draft.weekDays
                )
            }
        } else {
            vm.update {
                copy(notes = (if (notes.isBlank()) utterance else "$notes\n$utterance"))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.id == 0L) "新建任务" else "编辑任务") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = { v -> vm.update { copy(title = v) } },
                label = { Text("标题") },
                trailingIcon = if (voiceAvailable) {
                    {
                        IconButton(onClick = launchVoice) {
                            Icon(Icons.Filled.Mic, contentDescription = "语音输入")
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.notes,
                onValueChange = { v -> vm.update { copy(notes = v) } },
                label = { Text("备注") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            HorizontalDivider()
            Text("时间", style = MaterialTheme.typography.titleSmall)
            Text(DateUtils.formatDateTime(state.triggerTime))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = state.triggerTime }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val next = Calendar.getInstance().apply {
                                timeInMillis = state.triggerTime
                                set(Calendar.YEAR, y)
                                set(Calendar.MONTH, m)
                                set(Calendar.DAY_OF_MONTH, d)
                            }.timeInMillis
                            vm.update { copy(triggerTime = next) }
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }) { Text("选择日期") }

                OutlinedButton(onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = state.triggerTime }
                    TimePickerDialog(
                        context,
                        { _, h, m ->
                            val next = DateUtils.combineDateTime(state.triggerTime, h, m)
                            vm.update { copy(triggerTime = next) }
                        },
                        cal.get(Calendar.HOUR_OF_DAY),
                        cal.get(Calendar.MINUTE),
                        true
                    ).show()
                }) { Text("选择时间") }
            }

            HorizontalDivider()
            RepeatSelector(
                repeatType = state.repeatType,
                weekDays = state.weekDays,
                onTypeChange = { t -> vm.update { copy(repeatType = t) } },
                onWeekDaysChange = { d -> vm.update { copy(weekDays = d) } }
            )

            HorizontalDivider()
            PriorityField(state.priority) { p -> vm.update { copy(priority = p) } }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("声音", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.soundEnabled,
                    onCheckedChange = { v -> vm.update { copy(soundEnabled = v) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("振动", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.vibrateEnabled,
                    onCheckedChange = { v -> vm.update { copy(vibrateEnabled = v) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("启用", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.isEnabled,
                    onCheckedChange = { v -> vm.update { copy(isEnabled = v) } }
                )
            }

            val categorySuggestions by vm.categorySuggestions.collectAsState()
            CategoryField(
                value = state.category,
                suggestions = categorySuggestions,
                onValueChange = { v -> vm.update { copy(category = v) } }
            )

            HorizontalDivider()
            ColorPalette(
                selected = state.colorArgb,
                onSelect = { argb -> vm.update { copy(colorArgb = argb) } }
            )
            OutlinedTextField(
                value = state.advanceMinutes.toString(),
                onValueChange = { v ->
                    vm.update { copy(advanceMinutes = v.toIntOrNull() ?: 0) }
                },
                label = { Text("提前提醒（分钟）") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { vm.save() },
                enabled = state.title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("保存") }
        }
    }
}

@Composable
private fun PriorityField(
    current: Priority,
    onChange: (Priority) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text("优先级", style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = { expanded = true }) {
            Text(labelFor(current))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Priority.values().forEach { p ->
                DropdownMenuItem(
                    text = { Text(labelFor(p)) },
                    onClick = {
                        onChange(p)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun labelFor(p: Priority): String = when (p) {
    Priority.LOW -> "低"
    Priority.NORMAL -> "普通"
    Priority.HIGH -> "高"
    Priority.URGENT -> "紧急"
}
