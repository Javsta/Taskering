package com.javsta.taskering.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.javsta.taskering.MainActivity
import com.javsta.taskering.alarm.AlarmActionReceiver
import com.javsta.taskering.alarm.AlarmScheduler
import com.javsta.taskering.domain.TaskRepository
import com.javsta.taskering.domain.model.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val KEY_TASK_ID = ActionParameters.Key<Long>("task_id")
private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

class TasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        if (TaskRepository.tasks.isEmpty()) {
            TaskRepository.init(context.applicationContext)
        }

        val uiPrefs = context.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
        val showFuture = uiPrefs.getBoolean("widget_tasks_show_future", true)
        // Predeterminado: 100 (fondo completamente sólido / sin transparencia)
        val bgOpacity = uiPrefs.getInt("widget_tasks_bg_opacity", 100).coerceIn(0, 100)
        val firstDayOfWeek = uiPrefs.getInt(TaskRepository.KEY_FIRST_DAY_OF_WEEK, 0)
        val alpha = bgOpacity / 100f

        val today = LocalDate.now()
        val allTasks = TaskRepository.tasks.toList()

        val todayTasks = allTasks.filter { task ->
            task.reminders.any { it.date == today } ||
                (task.repeatRule?.isInfinite == true && (
                    task.repeatRule.matchesDate(today) ||
                        task.completedDates.contains(today)
                    ))
        }

        val futureTasks = if (showFuture) {
            allTasks.filter { task ->
                task.reminders.any { it.date.isAfter(today) } ||
                    (task.repeatRule?.isInfinite == true &&
                        task.repeatRule.nextDateAfter(today).isAfter(today))
            }
        } else {
            emptyList()
        }

        val startDay = if (firstDayOfWeek == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val weekStart = today.with(TemporalAdjusters.previousOrSame(startDay))
        val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }
        val isEnglish = Locale.getDefault().language != "es"

        provideContent {
            GlanceTheme {
                TasksWidgetContent(
                    context = context,
                    today = today,
                    weekDays = weekDays,
                    todayTasks = todayTasks,
                    futureTasks = futureTasks,
                    showFuture = showFuture,
                    bgAlpha = alpha,
                    isEnglish = isEnglish
                )
            }
        }
    }
}

