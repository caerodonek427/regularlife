package com.wanglei.regularlife.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wanglei.regularlife.data.entity.Priority

@Composable
fun FilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String?,
    onCategoryChange: (String?) -> Unit,
    selectedPriority: Priority?,
    onPriorityChange: (Priority?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("搜索标题或备注") },
            singleLine = true
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedPriority == null && selectedCategory == null,
                    onClick = {
                        onCategoryChange(null)
                        onPriorityChange(null)
                    },
                    label = { Text("全部") }
                )
            }
            items(Priority.values()) { p ->
                FilterChip(
                    selected = selectedPriority == p,
                    onClick = {
                        onPriorityChange(if (selectedPriority == p) null else p)
                    },
                    label = { Text(priorityLabel(p)) }
                )
            }
            items(categories) { c ->
                FilterChip(
                    selected = selectedCategory == c,
                    onClick = {
                        onCategoryChange(if (selectedCategory == c) null else c)
                    },
                    label = { Text(c) }
                )
            }
        }
    }
}

private fun priorityLabel(p: Priority) = when (p) {
    Priority.LOW -> "低"
    Priority.NORMAL -> "普通"
    Priority.HIGH -> "高"
    Priority.URGENT -> "紧急"
}
