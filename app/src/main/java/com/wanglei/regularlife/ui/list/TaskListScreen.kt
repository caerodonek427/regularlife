package com.wanglei.regularlife.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wanglei.regularlife.data.entity.Idea
import com.wanglei.regularlife.data.entity.Task
import com.wanglei.regularlife.ui.common.FilterBar
import com.wanglei.regularlife.ui.common.PermissionBanner
import com.wanglei.regularlife.ui.common.StatsCard
import com.wanglei.regularlife.ui.common.TaskItem
import com.wanglei.regularlife.ui.ideas.IdeaCaptureSheet
import com.wanglei.regularlife.ui.ideas.IdeasPane
import com.wanglei.regularlife.ui.ideas.IdeasViewModel
import com.wanglei.regularlife.util.PermissionUtils

private enum class ListTab(val label: String) {
    TODAY("今天"), ACTIVE("全部"), COMPLETED("已完成"), IDEAS("灵感")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    onAddClick: () -> Unit,
    onTaskClick: (Long) -> Unit,
    onConvertIdea: (Idea) -> Unit = {},
    onBackupClick: () -> Unit = {},
    onRestoreClick: () -> Unit = {},
    vm: TaskListViewModel = viewModel(),
    ideasVm: IdeasViewModel = viewModel()
) {
    var selected by remember { mutableStateOf(ListTab.TODAY) }
    val todayTasks by vm.todayTasks.collectAsState()
    val activeTasks by vm.activeTasks.collectAsState()
    val completedTasks by vm.completedTasks.collectAsState()
    val stats by vm.todayStats.collectAsState()
    val categories by vm.categories.collectAsState()
    val filter by vm.filter.collectAsState()
    val ideas by ideasVm.ideas.collectAsState()
    var captureVisible by remember { mutableStateOf(false) }
    var editingIdea by remember { mutableStateOf<Idea?>(null) }

    val context = LocalContext.current
    var canExactAlarm by remember { mutableStateOf(PermissionUtils.canScheduleExactAlarms(context)) }
    var hasNotif by remember { mutableStateOf(PermissionUtils.hasNotificationPermission(context)) }
    var menuExpanded by remember { mutableStateOf(false) }
    var bgGuideDismissed by remember {
        mutableStateOf(PermissionUtils.isBackgroundGuideDismissed(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canExactAlarm = PermissionUtils.canScheduleExactAlarms(context)
                hasNotif = PermissionUtils.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("规律生活") },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "更多")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("导出备份") },
                            onClick = { menuExpanded = false; onBackupClick() }
                        )
                        DropdownMenuItem(
                            text = { Text("导入恢复") },
                            onClick = { menuExpanded = false; onRestoreClick() }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (selected == ListTab.IDEAS) {
                    editingIdea = null
                    captureVisible = true
                } else onAddClick()
            }) {
                Icon(Icons.Default.Add, contentDescription = "新增")
            }
        }
    ) { inner ->
        val list: List<Task> = when (selected) {
            ListTab.TODAY -> todayTasks
            ListTab.ACTIVE -> activeTasks
            ListTab.COMPLETED -> completedTasks
            ListTab.IDEAS -> emptyList()
        }

        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
        ) {
            if (!hasNotif) {
                PermissionBanner(
                    title = "通知权限未授予",
                    message = "到点后无法弹出提醒，请前往设置开启",
                    actionLabel = "去设置",
                    onAction = { PermissionUtils.openAppSettings(context) }
                )
            }
            if (!canExactAlarm) {
                PermissionBanner(
                    title = "精准闹钟未授权",
                    message = "Android 12+ 需要授权才能准时触发，否则可能延迟",
                    actionLabel = "去授权",
                    onAction = { PermissionUtils.openExactAlarmSettings(context) }
                )
            }
            if (!bgGuideDismissed) {
                com.wanglei.regularlife.ui.common.DismissibleBanner(
                    title = "小米/荣耀/华为等机型需手动放行",
                    message = "到点不响铃？请打开「自启动 / 忽略电池优化 / 关闭后台冻结」开关",
                    actionLabel = "去设置",
                    dismissLabel = "知道了",
                    onAction = { PermissionUtils.openAppSettings(context) },
                    onDismiss = {
                        PermissionUtils.markBackgroundGuideDismissed(context)
                        bgGuideDismissed = true
                    }
                )
            }

            TabRow(selectedTabIndex = selected.ordinal) {
                ListTab.values().forEach { tab ->
                    Tab(
                        selected = tab == selected,
                        onClick = { selected = tab },
                        text = { Text(tab.label) }
                    )
                }
            }

            if (selected == ListTab.TODAY) {
                StatsCard(
                    totalToday = stats.total,
                    completedToday = stats.completed,
                    pendingToday = stats.pending,
                    completionRate = stats.rate
                )
            }

            if (selected != ListTab.IDEAS) {
                FilterBar(
                    query = filter.query,
                    onQueryChange = { vm.setQuery(it) },
                    categories = categories,
                    selectedCategory = filter.category,
                    onCategoryChange = { vm.setCategory(it) },
                    selectedPriority = filter.priority,
                    onPriorityChange = { vm.setPriority(it) }
                )
            }

            when (selected) {
                ListTab.IDEAS -> IdeasPane(
                    ideas = ideas,
                    onConvertToTask = onConvertIdea,
                    onEdit = { editingIdea = it; captureVisible = true },
                    onTogglePin = ideasVm::togglePin,
                    onArchive = ideasVm::archive,
                    onDelete = ideasVm::delete,
                    onUpdateTags = { idea, tags -> ideasVm.updateTags(idea.id, tags) }
                )
                else -> {
                    if (list.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "暂无任务",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(list, key = { it.id }) { task ->
                                TaskItem(
                                    task = task,
                                    onClick = { onTaskClick(task.id) },
                                    onComplete = { vm.complete(task) },
                                    onDelete = { vm.delete(task) },
                                    onToggleEnabled = { vm.toggleEnabled(task) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (captureVisible) {
        IdeaCaptureSheet(
            initial = editingIdea,
            onDismiss = {
                captureVisible = false
                editingIdea = null
            },
            onSave = { content, existing ->
                ideasVm.save(content, existing)
                captureVisible = false
                editingIdea = null
            }
        )
    }
}
