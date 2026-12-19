package com.javsta.taskering.domain

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.javsta.taskering.alarm.AlarmScheduler
import com.javsta.taskering.domain.model.ReminderSlot
import com.javsta.taskering.domain.model.RepeatFrequency
import com.javsta.taskering.domain.model.RepeatRule
import com.javsta.taskering.domain.model.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

object TaskRepository {
    private const val PREFS_NAME = "taskering_storage"
    private const val KEY_TASKS = "saved_tasks_json"

    // Un solo hilo de escritura evita que dos guardados rápidos se sobrescriban en desorden
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    val tasks = mutableStateListOf<Task>()
    private var isLoaded = false

    fun init(context: Context) {
        if (!isLoaded) {
            loadFromDisk(context.applicationContext)
            isLoaded = true
        }
        cleanupPreviousDayCompleted(context.applicationContext)
    }

    fun addTask(context: Context, task: Task) {
        init(context)
        tasks.add(task)
        saveToDiskAsync(context.applicationContext)
    }

    fun updateTask(context: Context, updatedTask: Task) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == updatedTask.id }
        if (idx != -1) {
            tasks[idx] = updatedTask
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun deleteTask(context: Context, taskId: Long) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            val task = tasks.removeAt(idx)
            AlarmScheduler.cancelTaskAlarms(context.applicationContext, task)
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun toggleTaskComplete(context: Context, taskId: Long): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null
        val current = tasks[idx]
        val newCompleted = !current.isCompleted
        val updated = current.copy(
            isCompleted = newCompleted,
            completedDate = if (newCompleted) LocalDate.now() else null
        )
        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun completeTaskForDate(
        context: Context,
        taskId: Long,
        date: LocalDate = LocalDate.now()
    ): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null

        val task = tasks[idx]
        val rule = task.repeatRule

        val updated = if (rule?.isInfinite == true) {
            val nextDate = rule.nextDateAfter(date)
            val newRule = rule.copy(baseDate = nextDate)
            task.copy(
                isCompleted = false,
                repeatRule = newRule,
                reminders = listOf(ReminderSlot(date = nextDate, time = rule.time)),
                completedDates = task.completedDates + date
            )
        } else {
            task.copy(
                isCompleted = true,
                completedDate = date
            )
        }

        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun toggleTaskImportant(context: Context, taskId: Long) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            val current = tasks[idx]
            tasks[idx] = current.copy(isImportant = !current.isImportant)
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun completeReminderSlot(
        context: Context,
        taskId: Long,
        reminderId: Int,
        soundUriString: String? = null
    ) {
        init(context)
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index == -1) return

        val task = tasks[index]
        val targetSlot = task.reminders.find { it.id == reminderId } ?: return

        val updatedReminders = task.reminders.map { slot ->
            if (slot.id == reminderId) slot.copy(isDone = true) else slot
        }.toMutableList()

        val rule = task.repeatRule
        val isInfinite = rule?.isInfinite == true
        if (isInfinite && rule != null) {
            val nextDate = rule.nextDateAfter(targetSlot.date)
            if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
            }
        }

        val allSameDayDone = updatedReminders
            .filter { it.date == targetSlot.date }
            .all { it.isDone }

        val allDone = !isInfinite && updatedReminders.all { it.isDone }
        val nowCompleted = if (allSameDayDone || allDone) true else task.isCompleted

        val updatedTask = task.copy(
            reminders = updatedReminders,
            isCompleted = nowCompleted,
            completedDate = if (nowCompleted) LocalDate.now() else task.completedDate
        )
        tasks[index] = updatedTask
        saveToDiskAsync(context.applicationContext)

        if (isInfinite) {
            AlarmScheduler.scheduleTaskAlarms(context.applicationContext, updatedTask, soundUriString)
        } else if (allDone) {
            AlarmScheduler.cancelTaskAlarms(context.applicationContext, updatedTask)
        }
    }

    fun scheduleNextInfiniteOccurrence(
        context: Context,
        taskId: Long,
        triggeredDate: LocalDate,
        soundUriString: String?,
        isEnglish: Boolean
    ) {
        init(context)
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index == -1) return

        val task = tasks[index]
        val rule = task.repeatRule ?: return
        if (!rule.isInfinite) return

        val nextDate = rule.nextDateAfter(triggeredDate)
        val updatedReminders = task.reminders.toMutableList()
        if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
            updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
            val updatedTask = task.copy(reminders = updatedReminders)
            tasks[index] = updatedTask
            saveToDiskAsync(context.applicationContext)
            AlarmScheduler.scheduleTaskAlarms(context.applicationContext, updatedTask, soundUriString, isEnglish)
        }
    }

    fun cleanupPreviousDayCompleted(context: Context, soundUriString: String? = null) {
        val today = LocalDate.now()
        var changed = false
        val iterator = tasks.listIterator()

        while (iterator.hasNext()) {
            val task = iterator.next()
            val rule = task.repeatRule

            if (rule != null && rule.isInfinite) {
                val validCompletedDates = task.completedDates.filterNot { it.isBefore(today) }.toSet()
                val futureOrToday = task.reminders
                    .filter { !it.date.isBefore(today) }
                    .toMutableList()

                val nextUpcoming = if (rule.matchesDate(today)) today else rule.nextDateAfter(today.minusDays(1))
                if (futureOrToday.none { it.date == nextUpcoming && it.time == rule.time }) {
                    futureOrToday.add(ReminderSlot(date = nextUpcoming, time = rule.time))
                }

                val wasCompletedBeforeToday = task.isCompleted &&
                    (task.completedDate == null || task.completedDate.isBefore(today))

                if (wasCompletedBeforeToday ||
                    futureOrToday.size != task.reminders.size ||
                    validCompletedDates.size != task.completedDates.size
                ) {
                    val refreshed = task.copy(
                        reminders = futureOrToday,
                        isCompleted = if (wasCompletedBeforeToday) false else task.isCompleted,
                        completedDate = if (wasCompletedBeforeToday) null else task.completedDate,
                        completedDates = validCompletedDates
                    )
                    iterator.set(refreshed)
                    AlarmScheduler.scheduleTaskAlarms(context.applicationContext, refreshed, soundUriString)
                    changed = true
                }
                continue
            }

            val remainingReminders = task.reminders.filterNot { slot ->
                slot.isDone && slot.date.isBefore(today)
            }

            val effectiveCompletedDate = task.completedDate
                ?: task.reminders.maxOfOrNull { it.date }

            if (task.isCompleted && effectiveCompletedDate != null && effectiveCompletedDate.isBefore(today)) {
                val futureReminders = remainingReminders.filter { !it.date.isBefore(today) }
                if (futureReminders.isEmpty()) {
                    iterator.remove()
                } else {
                    iterator.set(
                        task.copy(
                            reminders = futureReminders,
                            isCompleted = false,
                            completedDate = null
                        )
                    )
                }
                changed = true
            } else if (remainingReminders.size != task.reminders.size) {
                if (remainingReminders.isEmpty()) {
                    iterator.remove()
                } else {
                    iterator.set(task.copy(reminders = remainingReminders))
                }
                changed = true
            }
        }

        if (changed) {
            saveToDiskAsync(context.applicationContext)
        }
    }

    private fun saveToDiskAsync(context: Context) {
        val snapshot = tasks.toList()
        ioScope.launch {
            val jsonArray = JSONArray()
            for (task in snapshot) {
                val taskObj = JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("isCompleted", task.isCompleted)
                    put("isImportant", task.isImportant)
                    put("completedDate", task.completedDate?.toString() ?: "")
                    val completedDatesArr = JSONArray()
                    for (d in task.completedDates) {
                        completedDatesArr.put(d.toString())
                    }
                    put("completedDates", completedDatesArr)
                    val remindersArr = JSONArray()
                    for (slot in task.reminders) {
                        remindersArr.put(
                            JSONObject().apply {
                                put("id", slot.id)
                                put("date", slot.date.toString())
                                put("time", slot.time.toString())
                                put("isDone", slot.isDone)
                            }
                        )
                    }
                    put("reminders", remindersArr)
                    task.repeatRule?.let { rule ->
                        put(
                            "repeatRule",
                            JSONObject().apply {
                                put("frequency", rule.frequency.name)
                                put("baseDate", rule.baseDate.toString())
                                put("time", rule.time.toString())
                                put("isInfinite", rule.isInfinite)
                            }
                        )
                    }
                }
                jsonArray.put(taskObj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TASKS, jsonArray.toString())
                .apply()
        }
    }

    private fun loadFromDisk(context: Context) {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TASKS, null) ?: return
        try {
            val jsonArray = JSONArray(raw)
            val loaded = mutableListOf<Task>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val remindersArr = obj.getJSONArray("reminders")
                val slots = mutableListOf<ReminderSlot>()
                for (j in 0 until remindersArr.length()) {
                    val sObj = remindersArr.getJSONObject(j)
                    slots.add(
                        ReminderSlot(
                            id = sObj.getInt("id"),
                            date = LocalDate.parse(sObj.getString("date")),
                            time = LocalTime.parse(sObj.getString("time")),
                            isDone = sObj.optBoolean("isDone", false)
                        )
                    )
                }
                val completedDateStr = obj.optString("completedDate", "")
                val completedDatesSet = mutableSetOf<LocalDate>()
                val completedDatesArr = obj.optJSONArray("completedDates")
                if (completedDatesArr != null) {
                    for (k in 0 until completedDatesArr.length()) {
                        completedDatesSet.add(LocalDate.parse(completedDatesArr.getString(k)))
                    }
                }
                val ruleObj = obj.optJSONObject("repeatRule")
                val repeatRule = if (ruleObj != null) {
                    RepeatRule(
                        frequency = RepeatFrequency.valueOf(ruleObj.getString("frequency")),
                        baseDate = LocalDate.parse(ruleObj.getString("baseDate")),
                        time = LocalTime.parse(ruleObj.getString("time")),
                        isInfinite = ruleObj.optBoolean("isInfinite", true)
                    )
                } else {
                    null
                }
                loaded.add(
                    Task(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        reminders = slots,
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isImportant = obj.optBoolean("isImportant", false),
                        completedDate = if (completedDateStr.isNotEmpty()) LocalDate.parse(completedDateStr) else null,
                        completedDates = completedDatesSet,
                        repeatRule = repeatRule
                    )
                )
            }
            tasks.clear()
            tasks.addAll(loaded)
        } catch (_: Exception) {
        }
    }
}
```[cite: 1]

---

### 2. `TasksScreen.kt`

```kotlin
package com.javsta.taskering.ui.screen1_tasks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javsta.taskering.alarm.AlarmScheduler
import com.javsta.taskering.domain.TaskRepository
import com.javsta.taskering.domain.model.ReminderSlot
import com.javsta.taskering.domain.model.RepeatFrequency
import com.javsta.taskering.domain.model.RepeatRule
import com.javsta.taskering.domain.model.Task
import com.javsta.taskering.ui.theme.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlin.math.roundToInt

