package com.wanglei.regularlife.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wanglei.regularlife.data.entity.RepeatType

@Composable
fun RepeatSelector(
    repeatType: RepeatType,
    weekDays: Set<Int>,
    onTypeChange: (RepeatType) -> Unit,
    onWeekDaysChange: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text("重复", style = androidx.compose.material3.MaterialTheme.typography.titleSmall)

        RepeatType.values().forEach { type ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = type == repeatType,
                        onClick = { onTypeChange(type) },
                        role = Role.RadioButton
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = type == repeatType, onClick = { onTypeChange(type) })
                Text(text = labelFor(type))
            }
        }

        if (repeatType == RepeatType.WEEKLY) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val names = listOf("一", "二", "三", "四", "五", "六", "日")
                (1..7).forEach { day ->
                    FilterChip(
                        selected = day in weekDays,
                        onClick = {
                            val next = if (day in weekDays) weekDays - day else weekDays + day
                            onWeekDaysChange(next)
                        },
                        label = { Text(names[day - 1]) }
                    )
                }
            }
        }
    }
}

private fun labelFor(type: RepeatType): String = when (type) {
    RepeatType.NONE -> "不重复"
    RepeatType.DAILY -> "每天"
    RepeatType.WEEKLY -> "每周"
    RepeatType.MONTHLY -> "每月"
    RepeatType.YEARLY -> "每年"
    RepeatType.CUSTOM -> "自定义间隔"
}