@Composable
private fun TasksWidgetContent(
    context: Context,
    today: LocalDate,
    weekDays: List<LocalDate>,
    todayTasks: List<Task>,
    futureTasks: List<Task>,
    showFuture: Boolean,
    bgAlpha: Float,
    isEnglish: Boolean
) {
    val isDark = (context.resources.configuration.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES

    val baseBg = if (isDark) Color(0xFF1C1B1F) else Color.White
    val bgColor = baseBg.copy(alpha = bgAlpha)
    val primaryColor = if (isDark) Color(0xFFD0BCFF) else Color(0xFF6750A4)
    val onSurface = if (isDark) Color(0xFFE6E1E5) else Color(0xFF1C1B1F)
    val mutedColor = if (isDark) Color(0xFF9E9E9E) else Color(0xFF6B6B6B)
    val locale = if (isEnglish) Locale.ENGLISH else Locale("es", "ES")

    val openMainIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    // Margen exterior sutil para que el widget no quede pegado a los bordes
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(20.dp)
                .background(ColorProvider(bgColor))
                .padding(18.dp)
        ) {
            // Encabezado
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Taskering",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = ColorProvider(onSurface)
                    ),
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(openMainIntent))
                )
                Text(
                    text = today.month.getDisplayName(JavaTextStyle.SHORT, locale)
                        .replace(".", "")
                        .replaceFirstChar { it.uppercase() } + " ${today.year}",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = ColorProvider(mutedColor)
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            // Mini calendario semanal
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                weekDays.forEach { date ->
                    val isToday = date == today
                    val dayBg = if (isToday) primaryColor else Color.Transparent
                    val dayText = if (isToday) Color.White else onSurface
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(8.dp)
                            .background(ColorProvider(dayBg))
                            .padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale)
                                .take(2)
                                .uppercase(),
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = ColorProvider(if (isToday) Color.White else mutedColor)
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = ColorProvider(dayText)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(12.dp))

            // Lista de tareas (Hoy + Futuro opcional)
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                item {
                    Text(
                        text = if (isEnglish) "Today (${todayTasks.size})" else "Hoy (${todayTasks.size})",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ColorProvider(primaryColor)
                        ),
                        modifier = GlanceModifier.padding(bottom = 6.dp)
                    )
                }

                if (todayTasks.isEmpty()) {
                    item {
                        Text(
                            text = if (isEnglish) "No tasks for today" else "Sin tareas para hoy",
                            style = TextStyle(fontSize = 12.sp, color = ColorProvider(mutedColor)),
                            modifier = GlanceModifier.padding(bottom = 8.dp)
                        )
                    }
                } else {
                    items(todayTasks, itemId = { it.id }) { task ->
                        val isDone = isTaskDoneForDate(task, today)
                        WidgetTaskRow(context, task, today, isDone, onSurface, mutedColor)
                    }
                }

                if (showFuture && futureTasks.isNotEmpty()) {
                    item {
                        Spacer(modifier = GlanceModifier.height(10.dp))
                        Text(
                            text = if (isEnglish) "Future (${futureTasks.size})" else "Futuro (${futureTasks.size})",
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ColorProvider(primaryColor)
                            ),
                            modifier = GlanceModifier.padding(bottom = 6.dp)
                        )
                    }

                    items(futureTasks.take(5), itemId = { 1_000_000L + it.id }) { task ->
                        WidgetTaskRow(context, task, today, task.isCompleted, onSurface, mutedColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTaskRow(
    context: Context,
    task: Task,
    today: LocalDate,
    isDone: Boolean,
    textColor: Color,
    mutedColor: Color
) {
    val openEditIntent = Intent(context, MainActivity::class.java).apply {
        putExtra("OPEN_EDIT_TASK_ID", task.id)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val timeText = task.reminders
        .firstOrNull { it.date == today }
        ?.time
        ?.toString()
        ?.take(5)
        ?: task.repeatRule?.takeIf { it.isInfinite }?.time?.toString()?.take(5)
        ?: ""

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isDone) "✓" else "○",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = ColorProvider(if (isDone) Color(0xFF4CAF50) else mutedColor)
            ),
            modifier = GlanceModifier
                .padding(end = 10.dp)
                .clickable(
                    actionRunCallback<ToggleTaskCompleteAction>(
                        actionParametersOf(KEY_TASK_ID to task.id)
                    )
                )
        )
        Text(
            text = task.title,
            style = TextStyle(
                fontSize = 13.sp,
                color = ColorProvider(if (isDone) mutedColor else textColor),
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
            ),
            maxLines = 1,
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(actionStartActivity(openEditIntent))
        )
        if (timeText.isNotEmpty()) {
            Text(
                text = timeText,
                style = TextStyle(
                    fontSize = 11.sp,
                    color = ColorProvider(mutedColor)
                ),
                modifier = GlanceModifier.padding(start = 8.dp)
            )
        }
    }
}

private fun isTaskDoneForDate(task: Task, date: LocalDate): Boolean {
    val rule = task.repeatRule
    return if (rule?.isInfinite == true) {
        val infiniteApplies = rule.matchesDate(date)
        val dayNormalSlots = task.reminders.filter { slot ->
            slot.date == date && !(infiniteApplies && slot.time == rule.time)
        }
        val normalDone = dayNormalSlots.isEmpty() || dayNormalSlots.all { it.isDone }
        if (infiniteApplies) {
            task.completedDates.contains(date) && normalDone
        } else {
            dayNormalSlots.isNotEmpty() && normalDone
        }
    } else {
        val daySlots = task.reminders.filter { it.date == date }
        daySlots.isNotEmpty() && daySlots.all { it.isDone }
    }
}

class ToggleTaskCompleteAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[KEY_TASK_ID] ?: return
        val updated = TaskRepository.toggleTaskCompleteForDate(context, taskId, LocalDate.now())
        if (updated != null) {
            AlarmScheduler.cancelTaskAlarms(context, updated)
            if (!updated.isCompleted) {
                val prefs = context.getSharedPreferences(
                    AlarmActionReceiver.PREFS_NAME,
                    Context.MODE_PRIVATE
                )
                val soundUri = prefs.getString("notification_sound_uri", null)
                AlarmScheduler.scheduleTaskAlarms(context, updated, soundUri)
            }
        }
        TasksWidget().update(context, glanceId)
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}

fun requestTasksWidgetUpdate(context: Context) {
    val appContext = context.applicationContext
    widgetUpdateScope.launch {
        TasksWidget().updateAll(appContext)
    }
}