@Composable
fun TasksScreen(
    tasks: MutableList<Task>,
    soundUriString: String?,
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingInitialStep by remember { mutableIntStateOf(1) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedDayExpanded by remember { mutableStateOf(true) }
    var futureExpanded by remember { mutableStateOf(true) }

    LaunchedEffect(editTaskIdFromNotification, tasks.size) {
        if (editTaskIdFromNotification != null) {
            val target = tasks.firstOrNull { it.id == editTaskIdFromNotification }
            if (target != null) {
                editingInitialStep = 1
                editingTask = target
                onEditTaskHandled()
            }
        }
    }

    val today = remember { LocalDate.now() }

    val selectedDayTasks by remember {
        derivedStateOf {
            tasks.filter { task ->
                task.reminders.any { it.date == selectedDate } ||
                    (task.repeatRule?.isInfinite == true && (
                        task.repeatRule.matchesDate(selectedDate) ||
                            task.completedDates.contains(selectedDate)
                        ))
            }
        }
    }

    val futureTasks by remember {
        derivedStateOf {
            tasks.filter { task ->
                task.reminders.any { it.date.isAfter(selectedDate) } ||
                    (task.repeatRule?.isInfinite == true && task.repeatRule.nextDateAfter(selectedDate).isAfter(selectedDate))
            }
        }
    }

    val monthShort3 = remember(selectedDate, strings.locale) {
        selectedDate.month
            .getDisplayName(TextStyle.SHORT, strings.locale)
            .replace(".", "")
            .take(3)
            .lowercase(strings.locale)
    }

    val selectedSectionTitle = if (selectedDate == today) {
        "${strings.todayLabel} (${selectedDayTasks.size})"
    } else if (strings.isEnglish) {
        "${strings.tasksOfPrefix} ${monthShort3.replaceFirstChar { it.uppercase() }} ${selectedDate.dayOfMonth} (${selectedDayTasks.size})"
    } else {
        "${strings.tasksOfPrefix} ${selectedDate.dayOfMonth} de $monthShort3 (${selectedDayTasks.size})"
    }

    val headerMonthYear = remember(selectedDate, strings.locale) {
        selectedDate
            .format(DateTimeFormatter.ofPattern("MMMM yyyy", strings.locale))
            .replaceFirstChar { it.uppercase() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButtonPosition = FabPosition.End,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addTaskDesc, tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Taskering",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = headerMonthYear,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = { selectedDate = LocalDate.now() }) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = strings.goToTodayDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            WeeklyStripHeader(
                selectedDate = selectedDate,
                tasks = tasks,
                onDateSelected = { selectedDate = it }
            )
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "header_selected_day") {
                    CategoryHeader(
                        title = selectedSectionTitle,
                        expanded = selectedDayExpanded,
                        onToggle = { selectedDayExpanded = !selectedDayExpanded }
                    )
                }
                if (selectedDayExpanded) {
                    items(selectedDayTasks, key = { "day_${it.id}" }) { task ->
                        TaskSwipeRow(
                            task = task,
                            hideDate = selectedDate == today,
                            displayDate = selectedDate,
                            onlyFutureAfter = null,
                            onCompleteToggle = {
                                val updated = TaskRepository.toggleTaskComplete(context, task.id)
                                if (updated != null) {
                                    if (updated.isCompleted) {
                                        AlarmScheduler.cancelTaskAlarms(context, updated)
                                    } else {
                                        AlarmScheduler.scheduleTaskAlarms(context, updated, soundUriString, strings.isEnglish)
                                    }
                                }
                            },
                            onImportantToggle = {
                                TaskRepository.toggleTaskImportant(context, task.id)
                            },
                            onEditRequest = {
                                editingInitialStep = 2
                                editingTask = task
                            },
                            onDeleteRequest = {
                                TaskRepository.deleteTask(context, task.id)
                            }
                        )
                    }
                }

                item(key = "header_future") {
                    Spacer(modifier = Modifier.height(8.dp))
                    CategoryHeader(
                        title = "${strings.futureLabel} (${futureTasks.size})",
                        expanded = futureExpanded,
                        onToggle = { futureExpanded = !futureExpanded }
                    )
                }
                if (futureExpanded) {
                    items(futureTasks, key = { "future_${it.id}" }) { task ->
                        TaskSwipeRow(
                            task = task,
                            hideDate = false,
                            displayDate = null,
                            onlyFutureAfter = selectedDate,
                            onCompleteToggle = {
                                val updated = TaskRepository.toggleTaskComplete(context, task.id)
                                if (updated != null) {
                                    if (updated.isCompleted) {
                                        AlarmScheduler.cancelTaskAlarms(context, updated)
                                    } else {
                                        AlarmScheduler.scheduleTaskAlarms(context, updated, soundUriString, strings.isEnglish)
                                    }
                                }
                            },
                            onImportantToggle = {
                                TaskRepository.toggleTaskImportant(context, task.id)
                            },
                            onEditRequest = {
                                editingInitialStep = 2
                                editingTask = task
                            },
                            onDeleteRequest = {
                                TaskRepository.deleteTask(context, task.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MultiReminderDialog(
            initialTask = null,
            initialDate = selectedDate,
            initialStep = 1,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, slots, repeatRule ->
                val newTask = Task(title = title, reminders = slots, repeatRule = repeatRule)
                TaskRepository.addTask(context, newTask)
                AlarmScheduler.scheduleTaskAlarms(context, newTask, soundUriString, strings.isEnglish)
                showAddDialog = false
            }
        )
    }

    editingTask?.let { taskToEdit ->
        MultiReminderDialog(
            initialTask = taskToEdit,
            initialDate = selectedDate,
            initialStep = editingInitialStep,
            onDismiss = { editingTask = null },
            onConfirm = { title, slots, repeatRule ->
                AlarmScheduler.cancelTaskAlarms(context, taskToEdit)
                val updated = taskToEdit.copy(title = title, reminders = slots, repeatRule = repeatRule)
                TaskRepository.updateTask(context, updated)
                if (!updated.isCompleted) {
                    AlarmScheduler.scheduleTaskAlarms(context, updated, soundUriString, strings.isEnglish)
                }
                editingTask = null
            }
        )
    }
}

@Composable
fun WeeklyStripHeader(
    selectedDate: LocalDate,
    tasks: List<Task>,
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    val today = remember { LocalDate.now() }
    val weekDays = remember(today) {
        val monday = today.with(DayOfWeek.MONDAY)
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val countsByDay by remember(weekDays) {
        derivedStateOf {
            weekDays.associateWith { date ->
                tasks.count { task ->
                    task.reminders.any { it.date == date } ||
                        (task.repeatRule?.isInfinite == true && (
                            task.repeatRule.matchesDate(date) ||
                                task.completedDates.contains(date)
                            ))
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        weekDays.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val taskCountForDay = countsByDay[date] ?: 0

            val containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isToday -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val contentColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }
            val borderColor = when {
                isSelected || isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val dotColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerColor)
                    .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(10.dp))
                    .clickable { onDateSelected(date) }
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, strings.locale).take(3).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(5.dp)
                ) {
                    if (taskCountForDay == 1) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    } else if (taskCountForDay > 1) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryHeader(title: String, expanded: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun TaskSwipeRow(
    task: Task,
    hideDate: Boolean = false,
    displayDate: LocalDate? = null,
    onlyFutureAfter: LocalDate? = null,
    onCompleteToggle: () -> Unit,
    onImportantToggle: () -> Unit,
    onEditRequest: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val pageBgColor = MaterialTheme.colorScheme.background
    val importantRed = Color(0xFFE53935)
    val deleteRed = Color(0xFFD32F2F)
    val editBlue = Color(0xFF1976D2)

    val cardContainerColor = if (task.isImportant) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    val isCompletedForRow = if (task.repeatRule?.isInfinite == true && displayDate != null) {
        task.completedDates.contains(displayDate)
    } else {
        task.isCompleted
    }

    val offsetX = remember { Animatable(0f) }
    val editThresholdPx = with(density) { 64.dp.toPx() }
    val deleteThresholdPx = with(density) { 165.dp.toPx() }
    val importantThresholdPx = with(density) { 72.dp.toPx() }
    val maxDragRightPx = with(density) { 230.dp.toPx() }
    val maxDragLeftPx = with(density) { 120.dp.toPx() }

    val currentOffset = offsetX.value
    val isSwipingRight = currentOffset > 0f
    val isDeleteZone = currentOffset >= deleteThresholdPx

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        if (currentOffset != 0f) {
            val bgColor = when {
                isDeleteZone -> deleteRed
                isSwipingRight -> editBlue
                else -> importantRed
            }
            val icon = when {
                isDeleteZone -> Icons.Default.Delete
                isSwipingRight -> Icons.Default.Edit
                else -> Icons.Default.Flag
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgColor)
                    .padding(horizontal = 18.dp),
                contentAlignment = if (isSwipingRight) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(task.id) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxDragLeftPx, maxDragRightPx)
                                offsetX.snapTo(next)
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value >= deleteThresholdPx -> {
                                        onDeleteRequest()
                                    }
                                    offsetX.value >= editThresholdPx -> {
                                        onEditRequest()
                                    }
                                    offsetX.value <= -importantThresholdPx -> {
                                        onImportantToggle()
                                    }
                                }
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                        }
                    )
                },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardContainerColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isCompletedForRow) Color(0xFF4CAF50) else pageBgColor)
                        .border(1.5.dp, if (isCompletedForRow) Color(0xFF4CAF50) else Color.Gray, CircleShape)
                        .clickable { onCompleteToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = strings.completeDesc,
                        tint = if (isCompletedForRow) Color.White else pageBgColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (task.isImportant) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (isCompletedForRow) TextDecoration.LineThrough else TextDecoration.None
                    )
                    val summaryText = remember(task.reminders, task.repeatRule, strings, hideDate, displayDate, onlyFutureAfter) {
                        if (task.repeatRule?.isInfinite == true) {
                            val rule = task.repeatRule
                            val targetDate = when {
                                displayDate != null -> displayDate
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) {
                                    rule.baseDate
                                } else {
                                    rule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
                            }
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = importantRed, fontWeight = FontWeight.Bold)) {
                                    append("∞ ")
                                }
                                append("$targetDate • %02d:%02d".format(rule.time.hour, rule.time.minute))
                            }
                        } else {
                            val visibleReminders = when {
                                displayDate != null -> task.reminders.filter { it.date == displayDate }.ifEmpty { task.reminders }
                                onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }.sortedBy { it.date }
                                else -> task.reminders
                            }
                            val text = visibleReminders.take(5).joinToString(" | ") {
                                if (hideDate) {
                                    "%02d:%02d".format(it.time.hour, it.time.minute)
                                } else {
                                    "${it.date} %02d:%02d".format(it.time.hour, it.time.minute)
                                }
                            } + if (visibleReminders.size > 5) " (+${visibleReminders.size - 5})" else ""
                            buildAnnotatedString { append(text) }
                        }
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (task.isImportant) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = strings.importantTaskDesc,
                        tint = importantRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiReminderDialog(
    initialTask: Task?,
    initialDate: LocalDate,
    initialStep: Int = 1,
    onDismiss: () -> Unit,
    onConfirm: (String, List<ReminderSlot>, RepeatRule?) -> Unit
) {
    val strings = LocalStrings.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var step by remember { mutableIntStateOf(initialStep) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var repeatRule by remember { mutableStateOf(initialTask?.repeatRule) }
    var editingSlotId by remember { mutableStateOf<Int?>(null) }
    val reminderList = remember {
        mutableStateListOf<ReminderSlot>().apply {
            if (initialTask != null) addAll(initialTask.reminders)
        }
    }

    val initialMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    var initialHour by remember { mutableIntStateOf(0) }
    var initialMinute by remember { mutableIntStateOf(0) }
    var timePickerSeed by remember { mutableIntStateOf(0) }

    val timePickerState = key(timePickerSeed) {
        rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
    }

    var hasConfiguredTime by remember { mutableStateOf(initialTask != null) }

    LaunchedEffect(timePickerState.hour, timePickerState.minute) {
        if (timePickerState.hour != initialHour || timePickerState.minute != initialMinute) {
            hasConfiguredTime = true
        }
    }

    LaunchedEffect(step) {
        when (step) {
            1 -> {
                delay(100)
                focusRequester.requestFocus()
                keyboardController?.show()
            }
            2 -> {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }
    }

    when (step) {
        1 -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(if (initialTask == null) strings.newTaskTitle else strings.editTaskTitle) },
                text = {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(strings.taskNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (title.isNotBlank()) {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                step = 2
                            }
                        },
                        enabled = title.isNotBlank()
                    ) { Text(strings.nextButton) }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            keyboardController?.hide()
                            onDismiss()
                        }
                    ) { Text(strings.cancelButton) }
                }
            )
        }

        2 -> {
            DatePickerDialog(
                onDismissRequest = onDismiss,
                confirmButton = {
                    TextButton(
                        onClick = {
                            val millis = datePickerState.selectedDateMillis ?: return@TextButton
                            val selected = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            if (selected.isBefore(LocalDate.now())) {
                                validationErrorMessage = strings.pastDateError
                            } else {
                                step = 3
                            }
                        },
                        enabled = datePickerState.selectedDateMillis != null
                    ) { Text(strings.nextButton) }
                },
                dismissButton = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
                        TextButton(onClick = { step = 1 }) { Text(strings.backButton) }
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        3 -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(
                        text = title,
                        modifier = Modifier.padding(bottom = 0.dp)
                    )
                },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    val scaledHeight = (placeable.height * 0.85f).toInt()
                                    layout(placeable.width, scaledHeight) {
                                        placeable.placeRelative(0, -((placeable.height - scaledHeight) / 2))
                                    }
                                }
                                .scale(0.85f)
                        ) {
                            TimePicker(state = timePickerState)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        FilledTonalButton(
                            onClick = {
                                if (!hasConfiguredTime && reminderList.isEmpty() && repeatRule == null) {
                                    validationErrorMessage = strings.configureTimeFirstError
                                } else {
                                    val millis = datePickerState.selectedDateMillis ?: return@FilledTonalButton
                                    val d = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                    val t = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                    val todayDate = LocalDate.now()
                                    val nowTime = LocalTime.now()

                                    if (d.isBefore(todayDate)) {
                                        validationErrorMessage = strings.pastDateError
                                    } else if (d == todayDate && t.isBefore(LocalTime.of(nowTime.hour, nowTime.minute))) {
                                        validationErrorMessage = strings.pastTimeError
                                    } else {
                                        showRepeatDialog = true
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.repeatReminderButton, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (!hasConfiguredTime && reminderList.isEmpty() && repeatRule == null) {
                                        validationErrorMessage = strings.configureTimeFirstError
                                    } else {
                                        val millis = datePickerState.selectedDateMillis ?: return@Button
                                        val d = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                        val t = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                        val todayDate = LocalDate.now()
                                        val nowTime = LocalTime.now()

                                        if (d.isBefore(todayDate)) {
                                            validationErrorMessage = strings.pastDateError
                                        } else if (d == todayDate && t.isBefore(LocalTime.of(nowTime.hour, nowTime.minute))) {
                                            validationErrorMessage = strings.pastTimeError
                                        } else {
                                            hasConfiguredTime = true
                                            editingSlotId?.let { idToReplace ->
                                                reminderList.removeAll { it.id == idToReplace }
                                                editingSlotId = null
                                            }
                                            if (reminderList.none { it.date == d && it.time == t }) {
                                                reminderList.add(ReminderSlot(date = d, time = t))
                                            }
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.addReminderButton,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    if (!hasConfiguredTime && reminderList.isEmpty() && repeatRule == null) {
                                        validationErrorMessage = strings.configureTimeFirstError
                                    } else {
                                        if (reminderList.isEmpty() && repeatRule == null) {
                                            val millis = datePickerState.selectedDateMillis ?: return@OutlinedButton
                                            val d = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                            val t = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                            val todayDate = LocalDate.now()
                                            val nowTime = LocalTime.now()

                                            if (d.isBefore(todayDate)) {
                                                validationErrorMessage = strings.pastDateError
                                                return@OutlinedButton
                                            } else if (d == todayDate && t.isBefore(LocalTime.of(nowTime.hour, nowTime.minute))) {
                                                validationErrorMessage = strings.pastTimeError
                                                return@OutlinedButton
                                            } else {
                                                reminderList.add(ReminderSlot(date = d, time = t))
                                            }
                                        }
                                        editingSlotId = null
                                        step = 2
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.addAnotherButton,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (repeatRule?.isInfinite == true) {
                            val rule = repeatRule!!
                            val nextDate = if (!rule.baseDate.isBefore(LocalDate.now())) {
                                rule.baseDate
                            } else {
                                rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = Color(0xFFE53935), fontWeight = FontWeight.Bold)) {
                                            append("∞ ")
                                        }
                                        append("$nextDate • %02d:%02d".format(rule.time.hour, rule.time.minute))
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        repeatRule = null
                                        reminderList.clear()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = strings.removeDesc, modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider()
                        } else if (reminderList.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.confirmedReminders(reminderList.size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider()
                            reminderList.take(4).forEach { slot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            editingSlotId = slot.id
                                            datePickerState.selectedDateMillis = slot.date
                                                .atStartOfDay(ZoneOffset.UTC)
                                                .toInstant()
                                                .toEpochMilli()
                                            initialHour = slot.time.hour
                                            initialMinute = slot.time.minute
                                            hasConfiguredTime = true
                                            timePickerSeed++
                                            step = 2
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${slot.date} • %02d:%02d".format(slot.time.hour, slot.time.minute),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    IconButton(
                                        onClick = {
                                            if (editingSlotId == slot.id) editingSlotId = null
                                            reminderList.remove(slot)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = strings.removeDesc, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            HorizontalDivider()
                            if (reminderList.size > 4) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.andMoreReminders(reminderList.size - 4),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.Start)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val finalSlots = reminderList.toMutableList()
                            if (finalSlots.isEmpty()) {
                                val millis = datePickerState.selectedDateMillis
                                if (millis != null) {
                                    val currentD = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                    val currentT = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                    finalSlots.add(ReminderSlot(date = currentD, time = currentT))
                                }
                            }
                            if (title.isNotBlank() && finalSlots.isNotEmpty()) {
                                onConfirm(title, finalSlots, repeatRule)
                            }
                        }
                    ) { Text(strings.saveButton) }
                },
                dismissButton = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
                        TextButton(onClick = { step = 2 }) { Text(strings.backButton) }
                    }
                }
            )
        }
    }

    if (showRepeatDialog) {
        RepeatConfigDialog(
            onDismiss = { showRepeatDialog = false },
            onApplyRepeat = { frequency, isInfinite, eventCount ->
                val millis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                val baseDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                if (isInfinite) {
                    reminderList.clear()
                    reminderList.add(ReminderSlot(date = baseDate, time = time))
                    repeatRule = RepeatRule(
                        frequency = frequency,
                        baseDate = baseDate,
                        time = time,
                        isInfinite = true
                    )
                } else {
                    repeatRule = null
                    val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                    val newSlots = ArrayList<ReminderSlot>(eventCount)
                    for (i in 0 until eventCount) {
                        val nextDate = when (frequency) {
                            RepeatFrequency.DAILY -> baseDate.plusDays(i.toLong())
                            RepeatFrequency.WEEKLY -> baseDate.plusWeeks(i.toLong())
                            RepeatFrequency.MONTHLY -> baseDate.plusMonths(i.toLong())
                            RepeatFrequency.YEARLY -> baseDate.plusYears(i.toLong())
                        }
                        if (existingKeys.add(nextDate to time)) {
                            newSlots.add(ReminderSlot(date = nextDate, time = time))
                        }
                    }
                    reminderList.addAll(newSlots)
                }
                showRepeatDialog = false
            }
        )
    }

    validationErrorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { validationErrorMessage = null },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { validationErrorMessage = null }) {
                    Text(strings.acceptButton)
                }
            }
        )
    }
}

