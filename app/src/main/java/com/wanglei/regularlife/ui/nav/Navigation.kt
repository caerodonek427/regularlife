package com.wanglei.regularlife.ui.nav

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.backup.BackupManager
import com.wanglei.regularlife.data.entity.RepeatType
import com.wanglei.regularlife.scheduler.RepeatCalculator
import com.wanglei.regularlife.ui.edit.TaskEditScreen
import com.wanglei.regularlife.ui.edit.TaskEditViewModel
import com.wanglei.regularlife.ui.list.TaskListScreen
import com.wanglei.regularlife.util.NaturalTimeParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Routes {
    const val LIST = "list"
    const val EDIT = "edit/{taskId}"
    const val EDIT_NEW_DRAFT =
        "edit/new?title={title}&time={time}&repeat={repeat}&days={days}"

    fun edit(taskId: Long) = "edit/$taskId"
    const val NEW_TASK_ID = 0L

    fun newWithDraft(draft: NaturalTimeParser.ParsedDraft): String {
        val title = Uri.encode(draft.title)
        val days = draft.weekDays.sorted().joinToString(",")
        return "edit/new?title=$title&time=${draft.triggerTime}" +
            "&repeat=${draft.repeatType.name}&days=$days"
    }
}

@Composable
fun AppNavHost(initialDraft: NaturalTimeParser.ParsedDraft? = null) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backupManager = BackupManager(
        context.applicationContext,
        (context.applicationContext as ReminderApp).repository
    )

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = runCatching { withContext(Dispatchers.IO) { backupManager.export(uri) } }
                count.onSuccess { Toast.makeText(context, "已导出 $it 条任务", Toast.LENGTH_SHORT).show() }
                    .onFailure { Toast.makeText(context, "导出失败: ${it.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = runCatching { withContext(Dispatchers.IO) { backupManager.import(uri) } }
                count.onSuccess { Toast.makeText(context, "已导入 $it 条任务", Toast.LENGTH_SHORT).show() }
                    .onFailure { Toast.makeText(context, "导入失败: ${it.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    NavHost(navController = nav, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            TaskListScreen(
                onAddClick = { nav.navigate(Routes.edit(Routes.NEW_TASK_ID)) },
                onTaskClick = { id -> nav.navigate(Routes.edit(id)) },
                onConvertIdea = { idea ->
                    nav.navigate(Routes.newWithDraft(NaturalTimeParser.parse(idea.content)))
                },
                onBackupClick = {
                    val date = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                    exportLauncher.launch("regularlife_backup_$date.json")
                },
                onRestoreClick = {
                    importLauncher.launch(arrayOf("application/json", "*/*"))
                }
            )
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument("taskId") { type = NavType.LongType })
        ) { entry ->
            val taskId = entry.arguments?.getLong("taskId") ?: Routes.NEW_TASK_ID
            TaskEditScreen(
                taskId = taskId,
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            route = Routes.EDIT_NEW_DRAFT,
            arguments = listOf(
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("time") { type = NavType.LongType; defaultValue = 0L },
                navArgument("repeat") { type = NavType.StringType; defaultValue = RepeatType.NONE.name },
                navArgument("days") { type = NavType.StringType; defaultValue = "" }
            )
        ) { entry ->
            val title = entry.arguments?.getString("title").orEmpty()
            val time = entry.arguments?.getLong("time") ?: 0L
            val repeat = entry.arguments?.getString("repeat") ?: RepeatType.NONE.name
            val days = entry.arguments?.getString("days").orEmpty()

            val vm: TaskEditViewModel = viewModel()
            LaunchedEffect(title, time, repeat, days) {
                vm.update {
                    copy(
                        title = Uri.decode(title).orEmpty(),
                        triggerTime = if (time > 0) time else triggerTime,
                        repeatType = runCatching { RepeatType.valueOf(repeat) }
                            .getOrDefault(RepeatType.NONE),
                        weekDays = RepeatCalculator.parseWeekDays(days)
                    )
                }
            }

            TaskEditScreen(
                taskId = Routes.NEW_TASK_ID,
                onBack = { nav.popBackStack() },
                vm = vm
            )
        }
    }

    LaunchedEffect(initialDraft) {
        if (initialDraft != null) {
            nav.navigate(Routes.newWithDraft(initialDraft)) {
                popUpTo(Routes.LIST)
            }
        }
    }
}