@Composable
fun RepeatConfigDialog(
    onDismiss: () -> Unit,
    onApplyRepeat: (RepeatFrequency, Boolean, Int) -> Unit
) {
    val strings = LocalStrings.current
    var selectedFrequency by remember { mutableStateOf(RepeatFrequency.DAILY) }
    var isInfinite by remember { mutableStateOf(false) }
    var countText by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.repeatDialogTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(strings.frequencyLabel, style = MaterialTheme.typography.labelLarge)
                RepeatFrequency.entries.forEach { freq ->
                    val label = when (freq) {
                        RepeatFrequency.DAILY -> strings.repeatDaily
                        RepeatFrequency.WEEKLY -> strings.repeatWeekly
                        RepeatFrequency.MONTHLY -> strings.repeatMonthly
                        RepeatFrequency.YEARLY -> strings.repeatYearly
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedFrequency = freq }
                    ) {
                        RadioButton(
                            selected = selectedFrequency == freq,
                            onClick = { selectedFrequency = freq }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(label)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                Text(strings.repeatModeLabel, style = MaterialTheme.typography.labelLarge)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isInfinite = false }
                ) {
                    RadioButton(
                        selected = !isInfinite,
                        onClick = { isInfinite = false }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatByCountOption)
                }

                if (!isInfinite) {
                    OutlinedTextField(
                        value = countText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 3) {
                                countText = input
                            }
                        },
                        label = { Text(strings.eventCountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, bottom = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isInfinite = true }
                ) {
                    RadioButton(
                        selected = isInfinite,
                        onClick = { isInfinite = true }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatInfiniteOption)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val count = countText.toIntOrNull()?.coerceIn(1, 365) ?: 1
                    onApplyRepeat(selectedFrequency, isInfinite, count)
                }
            ) { Text(strings.applyButton) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
        }
    )
}
```[cite: 2]
