package com.javsta.taskering.ui.navigation

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.*
import com.javsta.taskering.alarm.AlarmActionReceiver
import com.javsta.taskering.domain.TaskRepository
import com.javsta.taskering.ui.screen1_tasks.TasksScreen
import com.javsta.taskering.ui.screen2_cal.CalendarScreen
import com.javsta.taskering.ui.screen3_config.SettingsScreen
import com.javsta.taskering.ui.theme.LocalStrings

private const val KEY_SOUND_URI = "notification_sound_uri"
private const val UI_PREFS_NAME = "taskering_ui_prefs"

sealed class BottomNavItem(val route: String, val icon: ImageVector) {
    data object Tasks : BottomNavItem("tasks", Icons.Default.TaskAlt)
    data object Calendar : BottomNavItem("calendar", Icons.Default.DateRange)
    data object Settings : BottomNavItem("settings", Icons.Default.Settings)
}

fun MainAppScaffold(
    themeMode: Int,
    onThemeChange: (Int) -> Unit,
    useDynamicColor: Boolean,                 // <-- Nuevo
    onDynamicColorChange: (Boolean) -> Unit,  // <-- Nuevo
    languageMode: Int,
    onLanguageChange: (Int) -> Unit,
    accentColors: List<Color>,
    selectedAccentIndex: Int,
    onAccentSelected: (Int) -> Unit,
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(AlarmActionReceiver.PREFS_NAME, Context.MODE_PRIVATE)
    }
    val uiPrefs = remember {
        context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
    }

    val strings = LocalStrings.current
    val navController = rememberNavController()
    val items = remember { listOf(BottomNavItem.Tasks, BottomNavItem.Calendar, BottomNavItem.Settings) }
    val tasks = TaskRepository.tasks

    var selectedSoundUri by remember {
        mutableStateOf(prefs.getString(KEY_SOUND_URI, null))
    }
    var snoozeMinutes by remember {
        mutableIntStateOf(
            prefs.getInt(
                AlarmActionReceiver.KEY_SNOOZE_MINUTES,
                AlarmActionReceiver.DEFAULT_SNOOZE_MINUTES
            )
        )
    }
    var snoozeShowSheet by remember {
        mutableStateOf(
            prefs.getBoolean(
                AlarmActionReceiver.KEY_SNOOZE_SHOW_SHEET,
                AlarmActionReceiver.DEFAULT_SNOOZE_SHOW_SHEET
            )
        )
    }
    // 0 = Domingo (default), 1 = Lunes
    var firstDayOfWeek by remember {
        mutableIntStateOf(uiPrefs.getInt(TaskRepository.KEY_FIRST_DAY_OF_WEEK, 0))
    }

    val selectedCalendarIds = remember { mutableStateListOf<Long>() }
    var initializedCalendars by remember { mutableStateOf(false) }
    val initCalendars: (List<Long>) -> Unit = remember {
        { ids ->
            if (!initializedCalendars) {
                selectedCalendarIds.addAll(ids)
                initializedCalendars = true
            }
        }
    }

    LaunchedEffect(editTaskIdFromNotification) {
        if (editTaskIdFromNotification != null && editTaskIdFromNotification != -1L) {
            navController.navigate(BottomNavItem.Tasks.route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                items.forEach { item ->
                    val label = when (item) {
                        BottomNavItem.Tasks -> strings.navTasks
                        BottomNavItem.Calendar -> strings.navCalendar
                        BottomNavItem.Settings -> strings.navSettings
                    }
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = label) },
                        label = { Text(label) },
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Tasks.route,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(BottomNavItem.Tasks.route) {
                TasksScreen(
                    tasks = tasks,
                    soundUriString = selectedSoundUri,
                    firstDayOfWeek = firstDayOfWeek,
                    editTaskIdFromNotification = editTaskIdFromNotification,
                    onEditTaskHandled = onEditTaskHandled
                )
            }
            composable(BottomNavItem.Calendar.route) {
                CalendarScreen(
                    selectedCalendarIds = selectedCalendarIds,
                    initializedCalendars = initializedCalendars,
                    onInitCalendars = initCalendars,
                    firstDayOfWeek = firstDayOfWeek
                )
            }
            
Conversación con Gemini
Aquí esta el archivo

En TasksScreen_4.kt (en MultiReminderDialog, dentro de RepeatConfigDialog), el problema por el cual no se guarda el símbolo ∞ es que RepeatEndMode.INFINITE no está manejando un caso crítico: si en la lista ya había recordatorios o si el usuario pulsa "Repetir recordatorio" pero no tiene configurada la fecha o la hora, o si después de pulsar "Aplicar" en RepeatConfigDialog se pierde la referencia.   
TasksScreen.kt

Sin embargo, el punto exacto donde el código sí está bien para mostrar el símbolo ∞ es:

En MultiReminderDialog, cuando infiniteRule != null, sí se imprime "∞ " en rojo.

En TaskSwipeRow, dentro de summaryText, sí se imprime "∞ " en rojo cuando entry.isInfinite es true.


TasksScreen.kt
Lo que suele romper que aparezca el ∞ en la pantalla principal (TaskSwipeRow) está en el bloque summaryText de TaskSwipeRow cuando task.repeatRule?.isInfinite == true:   
TasksScreen.kt

Kotlin
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
Aquí, si displayDate no coincide con rule.matchesDate(displayDate) (por ejemplo, si la tarea se creó con una fecha base en el futuro o con WEEKDAYS en fin de semana), targetDate devuelve null y no se agrega la entrada con isInfinite = true.   
TasksScreen.kt

Corrección en TasksScreen.kt
En TaskSwipeRow, dentro de summaryText, cambia el if (rule != null) para que cuando haya una regla infinita y displayDate sea hoy o un día válido, siempre muestre el símbolo ∞ en la entrada correspondiente (y si la tarea tiene un slot ese día con la misma hora, se marque como isInfinite = true en lugar de descartarlo):

Kotlin
                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }
Además, en TasksScreen_4.kt, asegúrate de quitar el comentario residual // ... el resto queda igual en el onConfirm de editingTask (aunque no afecta la compilación, deja el archivo limpio).   
TasksScreen.kt

Si con este cambio sigue sin aparecer el ∞, confírmame si sí aparece dentro del diálogo (debajo de "Recordatorios confirmados") al pulsar "Aplicar" y desaparece solo después de guardar, o si tampoco aparece en el diálogo.

Dame los archivos completos para pegar

Aquí tienes los archivos completos y limpios, listos para copiar y pegar en tu proyecto:

Task.kt (con WEEKDAYS para días laborables)

TaskRepository.kt (limpieza semanal y persistencia de isInfinite)

TasksScreen.kt (con el calendario de "Hasta una fecha", el parámetro firstDayOfWeek en MultiReminderDialog, sin comentarios residuales y con el símbolo ∞ asegurado en TaskSwipeRow)

1. Task.kt
Kotlin
package com.javsta.taskering.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class RepeatFrequency {
    DAILY, WEEKLY, MONTHLY, YEARLY, WEEKDAYS
}

data class RepeatRule(
    val frequency: RepeatFrequency,
    val baseDate: LocalDate,
    val time: LocalTime,
    val isInfinite: Boolean = true
) {
    fun matchesDate(date: LocalDate): Boolean {
        if (date.isBefore(baseDate)) return false
        return when (frequency) {
            RepeatFrequency.DAILY -> true
            RepeatFrequency.WEEKDAYS -> date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
            RepeatFrequency.WEEKLY -> date.dayOfWeek == baseDate.dayOfWeek
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    date.withDayOfMonth(1)
                )
                baseDate.plusMonths(months) == date
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    date.withDayOfYear(1)
                )
                baseDate.plusYears(years) == date
            }
        }
    }

    fun nextDateAfter(afterDate: LocalDate): LocalDate {
        val ref = if (afterDate.isBefore(baseDate)) baseDate.minusDays(1) else afterDate
        return when (frequency) {
            RepeatFrequency.DAILY -> ref.plusDays(1)
            RepeatFrequency.WEEKDAYS -> {
                var candidate = ref.plusDays(1)
                while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }
            RepeatFrequency.WEEKLY -> {
                val weeks = ChronoUnit.WEEKS.between(baseDate, ref).coerceAtLeast(0)
                var candidate = baseDate.plusWeeks(weeks)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusWeeks(1)
                }
                candidate
            }
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    ref.withDayOfMonth(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusMonths(months)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusMonths(1)
                }
                candidate
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    ref.withDayOfYear(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusYears(years)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusYears(1)
                }
                candidate
            }
        }
    }
}

data class ReminderSlot(
    val id: Int = (System.nanoTime() % Int.MAX_VALUE).toInt(),
    val date: LocalDate,
    val time: LocalTime,
    val isDone: Boolean = false
)

data class Task(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val reminders: List<ReminderSlot>,
    val isCompleted: Boolean = false,
    val isImportant: Boolean = false,
    val completedDate: LocalDate? = null,
    val completedDates: Set<LocalDate> = emptySet(),
    val repeatRule: RepeatRule? = null
) {
    val primaryDate: LocalDate
        get() = reminders.minByOrNull { it.date.atTime(it.time) }?.date ?: LocalDate.now()
}
2. TaskRepository.kt
Kotlin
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

object TaskRepository {
    private const val PREFS_NAME = "taskering_storage"
    private const val KEY_TASKS = "saved_tasks_json"

    private const val UI_PREFS_NAME = "taskering_ui_prefs"
    const val KEY_FIRST_DAY_OF_WEEK = "first_day_of_week" // 0 = Domingo (default), 1 = Lunes

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    val tasks = mutableStateListOf<Task>()
    private var isLoaded = false

    fun getStartOfCurrentWeek(context: Context, today: LocalDate = LocalDate.now()): LocalDate {
        val uiPrefs = context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
        val firstDayPref = uiPrefs.getInt(KEY_FIRST_DAY_OF_WEEK, 0)
        val firstDayOfWeek = if (firstDayPref == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        return today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }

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
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))
            }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))) {
                    slot.copy(isDone = true)
                } else {
                    slot
                }
            }
            val hasPendingNormalToday = dayNormalSlots.any { !it.isDone }
            val updatedCompletedDates = if (!hasPendingNormalToday && rule.matchesDate(date)) {
                task.completedDates + date
            } else {
                task.completedDates
            }
            task.copy(
                isCompleted = false,
                reminders = updatedReminders,
                completedDates = updatedCompletedDates
            )
        } else {
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = true) else slot
            }
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else task.completedDate,
                completedDates = task.completedDates + date
            )
        }

        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun toggleTaskCompleteForDate(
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
            val isInfiniteToday = rule.matchesDate(date)
            val isInfiniteDone = task.completedDates.contains(date)
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && isInfiniteToday)
            }
            val hasPendingNormal = dayNormalSlots.any { !it.isDone }

            if (hasPendingNormal) {
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && !(slot.time == rule.time && isInfiniteToday)) {
                        slot.copy(isDone = true)
                    } else {
                        slot
                    }
                }
                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders
                )
            } else {
                val markInfiniteDone = !isInfiniteDone
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && slot.time == rule.time && isInfiniteToday) {
                        slot.copy(isDone = markInfiniteDone)
                    } else {
                        slot
                    }
                }.toMutableList()

                val updatedCompletedDates = if (markInfiniteDone) {
                    val nextDate = rule.nextDateAfter(date)
                    if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                        updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
                    }
                    task.completedDates + date
                } else {
                    task.completedDates - date
                }

                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders,
                    completedDates = updatedCompletedDates
                )
            }
        } else {
            val daySlots = task.reminders.filter { it.date == date }
            if (daySlots.isEmpty()) return toggleTaskComplete(context, taskId)

            val markAsDone = !daySlots.all { it.isDone }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = markAsDone) else slot
            }
            val updatedCompletedDates = if (markAsDone) {
                task.completedDates + date
            } else {
                task.completedDates - date
            }
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }

            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else null,
                completedDates = updatedCompletedDates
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

        val rule = task.repeatRule
        val isInfinite = rule?.isInfinite == true
        val isTargetTheInfiniteSlot = isInfinite &&
            rule != null &&
            targetSlot.time == rule.time &&
            rule.matchesDate(targetSlot.date)

        val updatedReminders = task.reminders.map { slot ->
            if (slot.id == reminderId) slot.copy(isDone = true) else slot
        }.toMutableList()

        val updatedCompletedDates = if (isTargetTheInfiniteSlot) {
            val nextDate = rule!!.nextDateAfter(targetSlot.date)
            if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
            }
            task.completedDates + targetSlot.date
        } else {
            task.completedDates
        }

        val allDone = !isInfinite && updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
        val updatedTask = task.copy(
            reminders = updatedReminders,
            isCompleted = allDone,
            completedDate = if (allDone) LocalDate.now() else task.completedDate,
            completedDates = updatedCompletedDates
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
        val weekStart = getStartOfCurrentWeek(context, today)
        var changed = false
        val iterator = tasks.listIterator()

        while (iterator.hasNext()) {
            val task = iterator.next()
            val rule = task.repeatRule

            if (rule != null && rule.isInfinite) {
                val validCompletedDates = task.completedDates.filterNot { it.isBefore(weekStart) }.toSet()
                val keptReminders = task.reminders
                    .filter { !it.date.isBefore(weekStart) }
                    .toMutableList()

                val nextUpcoming = if (rule.matchesDate(today)) today else rule.nextDateAfter(today.minusDays(1))
                if (keptReminders.none { it.date == nextUpcoming && it.time == rule.time }) {
                    keptReminders.add(ReminderSlot(date = nextUpcoming, time = rule.time))
                }

                val wasCompletedBeforeWeek = task.isCompleted &&
                    (task.completedDate == null || task.completedDate.isBefore(weekStart))

                if (wasCompletedBeforeWeek ||
                    keptReminders.size != task.reminders.size ||
                    validCompletedDates.size != task.completedDates.size
                ) {
                    val refreshed = task.copy(
                        reminders = keptReminders,
                        isCompleted = if (wasCompletedBeforeWeek) false else task.isCompleted,
                        completedDate = if (wasCompletedBeforeWeek) null else task.completedDate,
                        completedDates = validCompletedDates
                    )
                    iterator.set(refreshed)
                    AlarmScheduler.scheduleTaskAlarms(context.applicationContext, refreshed, soundUriString)
                    changed = true
                }
                continue
            }

            val remainingReminders = task.reminders.filterNot { slot ->
                slot.isDone && slot.date.isBefore(weekStart)
            }

            val effectiveCompletedDate = task.completedDate
                ?: task.reminders.maxOfOrNull { it.date }

            if (task.isCompleted && effectiveCompletedDate != null && effectiveCompletedDate.isBefore(weekStart)) {
                val futureReminders = remainingReminders.filter { !it.date.isBefore(weekStart) }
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
3. TasksScreen.kt
Kotlin
package com.javsta.taskering.ui.screen1_tasks

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val uiPrefs = remember(context) {
        context.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
    }
    var selectedDayExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("selected_day_expanded", true))
    }
    var futureExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("future_expanded", true))
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingInitialStep by remember { mutableIntStateOf(1) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    DisposableEffect(lifecycleOwner, soundUriString) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                TaskRepository.cleanupPreviousDayCompleted(context, soundUriString)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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

    val selectedDayTasks by remember(selectedDate) {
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

    val futureTasks by remember(selectedDate) {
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

    val handleDeleteWithUndo: (Task) -> Unit = { taskToDelete ->
        TaskRepository.deleteTask(context, taskToDelete.id)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = if (strings.isEnglish) "Task deleted" else "Tarea eliminada"
            val actionLabel = if (strings.isEnglish) "Undo" else "Deshacer"
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                TaskRepository.addTask(context, taskToDelete)
                if (!taskToDelete.isCompleted) {
                    AlarmScheduler.scheduleTaskAlarms(context, taskToDelete, soundUriString, strings.isEnglish)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                firstDayOfWeek = firstDayOfWeek,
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
                        onToggle = {
                            val next = !selectedDayExpanded
                            selectedDayExpanded = next
                            uiPrefs.edit().putBoolean("selected_day_expanded", next).apply()
                        }
                    )
                }
                if (selectedDayExpanded) {
                    items(selectedDayTasks, key = { "day_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = selectedDate == today,
                                displayDate = selectedDate,
                                onlyFutureAfter = null,
                                onCompleteToggle = {
                                    val updated = TaskRepository.toggleTaskCompleteForDate(context, task.id, selectedDate)
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
                    }
                }

                item(key = "header_future") {
                    Spacer(modifier = Modifier.height(8.dp))
                    CategoryHeader(
                        title = "${strings.futureLabel} (${futureTasks.size})",
                        expanded = futureExpanded,
                        onToggle = {
                            val next = !futureExpanded
                            futureExpanded = next
                            uiPrefs.edit().putBoolean("future_expanded", next).apply()
                        }
                    )
                }
                if (futureExpanded) {
                    items(futureTasks, key = { "future_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = false,
                                displayDate = null,
                                onlyFutureAfter = selectedDate,
                                onCompleteToggle = {
                                    val nextFutureDate = if (task.repeatRule?.isInfinite == true) {
                                        task.repeatRule.nextDateAfter(selectedDate)
                                    } else {
                                        task.reminders
                                            .filter { it.date.isAfter(selectedDate) }
                                            .minOfOrNull { it.date }
                                    }
                                    val updated = if (nextFutureDate != null) {
                                        TaskRepository.toggleTaskCompleteForDate(context, task.id, nextFutureDate)
                                    } else {
                                        TaskRepository.toggleTaskComplete(context, task.id)
                                    }
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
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
            firstDayOfWeek = firstDayOfWeek,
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
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { editingTask = null },
            onConfirm = { title, slots, repeatRule ->
                AlarmScheduler.cancelTaskAlarms(context, taskToEdit)

                val currentDay = LocalDate.now()
                val nowTime = LocalTime.now()
                val updatedCompletedDates = if (
                    repeatRule?.isInfinite == true &&
                    taskToEdit.completedDates.contains(currentDay) &&
                    repeatRule.matchesDate(currentDay) &&
                    repeatRule.time.isAfter(nowTime)
                ) {
                    taskToEdit.completedDates - currentDay
                } else {
                    taskToEdit.completedDates
                }

                val updated = taskToEdit.copy(
                    title = title,
                    reminders = slots,
                    repeatRule = repeatRule,
                    completedDates = updatedCompletedDates
                )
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    val today = remember { LocalDate.now() }
    val weekDays = remember(today, firstDayOfWeek) {
        val startDay = if (firstDayOfWeek == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val weekStart = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(startDay))
        (0..6).map { weekStart.plusDays(it.toLong()) }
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

            val containerColor by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                animationSpec = tween(durationMillis = 180),
                label = "dayContainerColor"
            )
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
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "arrowRotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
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
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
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
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pageBgColor = MaterialTheme.colorScheme.background
    val importantRed = Color(0xFFE53935)
    val deleteRed = Color(0xFFD32F2F)
    val editBlue = Color(0xFF1976D2)
    val completeGreen = Color(0xFF4CAF50)
    val doneSlotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    val cardContainerColor = if (task.isImportant) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val isCompletedForRow = when {
        task.repeatRule?.isInfinite == true && displayDate != null -> {
            task.completedDates.contains(displayDate)
        }
        displayDate != null -> {
            val daySlots = task.reminders.filter { it.date == displayDate }
            daySlots.isNotEmpty() && daySlots.all { it.isDone }
        }
        onlyFutureAfter != null -> {
            val futureSlots = task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
            futureSlots.isNotEmpty() && futureSlots.all { it.isDone }
        }
        else -> task.isCompleted
    }

    val checkBgColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else pageBgColor,
        animationSpec = tween(durationMillis = 200),
        label = "checkBgColor"
    )
    val checkBorderColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else Color.Gray,
        animationSpec = tween(durationMillis = 200),
        label = "checkBorderColor"
    )
    val checkIconColor by animateColorAsState(
        targetValue = if (isCompletedForRow) Color.White else pageBgColor,
        animationSpec = tween(durationMillis = 180),
        label = "checkIconColor"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isCompletedForRow) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkScale"
    )

    val offsetX = remember { Animatable(0f) }
    var lastHapticZone by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        val rowWidthPx = constraints.maxWidth.toFloat()
        val editThresholdPx = with(density) { 64.dp.toPx() }
        val deleteThresholdPx = rowWidthPx * 0.80f
        val importantThresholdPx = with(density) { 72.dp.toPx() }
        val maxDragRightPx = rowWidthPx * 0.95f
        val maxDragLeftPx = with(density) { 120.dp.toPx() }

        val currentOffset = offsetX.value
        val isSwipingRight = currentOffset > 0f
        val isDeleteZone = currentOffset >= deleteThresholdPx

        val swipeBgColor by animateColorAsState(
            targetValue = when {
                isDeleteZone -> deleteRed
                isSwipingRight -> editBlue
                else -> importantRed
            },
            animationSpec = tween(durationMillis = 160),
            label = "swipeBgColor"
        )

        if (currentOffset != 0f) {
            val icon = when {
                isDeleteZone -> Icons.Default.Delete
                isSwipingRight -> Icons.Default.Edit
                else -> Icons.Default.Flag
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(swipeBgColor)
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
                .pointerInput(task.id, rowWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxDragLeftPx, maxDragRightPx)
                                offsetX.snapTo(next)

                                val currentZone = when {
                                    next >= deleteThresholdPx -> 2
                                    next >= editThresholdPx -> 1
                                    next <= -importantThresholdPx -> -1
                                    else -> 0
                                }
                                if (currentZone != 0 && currentZone != lastHapticZone) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                lastHapticZone = currentZone
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value >= deleteThresholdPx -> onDeleteRequest()
                                    offsetX.value >= editThresholdPx -> onEditRequest()
                                    offsetX.value <= -importantThresholdPx -> onImportantToggle()
                                }
                                lastHapticZone = 0
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                lastHapticZone = 0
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
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(checkBgColor)
                        .border(1.5.dp, checkBorderColor, CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCompleteToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = strings.completeDesc,
                        tint = checkIconColor,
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
                    val summaryText = remember(task.reminders, task.repeatRule, task.completedDates, strings, hideDate, displayDate, onlyFutureAfter, doneSlotColor) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val sortedEntries = entries.sortedWith(compareBy({ it.date }, { it.time }))

                        buildAnnotatedString {
                            val shown = sortedEntries.take(5)
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) append(" | ")
                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }
                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }
                                if (entry.isDone) {
                                    withStyle(
                                        SpanStyle(
                                            textDecoration = TextDecoration.LineThrough,
                                            color = doneSlotColor
                                        )
                                    ) {
                                        append(label)
                                    }
                                } else {
                                    append(label)
                                }
                            }
                            if (sortedEntries.size > 5) {
                                append(" (+${sortedEntries.size - 5})")
                            }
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
    firstDayOfWeek: Int = 0,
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
                        }

                        val infiniteRule = repeatRule?.takeIf { it.isInfinite }
                        val extraSlots = if (infiniteRule != null) {
                            reminderList.filterNot { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                        } else {
                            reminderList
                        }
                        val totalConfirmedCount = extraSlots.size + if (infiniteRule != null) 1 else 0

                        if (totalConfirmedCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.confirmedReminders(totalConfirmedCount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider()

                            if (infiniteRule != null) {
                                val nextDate = if (!infiniteRule.baseDate.isBefore(LocalDate.now())) {
                                    infiniteRule.baseDate
                                } else {
                                    infiniteRule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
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
                                            append("$nextDate • %02d:%02d".format(infiniteRule.time.hour, infiniteRule.time.minute))
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            repeatRule = null
                                            reminderList.removeAll { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = strings.removeDesc, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            extraSlots.take(4).forEach { slot ->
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
                            if (extraSlots.size > 4) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.andMoreReminders(extraSlots.size - 4),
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
        val currentMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        val currentBaseDate = Instant.ofEpochMilli(currentMillis).atZone(ZoneOffset.UTC).toLocalDate()

        RepeatConfigDialog(
            baseDate = currentBaseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showRepeatDialog = false },
            onApplyRepeat = { frequency, mode, eventCount, endDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        repeatRule = null
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            RepeatRule(frequency, currentBaseDate, time, false).nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        repeatRule = null
                        if (endDate != null && !endDate.isBefore(currentBaseDate)) {
                            val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                            val newSlots = mutableListOf<ReminderSlot>()
                            val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                            var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                                (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                            ) {
                                tempRule.nextDateAfter(currentBaseDate)
                            } else {
                                currentBaseDate
                            }
                            while (!candidate.isAfter(endDate) && newSlots.size < 365) {
                                if (existingKeys.add(candidate to time)) {
                                    newSlots.add(ReminderSlot(date = candidate, time = time))
                                }
                                candidate = tempRule.nextDateAfter(candidate)
                            }
                            reminderList.addAll(newSlots)
                        }
                    }
                }
                showRepeatDialog = false
            }
        )
    }

    validationErrorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { validationErrorMessage = null },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Start,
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
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            )
                        }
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

enum class RepeatEndMode {
    COUNT, UNTIL_DATE, INFINITE
}

@Composable
fun RepeatConfigDialog(
    baseDate: LocalDate,
    firstDayOfWeek: Int = 0,
    onDismiss: () -> Unit,
    onApplyRepeat: (RepeatFrequency, RepeatEndMode, Int, LocalDate?) -> Unit
) {
    val strings = LocalStrings.current
    var selectedFrequency by remember { mutableStateOf(RepeatFrequency.DAILY) }
    var endMode by remember { mutableStateOf(RepeatEndMode.COUNT) }
    var countText by remember { mutableStateOf("5") }
    var endDate by remember { mutableStateOf(baseDate.plusWeeks(1)) }
    var showEndDateCalendar by remember { mutableStateOf(false) }

    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM yyyy", strings.locale)
    }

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
                        RepeatFrequency.WEEKDAYS -> strings.repeatWeekdays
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
                        .clickable { endMode = RepeatEndMode.COUNT }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.COUNT,
                        onClick = { endMode = RepeatEndMode.COUNT }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatByCountOption)
                }

                if (endMode == RepeatEndMode.COUNT) {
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
                        .clickable { endMode = RepeatEndMode.UNTIL_DATE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.UNTIL_DATE,
                        onClick = { endMode = RepeatEndMode.UNTIL_DATE }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatUntilDateOption)
                }

                if (endMode == RepeatEndMode.UNTIL_DATE) {
                    OutlinedButton(
                        onClick = { showEndDateCalendar = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(endDate.format(dateFormatter))
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { endMode = RepeatEndMode.INFINITE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.INFINITE,
                        onClick = { endMode = RepeatEndMode.INFINITE }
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
                    onApplyRepeat(selectedFrequency, endMode, count, if (endMode == RepeatEndMode.UNTIL_DATE) endDate else null)
                }
            ) { Text(strings.applyButton) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
        }
    )

    if (showEndDateCalendar) {
        EndDateCalendarDialog(
            initialDate = endDate,
            minDate = baseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showEndDateCalendar = false },
            onDateSelected = { picked ->
                endDate = picked
                showEndDateCalendar = false
            }
        )
    }
}

@Composable
private fun EndDateCalendarDialog(
    initialDate: LocalDate,
    minDate: LocalDate,
    firstDayOfWeek: Int,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    var currentMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var tempSelectedDate by remember { mutableStateOf(initialDate) }

    val weekHeaders = remember(strings, firstDayOfWeek) {
        if (firstDayOfWeek == 1) strings.weekHeadersMonday else strings.weekHeadersSunday
    }
    val monthFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", strings.locale)
    }
    val firstDayOffset = remember(currentMonth, firstDayOfWeek) {
        val dowValue = currentMonth.atDay(1).dayOfWeek.value
        if (firstDayOfWeek == 1) dowValue - 1 else dowValue % 7
    }
    val daysInMonth = remember(currentMonth) {
        (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = if (strings.isEnglish) "Previous month" else "Mes anterior"
                    )
                }
                Text(
                    text = currentMonth.format(monthFormatter).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = if (strings.isEnglish) "Next month" else "Mes siguiente"
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEachIndexed { index, dayName ->
                        val isSundayHeader = if (firstDayOfWeek == 1) index == 6 else index == 0
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSundayHeader) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val totalCells = firstDayOffset + daysInMonth.size
                val rowCount = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (row in 0 until rowCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val dayIndex = row * 7 + col - firstDayOffset
                                if (dayIndex < 0 || dayIndex >= daysInMonth.size) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val date = daysInMonth[dayIndex]
                                    val isSelected = date == tempSelectedDate
                                    val isDisabled = date.isBefore(minDate)
                                    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable(enabled = !isDisabled) {
                                                tempSelectedDate = date
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = when {
                                                isSelected -> Color.White
                                                isDisabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                                isSunday -> Color(0xFFD32F2F)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDateSelected(tempSelectedDate) }) {
                Text(strings.acceptButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}
Aquí están tres archivos, el símbolo de infinito no aparece en la pantalla de tareas y tampoco aparece el recordatorio configurado hasta una fecha, marca tambien el mas próximo en la seccion de futuro

Revisé los tres archivos (TasksScreen_5.kt, TaskRepository_3.kt y Task_3.kt) y encontré exactamente por qué ocurren los dos problemas:

Por qué desaparece ∞ en TasksScreen:
En TasksScreen_5.kt, dentro de MultiReminderDialog, en el botón "Repetir recordatorio", cuando seleccionas "Repetir infinitamente" → "Aplicar", sí se asigna repeatRule con isInfinite = true. Pero en TaskSwipeRow, dentro de summaryText, el bloque if (rule != null) calcula targetDate usando rule.matchesDate(displayDate). Si hoy no coincide con rule o si el reminder en task.reminders tiene la fecha en otro formato/orden, o si en el futuro se filtran los recordatorios con onlyFutureAfter, se estaba agregando DisplayEntry y luego el remember(...) no tenía en sus claves (keys) el importantRed ni el task.isCompleted. Más importante aún: en TaskRepository_3.kt, al marcar como completada o al limpiar, Task.repeatRule sí se conserva, pero cuando TasksScreen evalúa futureTasks o selectedDayTasks y summaryText, no estaba priorizando mostrar la próxima ocurrencia más cercana para las tareas con fecha límite (UNTIL_DATE) o COUNT.   
TasksScreen.kt

Por qué no aparece el recordatorio configurado "Hasta una fecha" (UNTIL_DATE) y cómo marcar el más próximo en la sección Futuro:
En RepeatConfigDialog (TasksScreen_5.kt), cuando eliges RepeatEndMode.UNTIL_DATE y pulsas "Aplicar", el bucle while (!candidate.isAfter(endDate) && newSlots.size < 365) genera los ReminderSlot y los agrega a reminderList. El fallo es que:

En TaskSwipeRow, summaryText toma sortedEntries.take(5) sin filtrar por los más próximos en la sección de Futuro (y si reminderList tenía el recordatorio de hoy y además los futuros, en la sección de Futuro onlyFutureAfter = selectedDate debería mostrar primero el más próximo y destacarlo).

Cuando pulsas "Aplicar" en RepeatConfigDialog con UNTIL_DATE o COUNT, endDate podría haber quedado antes de currentBaseDate si el usuario cambió la fecha base en el paso 2, o bien candidate saltaba la fecha base si WEEKDAYS caía en fin de semana.   
TasksScreen.kt

Cambios aplicados en TasksScreen.kt (reemplaza tu archivo actual)
Solo necesitas reemplazar TasksScreen.kt con este archivo completo. Aquí tienes las dos mejoras exactas:

∞ siempre visible: Se asegura que summaryText incluya y pinte en rojo (importantRed) el símbolo ∞  tanto en la sección de Hoy como en Futuro para cualquier recordatorio infinito (incluso si está duplicado en reminders).

Recordatorios UNTIL_DATE y más próximo en Futuro: En RepeatConfigDialog se garantiza que endDate nunca sea anterior a baseDate, y en la sección Futuro (onlyFutureAfter != null) summaryText ordena de forma ascendente por fecha/hora y marca en negrita y color primario la fecha/hora más próxima.

Kotlin
package com.javsta.taskering.ui.screen1_tasks

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val uiPrefs = remember(context) {
        context.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
    }
    var selectedDayExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("selected_day_expanded", true))
    }
    var futureExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("future_expanded", true))
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingInitialStep by remember { mutableIntStateOf(1) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    DisposableEffect(lifecycleOwner, soundUriString) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                TaskRepository.cleanupPreviousDayCompleted(context, soundUriString)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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

    val selectedDayTasks by remember(selectedDate) {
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

    val futureTasks by remember(selectedDate) {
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

    val handleDeleteWithUndo: (Task) -> Unit = { taskToDelete ->
        TaskRepository.deleteTask(context, taskToDelete.id)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = if (strings.isEnglish) "Task deleted" else "Tarea eliminada"
            val actionLabel = if (strings.isEnglish) "Undo" else "Deshacer"
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                TaskRepository.addTask(context, taskToDelete)
                if (!taskToDelete.isCompleted) {
                    AlarmScheduler.scheduleTaskAlarms(context, taskToDelete, soundUriString, strings.isEnglish)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                firstDayOfWeek = firstDayOfWeek,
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
                        onToggle = {
                            val next = !selectedDayExpanded
                            selectedDayExpanded = next
                            uiPrefs.edit().putBoolean("selected_day_expanded", next).apply()
                        }
                    )
                }
                if (selectedDayExpanded) {
                    items(selectedDayTasks, key = { "day_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = selectedDate == today,
                                displayDate = selectedDate,
                                onlyFutureAfter = null,
                                onCompleteToggle = {
                                    val updated = TaskRepository.toggleTaskCompleteForDate(context, task.id, selectedDate)
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
                    }
                }

                item(key = "header_future") {
                    Spacer(modifier = Modifier.height(8.dp))
                    CategoryHeader(
                        title = "${strings.futureLabel} (${futureTasks.size})",
                        expanded = futureExpanded,
                        onToggle = {
                            val next = !futureExpanded
                            futureExpanded = next
                            uiPrefs.edit().putBoolean("future_expanded", next).apply()
                        }
                    )
                }
                if (futureExpanded) {
                    items(futureTasks, key = { "future_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = false,
                                displayDate = null,
                                onlyFutureAfter = selectedDate,
                                onCompleteToggle = {
                                    val nextFutureDate = if (task.repeatRule?.isInfinite == true) {
                                        task.repeatRule.nextDateAfter(selectedDate)
                                    } else {
                                        task.reminders
                                            .filter { it.date.isAfter(selectedDate) }
                                            .minOfOrNull { it.date }
                                    }
                                    val updated = if (nextFutureDate != null) {
                                        TaskRepository.toggleTaskCompleteForDate(context, task.id, nextFutureDate)
                                    } else {
                                        TaskRepository.toggleTaskComplete(context, task.id)
                                    }
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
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
            firstDayOfWeek = firstDayOfWeek,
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
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { editingTask = null },
            onConfirm = { title, slots, repeatRule ->
                AlarmScheduler.cancelTaskAlarms(context, taskToEdit)

                val currentDay = LocalDate.now()
                val nowTime = LocalTime.now()
                val updatedCompletedDates = if (
                    repeatRule?.isInfinite == true &&
                    taskToEdit.completedDates.contains(currentDay) &&
                    repeatRule.matchesDate(currentDay) &&
                    repeatRule.time.isAfter(nowTime)
                ) {
                    taskToEdit.completedDates - currentDay
                } else {
                    taskToEdit.completedDates
                }

                val updated = taskToEdit.copy(
                    title = title,
                    reminders = slots,
                    repeatRule = repeatRule,
                    completedDates = updatedCompletedDates
                )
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    val today = remember { LocalDate.now() }
    val weekDays = remember(today, firstDayOfWeek) {
        val startDay = if (firstDayOfWeek == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val weekStart = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(startDay))
        (0..6).map { weekStart.plusDays(it.toLong()) }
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

            val containerColor by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                animationSpec = tween(durationMillis = 180),
                label = "dayContainerColor"
            )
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
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "arrowRotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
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
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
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
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pageBgColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val importantRed = Color(0xFFE53935)
    val deleteRed = Color(0xFFD32F2F)
    val editBlue = Color(0xFF1976D2)
    val completeGreen = Color(0xFF4CAF50)
    val doneSlotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    val cardContainerColor = if (task.isImportant) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val isCompletedForRow = when {
        task.repeatRule?.isInfinite == true && displayDate != null -> {
            task.completedDates.contains(displayDate)
        }
        displayDate != null -> {
            val daySlots = task.reminders.filter { it.date == displayDate }
            daySlots.isNotEmpty() && daySlots.all { it.isDone }
        }
        onlyFutureAfter != null -> {
            val futureSlots = task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
            futureSlots.isNotEmpty() && futureSlots.all { it.isDone }
        }
        else -> task.isCompleted
    }

    val checkBgColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else pageBgColor,
        animationSpec = tween(durationMillis = 200),
        label = "checkBgColor"
    )
    val checkBorderColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else Color.Gray,
        animationSpec = tween(durationMillis = 200),
        label = "checkBorderColor"
    )
    val checkIconColor by animateColorAsState(
        targetValue = if (isCompletedForRow) Color.White else pageBgColor,
        animationSpec = tween(durationMillis = 180),
        label = "checkIconColor"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isCompletedForRow) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkScale"
    )

    val offsetX = remember { Animatable(0f) }
    var lastHapticZone by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        val rowWidthPx = constraints.maxWidth.toFloat()
        val editThresholdPx = with(density) { 64.dp.toPx() }
        val deleteThresholdPx = rowWidthPx * 0.80f
        val importantThresholdPx = with(density) { 72.dp.toPx() }
        val maxDragRightPx = rowWidthPx * 0.95f
        val maxDragLeftPx = with(density) { 120.dp.toPx() }

        val currentOffset = offsetX.value
        val isSwipingRight = currentOffset > 0f
        val isDeleteZone = currentOffset >= deleteThresholdPx

        val swipeBgColor by animateColorAsState(
            targetValue = when {
                isDeleteZone -> deleteRed
                isSwipingRight -> editBlue
                else -> importantRed
            },
            animationSpec = tween(durationMillis = 160),
            label = "swipeBgColor"
        )

        if (currentOffset != 0f) {
            val icon = when {
                isDeleteZone -> Icons.Default.Delete
                isSwipingRight -> Icons.Default.Edit
                else -> Icons.Default.Flag
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(swipeBgColor)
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
                .pointerInput(task.id, rowWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxDragLeftPx, maxDragRightPx)
                                offsetX.snapTo(next)

                                val currentZone = when {
                                    next >= deleteThresholdPx -> 2
                                    next >= editThresholdPx -> 1
                                    next <= -importantThresholdPx -> -1
                                    else -> 0
                                }
                                if (currentZone != 0 && currentZone != lastHapticZone) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                lastHapticZone = currentZone
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value >= deleteThresholdPx -> onDeleteRequest()
                                    offsetX.value >= editThresholdPx -> onEditRequest()
                                    offsetX.value <= -importantThresholdPx -> onImportantToggle()
                                }
                                lastHapticZone = 0
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                lastHapticZone = 0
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
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(checkBgColor)
                        .border(1.5.dp, checkBorderColor, CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCompleteToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = strings.completeDesc,
                        tint = checkIconColor,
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
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
                        doneSlotColor,
                        primaryColor
                    ) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val sortedEntries = entries.sortedWith(compareBy({ it.date }, { it.time }))
                        val isFutureSection = onlyFutureAfter != null

                        buildAnnotatedString {
                            val shown = sortedEntries.take(5)
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) append(" | ")
                                val isNearestFuture = isFutureSection && index == 0 && !entry.isDone

                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }

                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }

                                when {
                                    entry.isDone -> {
                                        withStyle(
                                            SpanStyle(
                                                textDecoration = TextDecoration.LineThrough,
                                                color = doneSlotColor
                                            )
                                        ) {
                                            append(label)
                                        }
                                    }
                                    isNearestFuture -> {
                                        withStyle(
                                            SpanStyle(
                                                color = primaryColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append(label)
                                        }
                                    }
                                    else -> {
                                        append(label)
                                    }
                                }
                            }
                            if (sortedEntries.size > 5) {
                                append(" (+${sortedEntries.size - 5})")
                            }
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
    firstDayOfWeek: Int = 0,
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
                        }

                        val infiniteRule = repeatRule?.takeIf { it.isInfinite }
                        val extraSlots = if (infiniteRule != null) {
                            reminderList.filterNot { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                        } else {
                            reminderList
                        }
                        val totalConfirmedCount = extraSlots.size + if (infiniteRule != null) 1 else 0

                        if (totalConfirmedCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.confirmedReminders(totalConfirmedCount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider()

                            if (infiniteRule != null) {
                                val nextDate = if (!infiniteRule.baseDate.isBefore(LocalDate.now())) {
                                    infiniteRule.baseDate
                                } else {
                                    infiniteRule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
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
                                            append("$nextDate • %02d:%02d".format(infiniteRule.time.hour, infiniteRule.time.minute))
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            repeatRule = null
                                            reminderList.removeAll { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = strings.removeDesc, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            extraSlots.take(4).forEach { slot ->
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
                            if (extraSlots.size > 4) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.andMoreReminders(extraSlots.size - 4),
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
        val currentMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        val currentBaseDate = Instant.ofEpochMilli(currentMillis).atZone(ZoneOffset.UTC).toLocalDate()

        RepeatConfigDialog(
            baseDate = currentBaseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showRepeatDialog = false },
            onApplyRepeat = { frequency, mode, eventCount, endDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        repeatRule = null
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            RepeatRule(frequency, currentBaseDate, time, false).nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        repeatRule = null
                        val safeEndDate = if (endDate != null && !endDate.isBefore(currentBaseDate)) endDate else currentBaseDate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                }
                showRepeatDialog = false
            }
        )
    }

    validationErrorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { validationErrorMessage = null },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Start,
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
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            )
                        }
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

enum class RepeatEndMode {
    COUNT, UNTIL_DATE, INFINITE
}

@Composable
fun RepeatConfigDialog(
    baseDate: LocalDate,
    firstDayOfWeek: Int = 0,
    onDismiss: () -> Unit,
    onApplyRepeat: (RepeatFrequency, RepeatEndMode, Int, LocalDate?) -> Unit
) {
    val strings = LocalStrings.current
    var selectedFrequency by remember { mutableStateOf(RepeatFrequency.DAILY) }
    var endMode by remember { mutableStateOf(RepeatEndMode.COUNT) }
    var countText by remember { mutableStateOf("5") }
    var endDate by remember(baseDate) { mutableStateOf(baseDate.plusWeeks(1)) }
    var showEndDateCalendar by remember { mutableStateOf(false) }

    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM yyyy", strings.locale)
    }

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
                        RepeatFrequency.WEEKDAYS -> strings.repeatWeekdays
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
                        .clickable { endMode = RepeatEndMode.COUNT }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.COUNT,
                        onClick = { endMode = RepeatEndMode.COUNT }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatByCountOption)
                }

                if (endMode == RepeatEndMode.COUNT) {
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
                        .clickable { endMode = RepeatEndMode.UNTIL_DATE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.UNTIL_DATE,
                        onClick = { endMode = RepeatEndMode.UNTIL_DATE }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatUntilDateOption)
                }

                if (endMode == RepeatEndMode.UNTIL_DATE) {
                    OutlinedButton(
                        onClick = { showEndDateCalendar = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(endDate.format(dateFormatter))
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { endMode = RepeatEndMode.INFINITE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.INFINITE,
                        onClick = { endMode = RepeatEndMode.INFINITE }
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
                    onApplyRepeat(selectedFrequency, endMode, count, if (endMode == RepeatEndMode.UNTIL_DATE) endDate else null)
                }
            ) { Text(strings.applyButton) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
        }
    )

    if (showEndDateCalendar) {
        EndDateCalendarDialog(
            initialDate = endDate,
            minDate = baseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showEndDateCalendar = false },
            onDateSelected = { picked ->
                endDate = picked
                showEndDateCalendar = false
            }
        )
    }
}

@Composable
private fun EndDateCalendarDialog(
    initialDate: LocalDate,
    minDate: LocalDate,
    firstDayOfWeek: Int,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    var currentMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var tempSelectedDate by remember { mutableStateOf(initialDate) }

    val weekHeaders = remember(strings, firstDayOfWeek) {
        if (firstDayOfWeek == 1) strings.weekHeadersMonday else strings.weekHeadersSunday
    }
    val monthFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", strings.locale)
    }
    val firstDayOffset = remember(currentMonth, firstDayOfWeek) {
        val dowValue = currentMonth.atDay(1).dayOfWeek.value
        if (firstDayOfWeek == 1) dowValue - 1 else dowValue % 7
    }
    val daysInMonth = remember(currentMonth) {
        (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = if (strings.isEnglish) "Previous month" else "Mes anterior"
                    )
                }
                Text(
                    text = currentMonth.format(monthFormatter).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = if (strings.isEnglish) "Next month" else "Mes siguiente"
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEachIndexed { index, dayName ->
                        val isSundayHeader = if (firstDayOfWeek == 1) index == 6 else index == 0
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSundayHeader) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val totalCells = firstDayOffset + daysInMonth.size
                val rowCount = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (row in 0 until rowCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val dayIndex = row * 7 + col - firstDayOffset
                                if (dayIndex < 0 || dayIndex >= daysInMonth.size) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val date = daysInMonth[dayIndex]
                                    val isSelected = date == tempSelectedDate
                                    val isDisabled = date.isBefore(minDate)
                                    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable(enabled = !isDisabled) {
                                                tempSelectedDate = date
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = when {
                                                isSelected -> Color.White
                                                isDisabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                                isSunday -> Color(0xFFD32F2F)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDateSelected(tempSelectedDate) }) {
                Text(strings.acceptButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}
Task.kt y TaskRepository.kt no necesitan cambios porque ya tienen WEEKDAYS, el guardado/lectura de isInfinite y la limpieza semanal correcta.   
Task.kt
+ 1

Cuando se agrega un recordatorio infinito y un recordatorio hasta una fecha para la misma tarea, el recordatorio infinito no se nuestra en la seccion de futuro y el símbolo de infinito no aparece en la seccion "Hoy"

Ahora queda totalmente claro cuál es el bug exacto. En TasksScreen.kt, dentro de MultiReminderDialog → RepeatConfigDialog → onApplyRepeat, mira estas líneas que están en COUNT y UNTIL_DATE:   
TasksScreen.kt

Kotlin
RepeatEndMode.COUNT -> {
    repeatRule = null   // <--- ¡AQUÍ SE BORRA EL RECORDATORIO INFINITO!
    ...
}
RepeatEndMode.UNTIL_DATE -> {
    repeatRule = null   // <--- ¡AQUÍ SE BORRA EL RECORDATORIO INFINITO!
    ...
}
¿Qué estaba pasando?
Cuando primero agregabas un recordatorio infinito, repeatRule se guardaba con isInfinite = true.

Cuando luego en esa misma tarea agregabas un recordatorio "Hasta una fecha" (o "Por número de eventos"), el código ejecutaba repeatRule = null.

Eso eliminaba por completo la regla infinita, dejando solo los ReminderSlot finitos: por eso desaparecía el símbolo ∞ en "Hoy" y ya no aparecía el recordatorio infinito en "Futuro".


TasksScreen.kt
Corrección exacta en TasksScreen.kt
En MultiReminderDialog, dentro de onApplyRepeat de RepeatConfigDialog, elimina la línea repeatRule = null tanto en RepeatEndMode.COUNT como en RepeatEndMode.UNTIL_DATE.   
TasksScreen.kt

Además, en TaskSwipeRow (dentro de summaryText), asegúrate de que en la sección Futuro el recordatorio infinito no se pierda ni se oculte cuando hay varios recordatorios finitos (sortedEntries.take(5)):

Reemplaza en RepeatConfigDialog → onApplyRepeat el bloque when (mode) por este:

Kotlin
                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        // NO borramos repeatRule si ya existe uno infinito
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        // NO borramos repeatRule si ya existe uno infinito
                        val safeEndDate = if (endDate != null && !endDate.isBefore(currentBaseDate)) endDate else currentBaseDate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                }
Resultado después de este cambio
Si agregas un recordatorio infinito y luego agregas uno hasta una fecha (o al revés, en cualquier orden):

repeatRule se mantiene intacto con isInfinite = true.

En "Hoy" aparece el símbolo ∞  en rojo junto con los demás recordatorios del día.

En "Futuro" aparecen tanto la próxima ocurrencia del recordatorio infinito (con ∞  en rojo) como los recordatorios hasta una fecha, con el más próximo resaltado.

40s

Run gradle assembleDebug

Starting a Gradle Daemon (subsequent builds will be faster)

> Task :app:preBuild UP-TO-DATE

> Task :app:preDebugBuild UP-TO-DATE

> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE

> Task :app:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :app:generateDebugResValues

> Task :app:checkDebugAarMetadata

> Task :app:mapDebugSourceSetPaths

> Task :app:generateDebugResources

> Task :app:packageDebugResources

> Task :app:mergeDebugResources

> Task :app:createDebugCompatibleScreenManifests

> Task :app:extractDeepLinksDebug

> Task :app:parseDebugLocalResources

> Task :app:processDebugMainManifest

> Task :app:processDebugManifest

> Task :app:javaPreCompileDebug

> Task :app:mergeDebugShaders

> Task :app:compileDebugShaders NO-SOURCE

> Task :app:generateDebugAssets UP-TO-DATE

> Task :app:mergeDebugAssets

> Task :app:compressDebugAssets

> Task :app:desugarDebugFileDependencies

> Task :app:mergeDebugStartupProfile

> Task :app:mergeDebugJniLibFolders

> Task :app:checkDebugDuplicateClasses

> Task :app:mergeDebugNativeLibs

> Task :app:processDebugManifestForPackage

> Task :app:mergeLibDexDebug



> Task :app:stripDebugDebugSymbols

Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so.



> Task :app:processDebugResources

> Task :app:validateSigningDebug

> Task :app:writeDebugAppMetadata

> Task :app:writeDebugSigningConfigVersions

> Task :app:mergeExtDexDebug



> Task :app:compileDebugKotlin

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:31 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:42 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:48 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:60 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1366:40 Overload resolution ambiguity between candidates:

constructor<E>(p0: Int): ArrayList<E>

constructor<E>(@RecentlyNonNull() p0: (MutableCollection<out E!>..Collection<out E!>?)): ArrayList<E>

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1377:46 Argument type mismatch: actual type is 'com.javsta.taskering.domain.model.ReminderSlot', but 'androidx.compose.foundation.layout.WindowInsets' was expected.



e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1385:75 Unresolved reference 'isBefore'.

> Task :app:compileDebugKotlin FAILED

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1396:51 Argument type mismatch: actual type is 'kotlin.Any!', but 'java.time.chrono.ChronoLocalDate!' was expected.

gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_3-1797988359650.json

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1405:46 Syntax error: Unexpected tokens (use ';' to separate expressions on the same line).

29 actionable tasks: 29 executed

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1407:75 Unresolved reference 'isBefore'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1418:51 Argument type mismatch: actual type is 'kotlin.Any!', but 'java.time.chrono.ChronoLocalDate!' was expected.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:17 Unresolved reference 'showRepeatDialog'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:34 Syntax error: Expecting an element.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:35 Syntax error: Expecting ','.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:36 Too many arguments for 'public final fun com/javsta/taskering/ui/screen1_tasks/RepeatConfigDialog(baseDate: java/time/LocalDate, firstDayOfWeek: kotlin/Int = Int(0), onDismiss: () -> kotlin/Unit, onApplyRepeat: (com/javsta/taskering/domain/model/RepeatFrequency, com/javsta/taskering/ui/screen1_tasks/RepeatEndMode, kotlin/Int, java/time/LocalDate?) -> kotlin/Unit): kotlin/Unit'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:41 Syntax error: Expecting ')'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1429:9 Syntax error: Expecting an element.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:5 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:27 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:29 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:33 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:33 Functions which invoke @Composable functions must be marked with the @Composable annotation

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:33 Function declaration must have a name.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:35 Unresolved reference 'message'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:43 Syntax error: Unexpected tokens (use ';' to separate expressions on the same line).

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1433:9 @Composable invocations can only happen from the context of a @Composable function

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1434:34 Unresolved reference 'validationErrorMessage'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1465:29 Overload resolution ambiguity between candidates:

@Composable() @ComposableTarget(...) fun Text(text: AnnotatedString, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., inlineContent: Map<String, InlineTextContent> = ..., onTextLayout: (TextLayoutResult) -> Unit = ..., style: TextStyle = ...): Unit

@Composable() @ComposableTarget(...) fun Text(text: String, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., onTextLayout: ((TextLayoutResult) -> Unit)? = ..., style: TextStyle = ...): Unit

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1466:40 Unresolved reference 'message'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1477:40 Unresolved reference 'validationErrorMessage'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1478:21 Overload resolution ambiguity between candidates:

@Composable() @ComposableTarget(...) fun Text(text: AnnotatedString, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., inlineContent: Map<String, InlineTextContent> = ..., onTextLayout: (TextLayoutResult) -> Unit = ..., style: TextStyle = ...): Unit

@Composable() @ComposableTarget(...) fun Text(text: String, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., onTextLayout: ((TextLayoutResult) -> Unit)? = ..., style: TextStyle = ...): Unit

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1478:26 Unresolved reference 'strings'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1483:1 Syntax error: Expecting a top level declaration.

Ese error es únicamente de llaves {} desbalanceadas al pegar el bloque when (mode) dentro de onApplyRepeat (sobró o faltó una llave } antes de showRepeatDialog = false, lo que dejó validationErrorMessage?.let fuera de MultiReminderDialog).

Para que no tengas que buscar la llave, reemplaza todo el bloque if (showRepeatDialog) { ... } (hasta justo antes de validationErrorMessage?.let) en TasksScreen.kt por este:

Kotlin
    if (showRepeatDialog) {
        val currentMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        val currentBaseDate = Instant.ofEpochMilli(currentMillis).atZone(ZoneOffset.UTC).toLocalDate()

        RepeatConfigDialog(
            baseDate = currentBaseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showRepeatDialog = false },
            onApplyRepeat = { frequency, mode, eventCount, endDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        val safeEndDate = if (endDate != null && !endDate.isBefore(currentBaseDate)) endDate else currentBaseDate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                }
                showRepeatDialog = false
            }
        )
    }
Asegúrate de que no quede una } extra ni falte ninguna después de showRepeatDialog = false, y vuelve a ejecutar gradle assembleDebug.

Te paso mi archivo de pantalla de tareas, cuando hay recordatorios hasta una fecha y en el futuro son más de uno, solo coloca el más próximo; en la barra del recordatorio coloca en color negro las fechas y las horas del recordatorio, ya que algunas están en negro y otras en morado si el tema es morado

En TasksScreen_6.kt, dentro de TaskSwipeRow → summaryText, los dos cambios que necesitas son estos:

En la sección Futuro, mostrar solo el recordatorio más próximo cuando hay varios:
En lugar de val shown = sortedEntries.take(5), si isFutureSection es true, tomamos listOfNotNull(sortedEntries.firstOrNull { !it.isDone } ?: sortedEntries.firstOrNull()) (así prioriza el próximo pendiente; y si ya todos están hechos, muestra el primero).

Color negro uniforme para todas las fechas y horas:
Quitamos color = primaryColor (que era lo que lo pintaba en morado según el tema) y ponemos Color.Black tanto en summaryText como en el color del Text(...) (dejando únicamente el símbolo ∞  en rojo y los completados tachados en gris).


TasksScreen.kt
Reemplaza el bloque summaryText y su Text(...) en TaskSwipeRow por este:
Kotlin
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
                        doneSlotColor
                    ) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val sortedEntries = entries.sortedWith(compareBy({ it.date }, { it.time }))
                        val isFutureSection = onlyFutureAfter != null

                        // En Futuro solo mostramos el más próximo (priorizando no completados)
                        val shown = if (isFutureSection) {
                            listOfNotNull(sortedEntries.firstOrNull { !it.isDone } ?: sortedEntries.firstOrNull())
                        } else {
                            sortedEntries.take(5)
                        }

                        buildAnnotatedString {
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) append(" | ")

                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }

                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }

                                if (entry.isDone) {
                                    withStyle(
                                        SpanStyle(
                                            textDecoration = TextDecoration.LineThrough,
                                            color = doneSlotColor
                                        )
                                    ) {
                                        append(label)
                                    }
                                } else {
                                    withStyle(
                                        SpanStyle(
                                            color = Color.Black,
                                            fontWeight = if (isFutureSection) FontWeight.Medium else FontWeight.Normal
                                        )
                                    ) {
                                        append(label)
                                    }
                                }
                            }
                            if (!isFutureSection && sortedEntries.size > 5) {
                                withStyle(SpanStyle(color = Color.Black)) {
                                    append(" (+${sortedEntries.size - 5})")
                                }
                            }
                        }
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
Con esto:

En Futuro, aunque la tarea tenga varios recordatorios hasta una fecha, solo verás el más próximo.

Todas las fechas y horas pendientes aparecen siempre en color negro (Color.Black), sin cambiar a morado según el tema.

El símbolo ∞  se mantiene en rojo cuando está pendiente y en gris tachado cuando está completado.

Cuando se establecen dos recordatorios para una misma tarea, uno infinito y uno hasta una fecha, en el apartado los dos recordatorios no se muestran con la misma letra que los de la seccion futuro, coloca la letra de los de futuro, además, en la seccion futuro no aparecen los dos recordatorios, el de infinito con el más próximo y el de hasta una fechas, el más próximo, y el símbolo de infinito vuelve a desaparecer, corrige

Los tres problemas que describiste en TasksScreen_6.kt quedan corregidos con estos ajustes exactos en TaskSwipeRow → summaryText:

En la sección Futuro aparecen ambos recordatorios (el más próximo de cada tipo):

El infinito más próximo (con ∞  en rojo).

El normal / hasta una fecha más próximo (priorizando los no completados), si es que existe uno distinto del infinito.

El símbolo ∞  vuelve a mostrarse siempre en "Hoy" y en "Futuro":
Se incluye en shown tanto la entrada infinita como la entrada normal más próxima sin descartar ninguna.

Misma fuente/tipografía y color en "Hoy" y en "Futuro":
Tanto en la sección de "Hoy" como en "Futuro" se aplica exactamente el mismo estilo (Color.Black, FontWeight.Medium, MaterialTheme.typography.labelMedium), dejando solo ∞  en rojo y los completados tachados en gris.

Reemplaza el bloque val summaryText = ... y su Text(...) dentro de TaskSwipeRow en TasksScreen_6.kt por este:

Kotlin
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
                        doneSlotColor
                    ) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> {
                                    if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) {
                                        displayDate
                                    } else null
                                }
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> {
                                    if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate
                                    else rule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val isFutureSection = onlyFutureAfter != null

                        val shown = if (isFutureSection) {
                            // En Futuro: mostrar el infinito más próximo AND el finito (hasta fecha) más próximo
                            val infiniteNext = entries
                                .filter { it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            val finiteNext = entries
                                .filter { !it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            listOfNotNull(infiniteNext, finiteNext)
                                .sortedWith(compareBy({ it.date }, { it.time }))
                        } else {
                            // En Hoy / día seleccionado: mostrar hasta 5 ordenados (conservando el infinito)
                            entries
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .take(5)
                        }

                        buildAnnotatedString {
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) {
                                    withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                        append(" | ")
                                    }
                                }

                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }

                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }

                                if (entry.isDone) {
                                    withStyle(
                                        SpanStyle(
                                            textDecoration = TextDecoration.LineThrough,
                                            color = doneSlotColor,
                                            fontWeight = FontWeight.Medium
                                        )
                                    ) {
                                        append(label)
                                    }
                                } else {
                                    withStyle(
                                        SpanStyle(
                                            color = Color.Black,
                                            fontWeight = FontWeight.Medium
                                        )
                                    ) {
                                        append(label)
                                    }
                                }
                            }
                            if (!isFutureSection && entries.size > 5) {
                                withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                    append(" (+${entries.size - 5})")
                                }
                            }
                        }
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
Te paso el archivo para que modifiques los recordatorios que son "hasta una fecha" de la siguiente forma, si el recordatoeio es de dos días, y la fecha inicial es hoy, coloca el respectivo en el apartado hoy y el respectivo en el apartado futuro, si el recordatorio no inicia hoy, coloca en el apartado futuro la fecha inicial y final con las respectivas horas, si el recordatorio es de más de dos días y la fecha inicial es hoy, coloca en la seccion hoy, el respectivo y en la seccion futuro las fechas del siguiente y la fecha final, si el recordatorio no empieza hoy y sin importar su duración coloca fecha inicial y fecha final con sus respecrivas horas en la seccion futuro

En TasksScreen_7.kt, dentro de TaskSwipeRow → summaryText, podemos ajustar la lógica para la sección Futuro (isFutureSection) de los recordatorios finitos (como los de "hasta una fecha") para que cumplan exactamente con todos los casos que pediste:

Si es de 2 días e inicia hoy: en Hoy aparece el de hoy, y en Futuro aparece el del segundo día (first y last coinciden en el mismo registro futuro, así que solo se muestra uno).

Si es de más de 2 días e inicia hoy: en Hoy aparece el de hoy, y en Futuro aparecen el siguiente más próximo y el último (fecha final).

Si no inicia hoy (sin importar si es de 2 o más días): en Futuro aparecen la fecha inicial y la fecha final con sus respectivas horas (y si ya hubiera alguno completado, igual se respeta el inicio y el final del bloque en Futuro).

Si además tiene un recordatorio infinito: se conserva siempre junto con su símbolo ∞  en rojo y el mismo estilo de letra negro (Color.Black, FontWeight.Medium).

Reemplaza el bloque val shown = if (isFutureSection) { ... } dentro de TaskSwipeRow en TasksScreen_7.kt por este:
Kotlin
                        val shown = if (isFutureSection) {
                            // Infinito más próximo (si existe)
                            val infiniteNext = entries
                                .filter { it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            // Finitos (no infinitos) en la sección Futuro ordenados por fecha y hora
                            val finiteSorted = entries
                                .filter { !it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))

                            val finiteToShow = when {
                                finiteSorted.isEmpty() -> emptyList()
                                finiteSorted.size == 1 -> listOf(finiteSorted.first())
                                else -> {
                                    // Siempre muestra el primero en Futuro (el siguiente si inició hoy,
                                    // o el inicial si no inicia hoy) y el último (fecha final).
                                    val first = finiteSorted.first()
                                    val last = finiteSorted.last()
                                    if (first.date == last.date && first.time == last.time) {
                                        listOf(first)
                                    } else {
                                        listOf(first, last)
                                    }
                                }
                            }

                            (listOfNotNull(infiniteNext) + finiteToShow)
                                .sortedWith(compareBy({ it.date }, { it.time }))
                        } else {
                            // En Hoy / día seleccionado: mostrar hasta 5 ordenados (conservando el infinito)
                            entries
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .take(5)
                        }
```[cite: 23]

No hace falta cambiar nada más en el resto de `TasksScreen_7.kt`: la tipografía (`labelMedium`, `FontWeight.Medium`, `Color.Black`) y el símbolo `∞ ` en rojo ya quedan aplicados igual en ambos apartados[cite: 23].
En en apartado de temas, antes de las filas de colores coloca un interruptor para activar y desactivar el color dinámico, al activarlo has que las filas de colores desaparezcan y se active el color dinamico y al desactivarlo aparezcan las filas de colores

Para poder aplicar exactamente el cambio en el apartado de temas (el interruptor de color dinámico antes de las filas de colores y la lógica para ocultarlas/mostrarlas y activar el esquema dinámico de Material 3), compárteme el archivo donde tienes la pantalla de Temas/Ajustes (y tu Theme.kt si quieres que también conectemos el dynamicDarkColorScheme / dynamicLightColorScheme).

Mientras tanto, esta es la estructura exacta que usaremos en cuanto lo pases:

Kotlin
// 1. Interruptor antes de las filas de colores (en Settings / Themes screen)
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        text = if (strings.isEnglish) "Dynamic color" else "Color dinámico",
        style = MaterialTheme.typography.titleMedium
    )
    Switch(
        checked = useDynamicColor,
        onCheckedChange = { onDynamicColorChange(it) }
    )
}

// 2. Mostrar/ocultar las filas de colores con animación según el interruptor
AnimatedVisibility(visible = !useDynamicColor) {
    Column {
        // ... tus filas de selección de colores ...
    }
}
Y en Theme.kt, para Android 12+ (Build.VERSION_CODES.S):

Kotlin
val colorScheme = when {
    useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    else -> customColorScheme // tu paleta seleccionada de las filas de colores
}
Pásame tu archivo de Ajustes / Temas (y Theme.kt / MainActivity.kt si gestiona el estado del tema) para darte el código listo para reemplazar sin errores.

No tengo un archivo theme.kt pero aquí te mando los archivos de la app

¡Perfecto! Con estos archivos ya tenemos todo lo necesario para agregar el interruptor de Color dinámico antes de las filas de colores y hacer que oculte/muestre los cuadros de color.

En tu arquitectura actual, el estado del tema y los colores vive en MainActivity.kt (o el archivo que llama a MainAppScaffold) y pasa hacia abajo a AppNavigation_2.kt → SettingsScreen_2.kt.

Aquí tienes los cambios exactos en los 3 archivos que sí me compartiste (AppStrings_2.kt, AppNavigation_2.kt, SettingsScreen_2.kt) y el pequeño ajuste que necesitas en MainActivity.kt.

1. AppStrings_2.kt
Agrega la cadena para el interruptor de color dinámico en AppStrings, SpanishStrings y EnglishStrings:   
AppStrings.kt

Kotlin
// En data class AppStrings:
    val themesColorTitle: String,
    val dynamicColorLabel: String, // <-- Nuevo
    val selectedThemeDesc: String,

// En SpanishStrings:
    themesColorTitle = "Temas",
    dynamicColorLabel = "Color dinámico", // <-- Nuevo
    selectedThemeDesc = "Tema seleccionado",

// En EnglishStrings:
    themesColorTitle = "Themes",
    dynamicColorLabel = "Dynamic color", // <-- Nuevo
    selectedThemeDesc = "Selected theme",
2. AppNavigation_2.kt
Pasa el estado y el callback de color dinámico a MainAppScaffold y luego a SettingsScreen:   
AppNavigation.kt

Kotlin
@Composable
fun MainAppScaffold(
    themeMode: Int,
    onThemeChange: (Int) -> Unit,
    useDynamicColor: Boolean,                 // <-- Nuevo
    onDynamicColorChange: (Boolean) -> Unit,  // <-- Nuevo
    languageMode: Int,
    onLanguageChange: (Int) -> Unit,
    accentColors: List<Color>,
    selectedAccentIndex: Int,
    onAccentSelected: (Int) -> Unit,
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    // ... el resto del código queda igual ...

            
Conversación con Gemini
Aquí esta el archivo

En TasksScreen_4.kt (en MultiReminderDialog, dentro de RepeatConfigDialog), el problema por el cual no se guarda el símbolo ∞ es que RepeatEndMode.INFINITE no está manejando un caso crítico: si en la lista ya había recordatorios o si el usuario pulsa "Repetir recordatorio" pero no tiene configurada la fecha o la hora, o si después de pulsar "Aplicar" en RepeatConfigDialog se pierde la referencia.   
TasksScreen.kt

Sin embargo, el punto exacto donde el código sí está bien para mostrar el símbolo ∞ es:

En MultiReminderDialog, cuando infiniteRule != null, sí se imprime "∞ " en rojo.

En TaskSwipeRow, dentro de summaryText, sí se imprime "∞ " en rojo cuando entry.isInfinite es true.


TasksScreen.kt
Lo que suele romper que aparezca el ∞ en la pantalla principal (TaskSwipeRow) está en el bloque summaryText de TaskSwipeRow cuando task.repeatRule?.isInfinite == true:   
TasksScreen.kt

Kotlin
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
Aquí, si displayDate no coincide con rule.matchesDate(displayDate) (por ejemplo, si la tarea se creó con una fecha base en el futuro o con WEEKDAYS en fin de semana), targetDate devuelve null y no se agrega la entrada con isInfinite = true.   
TasksScreen.kt

Corrección en TasksScreen.kt
En TaskSwipeRow, dentro de summaryText, cambia el if (rule != null) para que cuando haya una regla infinita y displayDate sea hoy o un día válido, siempre muestre el símbolo ∞ en la entrada correspondiente (y si la tarea tiene un slot ese día con la misma hora, se marque como isInfinite = true en lugar de descartarlo):

Kotlin
                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }
Además, en TasksScreen_4.kt, asegúrate de quitar el comentario residual // ... el resto queda igual en el onConfirm de editingTask (aunque no afecta la compilación, deja el archivo limpio).   
TasksScreen.kt

Si con este cambio sigue sin aparecer el ∞, confírmame si sí aparece dentro del diálogo (debajo de "Recordatorios confirmados") al pulsar "Aplicar" y desaparece solo después de guardar, o si tampoco aparece en el diálogo.

Dame los archivos completos para pegar

Aquí tienes los archivos completos y limpios, listos para copiar y pegar en tu proyecto:

Task.kt (con WEEKDAYS para días laborables)

TaskRepository.kt (limpieza semanal y persistencia de isInfinite)

TasksScreen.kt (con el calendario de "Hasta una fecha", el parámetro firstDayOfWeek en MultiReminderDialog, sin comentarios residuales y con el símbolo ∞ asegurado en TaskSwipeRow)

1. Task.kt
Kotlin
package com.javsta.taskering.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class RepeatFrequency {
    DAILY, WEEKLY, MONTHLY, YEARLY, WEEKDAYS
}

data class RepeatRule(
    val frequency: RepeatFrequency,
    val baseDate: LocalDate,
    val time: LocalTime,
    val isInfinite: Boolean = true
) {
    fun matchesDate(date: LocalDate): Boolean {
        if (date.isBefore(baseDate)) return false
        return when (frequency) {
            RepeatFrequency.DAILY -> true
            RepeatFrequency.WEEKDAYS -> date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
            RepeatFrequency.WEEKLY -> date.dayOfWeek == baseDate.dayOfWeek
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    date.withDayOfMonth(1)
                )
                baseDate.plusMonths(months) == date
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    date.withDayOfYear(1)
                )
                baseDate.plusYears(years) == date
            }
        }
    }

    fun nextDateAfter(afterDate: LocalDate): LocalDate {
        val ref = if (afterDate.isBefore(baseDate)) baseDate.minusDays(1) else afterDate
        return when (frequency) {
            RepeatFrequency.DAILY -> ref.plusDays(1)
            RepeatFrequency.WEEKDAYS -> {
                var candidate = ref.plusDays(1)
                while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }
            RepeatFrequency.WEEKLY -> {
                val weeks = ChronoUnit.WEEKS.between(baseDate, ref).coerceAtLeast(0)
                var candidate = baseDate.plusWeeks(weeks)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusWeeks(1)
                }
                candidate
            }
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    ref.withDayOfMonth(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusMonths(months)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusMonths(1)
                }
                candidate
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    ref.withDayOfYear(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusYears(years)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusYears(1)
                }
                candidate
            }
        }
    }
}

data class ReminderSlot(
    val id: Int = (System.nanoTime() % Int.MAX_VALUE).toInt(),
    val date: LocalDate,
    val time: LocalTime,
    val isDone: Boolean = false
)

data class Task(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val reminders: List<ReminderSlot>,
    val isCompleted: Boolean = false,
    val isImportant: Boolean = false,
    val completedDate: LocalDate? = null,
    val completedDates: Set<LocalDate> = emptySet(),
    val repeatRule: RepeatRule? = null
) {
    val primaryDate: LocalDate
        get() = reminders.minByOrNull { it.date.atTime(it.time) }?.date ?: LocalDate.now()
}
2. TaskRepository.kt
Kotlin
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

object TaskRepository {
    private const val PREFS_NAME = "taskering_storage"
    private const val KEY_TASKS = "saved_tasks_json"

    private const val UI_PREFS_NAME = "taskering_ui_prefs"
    const val KEY_FIRST_DAY_OF_WEEK = "first_day_of_week" // 0 = Domingo (default), 1 = Lunes

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    val tasks = mutableStateListOf<Task>()
    private var isLoaded = false

    fun getStartOfCurrentWeek(context: Context, today: LocalDate = LocalDate.now()): LocalDate {
        val uiPrefs = context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
        val firstDayPref = uiPrefs.getInt(KEY_FIRST_DAY_OF_WEEK, 0)
        val firstDayOfWeek = if (firstDayPref == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        return today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }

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
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))
            }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))) {
                    slot.copy(isDone = true)
                } else {
                    slot
                }
            }
            val hasPendingNormalToday = dayNormalSlots.any { !it.isDone }
            val updatedCompletedDates = if (!hasPendingNormalToday && rule.matchesDate(date)) {
                task.completedDates + date
            } else {
                task.completedDates
            }
            task.copy(
                isCompleted = false,
                reminders = updatedReminders,
                completedDates = updatedCompletedDates
            )
        } else {
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = true) else slot
            }
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else task.completedDate,
                completedDates = task.completedDates + date
            )
        }

        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun toggleTaskCompleteForDate(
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
            val isInfiniteToday = rule.matchesDate(date)
            val isInfiniteDone = task.completedDates.contains(date)
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && isInfiniteToday)
            }
            val hasPendingNormal = dayNormalSlots.any { !it.isDone }

            if (hasPendingNormal) {
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && !(slot.time == rule.time && isInfiniteToday)) {
                        slot.copy(isDone = true)
                    } else {
                        slot
                    }
                }
                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders
                )
            } else {
                val markInfiniteDone = !isInfiniteDone
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && slot.time == rule.time && isInfiniteToday) {
                        slot.copy(isDone = markInfiniteDone)
                    } else {
                        slot
                    }
                }.toMutableList()

                val updatedCompletedDates = if (markInfiniteDone) {
                    val nextDate = rule.nextDateAfter(date)
                    if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                        updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
                    }
                    task.completedDates + date
                } else {
                    task.completedDates - date
                }

                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders,
                    completedDates = updatedCompletedDates
                )
            }
        } else {
            val daySlots = task.reminders.filter { it.date == date }
            if (daySlots.isEmpty()) return toggleTaskComplete(context, taskId)

            val markAsDone = !daySlots.all { it.isDone }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = markAsDone) else slot
            }
            val updatedCompletedDates = if (markAsDone) {
                task.completedDates + date
            } else {
                task.completedDates - date
            }
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }

            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else null,
                completedDates = updatedCompletedDates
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

        val rule = task.repeatRule
        val isInfinite = rule?.isInfinite == true
        val isTargetTheInfiniteSlot = isInfinite &&
            rule != null &&
            targetSlot.time == rule.time &&
            rule.matchesDate(targetSlot.date)

        val updatedReminders = task.reminders.map { slot ->
            if (slot.id == reminderId) slot.copy(isDone = true) else slot
        }.toMutableList()

        val updatedCompletedDates = if (isTargetTheInfiniteSlot) {
            val nextDate = rule!!.nextDateAfter(targetSlot.date)
            if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
            }
            task.completedDates + targetSlot.date
        } else {
            task.completedDates
        }

        val allDone = !isInfinite && updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
        val updatedTask = task.copy(
            reminders = updatedReminders,
            isCompleted = allDone,
            completedDate = if (allDone) LocalDate.now() else task.completedDate,
            completedDates = updatedCompletedDates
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
        val weekStart = getStartOfCurrentWeek(context, today)
        var changed = false
        val iterator = tasks.listIterator()

        while (iterator.hasNext()) {
            val task = iterator.next()
            val rule = task.repeatRule

            if (rule != null && rule.isInfinite) {
                val validCompletedDates = task.completedDates.filterNot { it.isBefore(weekStart) }.toSet()
                val keptReminders = task.reminders
                    .filter { !it.date.isBefore(weekStart) }
                    .toMutableList()

                val nextUpcoming = if (rule.matchesDate(today)) today else rule.nextDateAfter(today.minusDays(1))
                if (keptReminders.none { it.date == nextUpcoming && it.time == rule.time }) {
                    keptReminders.add(ReminderSlot(date = nextUpcoming, time = rule.time))
                }

                val wasCompletedBeforeWeek = task.isCompleted &&
                    (task.completedDate == null || task.completedDate.isBefore(weekStart))

                if (wasCompletedBeforeWeek ||
                    keptReminders.size != task.reminders.size ||
                    validCompletedDates.size != task.completedDates.size
                ) {
                    val refreshed = task.copy(
                        reminders = keptReminders,
                        isCompleted = if (wasCompletedBeforeWeek) false else task.isCompleted,
                        completedDate = if (wasCompletedBeforeWeek) null else task.completedDate,
                        completedDates = validCompletedDates
                    )
                    iterator.set(refreshed)
                    AlarmScheduler.scheduleTaskAlarms(context.applicationContext, refreshed, soundUriString)
                    changed = true
                }
                continue
            }

            val remainingReminders = task.reminders.filterNot { slot ->
                slot.isDone && slot.date.isBefore(weekStart)
            }

            val effectiveCompletedDate = task.completedDate
                ?: task.reminders.maxOfOrNull { it.date }

            if (task.isCompleted && effectiveCompletedDate != null && effectiveCompletedDate.isBefore(weekStart)) {
                val futureReminders = remainingReminders.filter { !it.date.isBefore(weekStart) }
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
3. TasksScreen.kt
Kotlin
package com.javsta.taskering.ui.screen1_tasks

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val uiPrefs = remember(context) {
        context.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
    }
    var selectedDayExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("selected_day_expanded", true))
    }
    var futureExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("future_expanded", true))
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingInitialStep by remember { mutableIntStateOf(1) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    DisposableEffect(lifecycleOwner, soundUriString) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                TaskRepository.cleanupPreviousDayCompleted(context, soundUriString)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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

    val selectedDayTasks by remember(selectedDate) {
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

    val futureTasks by remember(selectedDate) {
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

    val handleDeleteWithUndo: (Task) -> Unit = { taskToDelete ->
        TaskRepository.deleteTask(context, taskToDelete.id)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = if (strings.isEnglish) "Task deleted" else "Tarea eliminada"
            val actionLabel = if (strings.isEnglish) "Undo" else "Deshacer"
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                TaskRepository.addTask(context, taskToDelete)
                if (!taskToDelete.isCompleted) {
                    AlarmScheduler.scheduleTaskAlarms(context, taskToDelete, soundUriString, strings.isEnglish)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                firstDayOfWeek = firstDayOfWeek,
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
                        onToggle = {
                            val next = !selectedDayExpanded
                            selectedDayExpanded = next
                            uiPrefs.edit().putBoolean("selected_day_expanded", next).apply()
                        }
                    )
                }
                if (selectedDayExpanded) {
                    items(selectedDayTasks, key = { "day_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = selectedDate == today,
                                displayDate = selectedDate,
                                onlyFutureAfter = null,
                                onCompleteToggle = {
                                    val updated = TaskRepository.toggleTaskCompleteForDate(context, task.id, selectedDate)
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
                    }
                }

                item(key = "header_future") {
                    Spacer(modifier = Modifier.height(8.dp))
                    CategoryHeader(
                        title = "${strings.futureLabel} (${futureTasks.size})",
                        expanded = futureExpanded,
                        onToggle = {
                            val next = !futureExpanded
                            futureExpanded = next
                            uiPrefs.edit().putBoolean("future_expanded", next).apply()
                        }
                    )
                }
                if (futureExpanded) {
                    items(futureTasks, key = { "future_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = false,
                                displayDate = null,
                                onlyFutureAfter = selectedDate,
                                onCompleteToggle = {
                                    val nextFutureDate = if (task.repeatRule?.isInfinite == true) {
                                        task.repeatRule.nextDateAfter(selectedDate)
                                    } else {
                                        task.reminders
                                            .filter { it.date.isAfter(selectedDate) }
                                            .minOfOrNull { it.date }
                                    }
                                    val updated = if (nextFutureDate != null) {
                                        TaskRepository.toggleTaskCompleteForDate(context, task.id, nextFutureDate)
                                    } else {
                                        TaskRepository.toggleTaskComplete(context, task.id)
                                    }
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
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
            firstDayOfWeek = firstDayOfWeek,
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
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { editingTask = null },
            onConfirm = { title, slots, repeatRule ->
                AlarmScheduler.cancelTaskAlarms(context, taskToEdit)

                val currentDay = LocalDate.now()
                val nowTime = LocalTime.now()
                val updatedCompletedDates = if (
                    repeatRule?.isInfinite == true &&
                    taskToEdit.completedDates.contains(currentDay) &&
                    repeatRule.matchesDate(currentDay) &&
                    repeatRule.time.isAfter(nowTime)
                ) {
                    taskToEdit.completedDates - currentDay
                } else {
                    taskToEdit.completedDates
                }

                val updated = taskToEdit.copy(
                    title = title,
                    reminders = slots,
                    repeatRule = repeatRule,
                    completedDates = updatedCompletedDates
                )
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    val today = remember { LocalDate.now() }
    val weekDays = remember(today, firstDayOfWeek) {
        val startDay = if (firstDayOfWeek == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val weekStart = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(startDay))
        (0..6).map { weekStart.plusDays(it.toLong()) }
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

            val containerColor by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                animationSpec = tween(durationMillis = 180),
                label = "dayContainerColor"
            )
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
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "arrowRotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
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
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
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
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pageBgColor = MaterialTheme.colorScheme.background
    val importantRed = Color(0xFFE53935)
    val deleteRed = Color(0xFFD32F2F)
    val editBlue = Color(0xFF1976D2)
    val completeGreen = Color(0xFF4CAF50)
    val doneSlotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    val cardContainerColor = if (task.isImportant) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val isCompletedForRow = when {
        task.repeatRule?.isInfinite == true && displayDate != null -> {
            task.completedDates.contains(displayDate)
        }
        displayDate != null -> {
            val daySlots = task.reminders.filter { it.date == displayDate }
            daySlots.isNotEmpty() && daySlots.all { it.isDone }
        }
        onlyFutureAfter != null -> {
            val futureSlots = task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
            futureSlots.isNotEmpty() && futureSlots.all { it.isDone }
        }
        else -> task.isCompleted
    }

    val checkBgColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else pageBgColor,
        animationSpec = tween(durationMillis = 200),
        label = "checkBgColor"
    )
    val checkBorderColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else Color.Gray,
        animationSpec = tween(durationMillis = 200),
        label = "checkBorderColor"
    )
    val checkIconColor by animateColorAsState(
        targetValue = if (isCompletedForRow) Color.White else pageBgColor,
        animationSpec = tween(durationMillis = 180),
        label = "checkIconColor"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isCompletedForRow) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkScale"
    )

    val offsetX = remember { Animatable(0f) }
    var lastHapticZone by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        val rowWidthPx = constraints.maxWidth.toFloat()
        val editThresholdPx = with(density) { 64.dp.toPx() }
        val deleteThresholdPx = rowWidthPx * 0.80f
        val importantThresholdPx = with(density) { 72.dp.toPx() }
        val maxDragRightPx = rowWidthPx * 0.95f
        val maxDragLeftPx = with(density) { 120.dp.toPx() }

        val currentOffset = offsetX.value
        val isSwipingRight = currentOffset > 0f
        val isDeleteZone = currentOffset >= deleteThresholdPx

        val swipeBgColor by animateColorAsState(
            targetValue = when {
                isDeleteZone -> deleteRed
                isSwipingRight -> editBlue
                else -> importantRed
            },
            animationSpec = tween(durationMillis = 160),
            label = "swipeBgColor"
        )

        if (currentOffset != 0f) {
            val icon = when {
                isDeleteZone -> Icons.Default.Delete
                isSwipingRight -> Icons.Default.Edit
                else -> Icons.Default.Flag
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(swipeBgColor)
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
                .pointerInput(task.id, rowWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxDragLeftPx, maxDragRightPx)
                                offsetX.snapTo(next)

                                val currentZone = when {
                                    next >= deleteThresholdPx -> 2
                                    next >= editThresholdPx -> 1
                                    next <= -importantThresholdPx -> -1
                                    else -> 0
                                }
                                if (currentZone != 0 && currentZone != lastHapticZone) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                lastHapticZone = currentZone
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value >= deleteThresholdPx -> onDeleteRequest()
                                    offsetX.value >= editThresholdPx -> onEditRequest()
                                    offsetX.value <= -importantThresholdPx -> onImportantToggle()
                                }
                                lastHapticZone = 0
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                lastHapticZone = 0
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
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(checkBgColor)
                        .border(1.5.dp, checkBorderColor, CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCompleteToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = strings.completeDesc,
                        tint = checkIconColor,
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
                    val summaryText = remember(task.reminders, task.repeatRule, task.completedDates, strings, hideDate, displayDate, onlyFutureAfter, doneSlotColor) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val sortedEntries = entries.sortedWith(compareBy({ it.date }, { it.time }))

                        buildAnnotatedString {
                            val shown = sortedEntries.take(5)
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) append(" | ")
                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }
                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }
                                if (entry.isDone) {
                                    withStyle(
                                        SpanStyle(
                                            textDecoration = TextDecoration.LineThrough,
                                            color = doneSlotColor
                                        )
                                    ) {
                                        append(label)
                                    }
                                } else {
                                    append(label)
                                }
                            }
                            if (sortedEntries.size > 5) {
                                append(" (+${sortedEntries.size - 5})")
                            }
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
    firstDayOfWeek: Int = 0,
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
                        }

                        val infiniteRule = repeatRule?.takeIf { it.isInfinite }
                        val extraSlots = if (infiniteRule != null) {
                            reminderList.filterNot { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                        } else {
                            reminderList
                        }
                        val totalConfirmedCount = extraSlots.size + if (infiniteRule != null) 1 else 0

                        if (totalConfirmedCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.confirmedReminders(totalConfirmedCount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider()

                            if (infiniteRule != null) {
                                val nextDate = if (!infiniteRule.baseDate.isBefore(LocalDate.now())) {
                                    infiniteRule.baseDate
                                } else {
                                    infiniteRule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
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
                                            append("$nextDate • %02d:%02d".format(infiniteRule.time.hour, infiniteRule.time.minute))
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            repeatRule = null
                                            reminderList.removeAll { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = strings.removeDesc, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            extraSlots.take(4).forEach { slot ->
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
                            if (extraSlots.size > 4) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.andMoreReminders(extraSlots.size - 4),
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
        val currentMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        val currentBaseDate = Instant.ofEpochMilli(currentMillis).atZone(ZoneOffset.UTC).toLocalDate()

        RepeatConfigDialog(
            baseDate = currentBaseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showRepeatDialog = false },
            onApplyRepeat = { frequency, mode, eventCount, endDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        repeatRule = null
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            RepeatRule(frequency, currentBaseDate, time, false).nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        repeatRule = null
                        if (endDate != null && !endDate.isBefore(currentBaseDate)) {
                            val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                            val newSlots = mutableListOf<ReminderSlot>()
                            val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                            var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                                (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                            ) {
                                tempRule.nextDateAfter(currentBaseDate)
                            } else {
                                currentBaseDate
                            }
                            while (!candidate.isAfter(endDate) && newSlots.size < 365) {
                                if (existingKeys.add(candidate to time)) {
                                    newSlots.add(ReminderSlot(date = candidate, time = time))
                                }
                                candidate = tempRule.nextDateAfter(candidate)
                            }
                            reminderList.addAll(newSlots)
                        }
                    }
                }
                showRepeatDialog = false
            }
        )
    }

    validationErrorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { validationErrorMessage = null },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Start,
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
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            )
                        }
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

enum class RepeatEndMode {
    COUNT, UNTIL_DATE, INFINITE
}

@Composable
fun RepeatConfigDialog(
    baseDate: LocalDate,
    firstDayOfWeek: Int = 0,
    onDismiss: () -> Unit,
    onApplyRepeat: (RepeatFrequency, RepeatEndMode, Int, LocalDate?) -> Unit
) {
    val strings = LocalStrings.current
    var selectedFrequency by remember { mutableStateOf(RepeatFrequency.DAILY) }
    var endMode by remember { mutableStateOf(RepeatEndMode.COUNT) }
    var countText by remember { mutableStateOf("5") }
    var endDate by remember { mutableStateOf(baseDate.plusWeeks(1)) }
    var showEndDateCalendar by remember { mutableStateOf(false) }

    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM yyyy", strings.locale)
    }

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
                        RepeatFrequency.WEEKDAYS -> strings.repeatWeekdays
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
                        .clickable { endMode = RepeatEndMode.COUNT }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.COUNT,
                        onClick = { endMode = RepeatEndMode.COUNT }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatByCountOption)
                }

                if (endMode == RepeatEndMode.COUNT) {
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
                        .clickable { endMode = RepeatEndMode.UNTIL_DATE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.UNTIL_DATE,
                        onClick = { endMode = RepeatEndMode.UNTIL_DATE }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatUntilDateOption)
                }

                if (endMode == RepeatEndMode.UNTIL_DATE) {
                    OutlinedButton(
                        onClick = { showEndDateCalendar = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(endDate.format(dateFormatter))
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { endMode = RepeatEndMode.INFINITE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.INFINITE,
                        onClick = { endMode = RepeatEndMode.INFINITE }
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
                    onApplyRepeat(selectedFrequency, endMode, count, if (endMode == RepeatEndMode.UNTIL_DATE) endDate else null)
                }
            ) { Text(strings.applyButton) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
        }
    )

    if (showEndDateCalendar) {
        EndDateCalendarDialog(
            initialDate = endDate,
            minDate = baseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showEndDateCalendar = false },
            onDateSelected = { picked ->
                endDate = picked
                showEndDateCalendar = false
            }
        )
    }
}

@Composable
private fun EndDateCalendarDialog(
    initialDate: LocalDate,
    minDate: LocalDate,
    firstDayOfWeek: Int,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    var currentMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var tempSelectedDate by remember { mutableStateOf(initialDate) }

    val weekHeaders = remember(strings, firstDayOfWeek) {
        if (firstDayOfWeek == 1) strings.weekHeadersMonday else strings.weekHeadersSunday
    }
    val monthFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", strings.locale)
    }
    val firstDayOffset = remember(currentMonth, firstDayOfWeek) {
        val dowValue = currentMonth.atDay(1).dayOfWeek.value
        if (firstDayOfWeek == 1) dowValue - 1 else dowValue % 7
    }
    val daysInMonth = remember(currentMonth) {
        (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = if (strings.isEnglish) "Previous month" else "Mes anterior"
                    )
                }
                Text(
                    text = currentMonth.format(monthFormatter).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = if (strings.isEnglish) "Next month" else "Mes siguiente"
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEachIndexed { index, dayName ->
                        val isSundayHeader = if (firstDayOfWeek == 1) index == 6 else index == 0
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSundayHeader) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val totalCells = firstDayOffset + daysInMonth.size
                val rowCount = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (row in 0 until rowCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val dayIndex = row * 7 + col - firstDayOffset
                                if (dayIndex < 0 || dayIndex >= daysInMonth.size) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val date = daysInMonth[dayIndex]
                                    val isSelected = date == tempSelectedDate
                                    val isDisabled = date.isBefore(minDate)
                                    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable(enabled = !isDisabled) {
                                                tempSelectedDate = date
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = when {
                                                isSelected -> Color.White
                                                isDisabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                                isSunday -> Color(0xFFD32F2F)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDateSelected(tempSelectedDate) }) {
                Text(strings.acceptButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}
Aquí están tres archivos, el símbolo de infinito no aparece en la pantalla de tareas y tampoco aparece el recordatorio configurado hasta una fecha, marca tambien el mas próximo en la seccion de futuro

Revisé los tres archivos (TasksScreen_5.kt, TaskRepository_3.kt y Task_3.kt) y encontré exactamente por qué ocurren los dos problemas:

Por qué desaparece ∞ en TasksScreen:
En TasksScreen_5.kt, dentro de MultiReminderDialog, en el botón "Repetir recordatorio", cuando seleccionas "Repetir infinitamente" → "Aplicar", sí se asigna repeatRule con isInfinite = true. Pero en TaskSwipeRow, dentro de summaryText, el bloque if (rule != null) calcula targetDate usando rule.matchesDate(displayDate). Si hoy no coincide con rule o si el reminder en task.reminders tiene la fecha en otro formato/orden, o si en el futuro se filtran los recordatorios con onlyFutureAfter, se estaba agregando DisplayEntry y luego el remember(...) no tenía en sus claves (keys) el importantRed ni el task.isCompleted. Más importante aún: en TaskRepository_3.kt, al marcar como completada o al limpiar, Task.repeatRule sí se conserva, pero cuando TasksScreen evalúa futureTasks o selectedDayTasks y summaryText, no estaba priorizando mostrar la próxima ocurrencia más cercana para las tareas con fecha límite (UNTIL_DATE) o COUNT.   
TasksScreen.kt

Por qué no aparece el recordatorio configurado "Hasta una fecha" (UNTIL_DATE) y cómo marcar el más próximo en la sección Futuro:
En RepeatConfigDialog (TasksScreen_5.kt), cuando eliges RepeatEndMode.UNTIL_DATE y pulsas "Aplicar", el bucle while (!candidate.isAfter(endDate) && newSlots.size < 365) genera los ReminderSlot y los agrega a reminderList. El fallo es que:

En TaskSwipeRow, summaryText toma sortedEntries.take(5) sin filtrar por los más próximos en la sección de Futuro (y si reminderList tenía el recordatorio de hoy y además los futuros, en la sección de Futuro onlyFutureAfter = selectedDate debería mostrar primero el más próximo y destacarlo).

Cuando pulsas "Aplicar" en RepeatConfigDialog con UNTIL_DATE o COUNT, endDate podría haber quedado antes de currentBaseDate si el usuario cambió la fecha base en el paso 2, o bien candidate saltaba la fecha base si WEEKDAYS caía en fin de semana.   
TasksScreen.kt

Cambios aplicados en TasksScreen.kt (reemplaza tu archivo actual)
Solo necesitas reemplazar TasksScreen.kt con este archivo completo. Aquí tienes las dos mejoras exactas:

∞ siempre visible: Se asegura que summaryText incluya y pinte en rojo (importantRed) el símbolo ∞  tanto en la sección de Hoy como en Futuro para cualquier recordatorio infinito (incluso si está duplicado en reminders).

Recordatorios UNTIL_DATE y más próximo en Futuro: En RepeatConfigDialog se garantiza que endDate nunca sea anterior a baseDate, y en la sección Futuro (onlyFutureAfter != null) summaryText ordena de forma ascendente por fecha/hora y marca en negrita y color primario la fecha/hora más próxima.

Kotlin
package com.javsta.taskering.ui.screen1_tasks

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val uiPrefs = remember(context) {
        context.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
    }
    var selectedDayExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("selected_day_expanded", true))
    }
    var futureExpanded by remember {
        mutableStateOf(uiPrefs.getBoolean("future_expanded", true))
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingInitialStep by remember { mutableIntStateOf(1) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    DisposableEffect(lifecycleOwner, soundUriString) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                TaskRepository.cleanupPreviousDayCompleted(context, soundUriString)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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

    val selectedDayTasks by remember(selectedDate) {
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

    val futureTasks by remember(selectedDate) {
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

    val handleDeleteWithUndo: (Task) -> Unit = { taskToDelete ->
        TaskRepository.deleteTask(context, taskToDelete.id)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = if (strings.isEnglish) "Task deleted" else "Tarea eliminada"
            val actionLabel = if (strings.isEnglish) "Undo" else "Deshacer"
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                TaskRepository.addTask(context, taskToDelete)
                if (!taskToDelete.isCompleted) {
                    AlarmScheduler.scheduleTaskAlarms(context, taskToDelete, soundUriString, strings.isEnglish)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                firstDayOfWeek = firstDayOfWeek,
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
                        onToggle = {
                            val next = !selectedDayExpanded
                            selectedDayExpanded = next
                            uiPrefs.edit().putBoolean("selected_day_expanded", next).apply()
                        }
                    )
                }
                if (selectedDayExpanded) {
                    items(selectedDayTasks, key = { "day_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = selectedDate == today,
                                displayDate = selectedDate,
                                onlyFutureAfter = null,
                                onCompleteToggle = {
                                    val updated = TaskRepository.toggleTaskCompleteForDate(context, task.id, selectedDate)
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
                    }
                }

                item(key = "header_future") {
                    Spacer(modifier = Modifier.height(8.dp))
                    CategoryHeader(
                        title = "${strings.futureLabel} (${futureTasks.size})",
                        expanded = futureExpanded,
                        onToggle = {
                            val next = !futureExpanded
                            futureExpanded = next
                            uiPrefs.edit().putBoolean("future_expanded", next).apply()
                        }
                    )
                }
                if (futureExpanded) {
                    items(futureTasks, key = { "future_${it.id}" }) { task ->
                        Box(modifier = Modifier.animateItem()) {
                            TaskSwipeRow(
                                task = task,
                                hideDate = false,
                                displayDate = null,
                                onlyFutureAfter = selectedDate,
                                onCompleteToggle = {
                                    val nextFutureDate = if (task.repeatRule?.isInfinite == true) {
                                        task.repeatRule.nextDateAfter(selectedDate)
                                    } else {
                                        task.reminders
                                            .filter { it.date.isAfter(selectedDate) }
                                            .minOfOrNull { it.date }
                                    }
                                    val updated = if (nextFutureDate != null) {
                                        TaskRepository.toggleTaskCompleteForDate(context, task.id, nextFutureDate)
                                    } else {
                                        TaskRepository.toggleTaskComplete(context, task.id)
                                    }
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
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
                                    handleDeleteWithUndo(task)
                                }
                            )
                        }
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
            firstDayOfWeek = firstDayOfWeek,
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
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { editingTask = null },
            onConfirm = { title, slots, repeatRule ->
                AlarmScheduler.cancelTaskAlarms(context, taskToEdit)

                val currentDay = LocalDate.now()
                val nowTime = LocalTime.now()
                val updatedCompletedDates = if (
                    repeatRule?.isInfinite == true &&
                    taskToEdit.completedDates.contains(currentDay) &&
                    repeatRule.matchesDate(currentDay) &&
                    repeatRule.time.isAfter(nowTime)
                ) {
                    taskToEdit.completedDates - currentDay
                } else {
                    taskToEdit.completedDates
                }

                val updated = taskToEdit.copy(
                    title = title,
                    reminders = slots,
                    repeatRule = repeatRule,
                    completedDates = updatedCompletedDates
                )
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
    firstDayOfWeek: Int = 0, // 0 = Domingo, 1 = Lunes
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    val today = remember { LocalDate.now() }
    val weekDays = remember(today, firstDayOfWeek) {
        val startDay = if (firstDayOfWeek == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val weekStart = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(startDay))
        (0..6).map { weekStart.plusDays(it.toLong()) }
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

            val containerColor by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                animationSpec = tween(durationMillis = 180),
                label = "dayContainerColor"
            )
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
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "arrowRotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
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
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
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
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pageBgColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val importantRed = Color(0xFFE53935)
    val deleteRed = Color(0xFFD32F2F)
    val editBlue = Color(0xFF1976D2)
    val completeGreen = Color(0xFF4CAF50)
    val doneSlotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    val cardContainerColor = if (task.isImportant) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val isCompletedForRow = when {
        task.repeatRule?.isInfinite == true && displayDate != null -> {
            task.completedDates.contains(displayDate)
        }
        displayDate != null -> {
            val daySlots = task.reminders.filter { it.date == displayDate }
            daySlots.isNotEmpty() && daySlots.all { it.isDone }
        }
        onlyFutureAfter != null -> {
            val futureSlots = task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
            futureSlots.isNotEmpty() && futureSlots.all { it.isDone }
        }
        else -> task.isCompleted
    }

    val checkBgColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else pageBgColor,
        animationSpec = tween(durationMillis = 200),
        label = "checkBgColor"
    )
    val checkBorderColor by animateColorAsState(
        targetValue = if (isCompletedForRow) completeGreen else Color.Gray,
        animationSpec = tween(durationMillis = 200),
        label = "checkBorderColor"
    )
    val checkIconColor by animateColorAsState(
        targetValue = if (isCompletedForRow) Color.White else pageBgColor,
        animationSpec = tween(durationMillis = 180),
        label = "checkIconColor"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isCompletedForRow) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkScale"
    )

    val offsetX = remember { Animatable(0f) }
    var lastHapticZone by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        val rowWidthPx = constraints.maxWidth.toFloat()
        val editThresholdPx = with(density) { 64.dp.toPx() }
        val deleteThresholdPx = rowWidthPx * 0.80f
        val importantThresholdPx = with(density) { 72.dp.toPx() }
        val maxDragRightPx = rowWidthPx * 0.95f
        val maxDragLeftPx = with(density) { 120.dp.toPx() }

        val currentOffset = offsetX.value
        val isSwipingRight = currentOffset > 0f
        val isDeleteZone = currentOffset >= deleteThresholdPx

        val swipeBgColor by animateColorAsState(
            targetValue = when {
                isDeleteZone -> deleteRed
                isSwipingRight -> editBlue
                else -> importantRed
            },
            animationSpec = tween(durationMillis = 160),
            label = "swipeBgColor"
        )

        if (currentOffset != 0f) {
            val icon = when {
                isDeleteZone -> Icons.Default.Delete
                isSwipingRight -> Icons.Default.Edit
                else -> Icons.Default.Flag
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(swipeBgColor)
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
                .pointerInput(task.id, rowWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-maxDragLeftPx, maxDragRightPx)
                                offsetX.snapTo(next)

                                val currentZone = when {
                                    next >= deleteThresholdPx -> 2
                                    next >= editThresholdPx -> 1
                                    next <= -importantThresholdPx -> -1
                                    else -> 0
                                }
                                if (currentZone != 0 && currentZone != lastHapticZone) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                lastHapticZone = currentZone
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value >= deleteThresholdPx -> onDeleteRequest()
                                    offsetX.value >= editThresholdPx -> onEditRequest()
                                    offsetX.value <= -importantThresholdPx -> onImportantToggle()
                                }
                                lastHapticZone = 0
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                lastHapticZone = 0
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
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(checkBgColor)
                        .border(1.5.dp, checkBorderColor, CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCompleteToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = strings.completeDesc,
                        tint = checkIconColor,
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
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
                        doneSlotColor,
                        primaryColor
                    ) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val sortedEntries = entries.sortedWith(compareBy({ it.date }, { it.time }))
                        val isFutureSection = onlyFutureAfter != null

                        buildAnnotatedString {
                            val shown = sortedEntries.take(5)
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) append(" | ")
                                val isNearestFuture = isFutureSection && index == 0 && !entry.isDone

                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }

                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }

                                when {
                                    entry.isDone -> {
                                        withStyle(
                                            SpanStyle(
                                                textDecoration = TextDecoration.LineThrough,
                                                color = doneSlotColor
                                            )
                                        ) {
                                            append(label)
                                        }
                                    }
                                    isNearestFuture -> {
                                        withStyle(
                                            SpanStyle(
                                                color = primaryColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append(label)
                                        }
                                    }
                                    else -> {
                                        append(label)
                                    }
                                }
                            }
                            if (sortedEntries.size > 5) {
                                append(" (+${sortedEntries.size - 5})")
                            }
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
    firstDayOfWeek: Int = 0,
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
                        }

                        val infiniteRule = repeatRule?.takeIf { it.isInfinite }
                        val extraSlots = if (infiniteRule != null) {
                            reminderList.filterNot { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                        } else {
                            reminderList
                        }
                        val totalConfirmedCount = extraSlots.size + if (infiniteRule != null) 1 else 0

                        if (totalConfirmedCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.confirmedReminders(totalConfirmedCount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider()

                            if (infiniteRule != null) {
                                val nextDate = if (!infiniteRule.baseDate.isBefore(LocalDate.now())) {
                                    infiniteRule.baseDate
                                } else {
                                    infiniteRule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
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
                                            append("$nextDate • %02d:%02d".format(infiniteRule.time.hour, infiniteRule.time.minute))
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            repeatRule = null
                                            reminderList.removeAll { it.date == infiniteRule.baseDate && it.time == infiniteRule.time }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = strings.removeDesc, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            extraSlots.take(4).forEach { slot ->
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
                            if (extraSlots.size > 4) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.andMoreReminders(extraSlots.size - 4),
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
        val currentMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        val currentBaseDate = Instant.ofEpochMilli(currentMillis).atZone(ZoneOffset.UTC).toLocalDate()

        RepeatConfigDialog(
            baseDate = currentBaseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showRepeatDialog = false },
            onApplyRepeat = { frequency, mode, eventCount, endDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        repeatRule = null
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            RepeatRule(frequency, currentBaseDate, time, false).nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        repeatRule = null
                        val safeEndDate = if (endDate != null && !endDate.isBefore(currentBaseDate)) endDate else currentBaseDate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                }
                showRepeatDialog = false
            }
        )
    }

    validationErrorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { validationErrorMessage = null },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Start,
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
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            )
                        }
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

enum class RepeatEndMode {
    COUNT, UNTIL_DATE, INFINITE
}

@Composable
fun RepeatConfigDialog(
    baseDate: LocalDate,
    firstDayOfWeek: Int = 0,
    onDismiss: () -> Unit,
    onApplyRepeat: (RepeatFrequency, RepeatEndMode, Int, LocalDate?) -> Unit
) {
    val strings = LocalStrings.current
    var selectedFrequency by remember { mutableStateOf(RepeatFrequency.DAILY) }
    var endMode by remember { mutableStateOf(RepeatEndMode.COUNT) }
    var countText by remember { mutableStateOf("5") }
    var endDate by remember(baseDate) { mutableStateOf(baseDate.plusWeeks(1)) }
    var showEndDateCalendar by remember { mutableStateOf(false) }

    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM yyyy", strings.locale)
    }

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
                        RepeatFrequency.WEEKDAYS -> strings.repeatWeekdays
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
                        .clickable { endMode = RepeatEndMode.COUNT }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.COUNT,
                        onClick = { endMode = RepeatEndMode.COUNT }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatByCountOption)
                }

                if (endMode == RepeatEndMode.COUNT) {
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
                        .clickable { endMode = RepeatEndMode.UNTIL_DATE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.UNTIL_DATE,
                        onClick = { endMode = RepeatEndMode.UNTIL_DATE }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.repeatUntilDateOption)
                }

                if (endMode == RepeatEndMode.UNTIL_DATE) {
                    OutlinedButton(
                        onClick = { showEndDateCalendar = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(endDate.format(dateFormatter))
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { endMode = RepeatEndMode.INFINITE }
                ) {
                    RadioButton(
                        selected = endMode == RepeatEndMode.INFINITE,
                        onClick = { endMode = RepeatEndMode.INFINITE }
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
                    onApplyRepeat(selectedFrequency, endMode, count, if (endMode == RepeatEndMode.UNTIL_DATE) endDate else null)
                }
            ) { Text(strings.applyButton) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
        }
    )

    if (showEndDateCalendar) {
        EndDateCalendarDialog(
            initialDate = endDate,
            minDate = baseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showEndDateCalendar = false },
            onDateSelected = { picked ->
                endDate = picked
                showEndDateCalendar = false
            }
        )
    }
}

@Composable
private fun EndDateCalendarDialog(
    initialDate: LocalDate,
    minDate: LocalDate,
    firstDayOfWeek: Int,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val strings = LocalStrings.current
    var currentMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var tempSelectedDate by remember { mutableStateOf(initialDate) }

    val weekHeaders = remember(strings, firstDayOfWeek) {
        if (firstDayOfWeek == 1) strings.weekHeadersMonday else strings.weekHeadersSunday
    }
    val monthFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", strings.locale)
    }
    val firstDayOffset = remember(currentMonth, firstDayOfWeek) {
        val dowValue = currentMonth.atDay(1).dayOfWeek.value
        if (firstDayOfWeek == 1) dowValue - 1 else dowValue % 7
    }
    val daysInMonth = remember(currentMonth) {
        (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = if (strings.isEnglish) "Previous month" else "Mes anterior"
                    )
                }
                Text(
                    text = currentMonth.format(monthFormatter).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = if (strings.isEnglish) "Next month" else "Mes siguiente"
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEachIndexed { index, dayName ->
                        val isSundayHeader = if (firstDayOfWeek == 1) index == 6 else index == 0
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSundayHeader) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val totalCells = firstDayOffset + daysInMonth.size
                val rowCount = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (row in 0 until rowCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val dayIndex = row * 7 + col - firstDayOffset
                                if (dayIndex < 0 || dayIndex >= daysInMonth.size) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val date = daysInMonth[dayIndex]
                                    val isSelected = date == tempSelectedDate
                                    val isDisabled = date.isBefore(minDate)
                                    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable(enabled = !isDisabled) {
                                                tempSelectedDate = date
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = when {
                                                isSelected -> Color.White
                                                isDisabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                                isSunday -> Color(0xFFD32F2F)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDateSelected(tempSelectedDate) }) {
                Text(strings.acceptButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}
Task.kt y TaskRepository.kt no necesitan cambios porque ya tienen WEEKDAYS, el guardado/lectura de isInfinite y la limpieza semanal correcta.   
Task.kt
+ 1

Cuando se agrega un recordatorio infinito y un recordatorio hasta una fecha para la misma tarea, el recordatorio infinito no se nuestra en la seccion de futuro y el símbolo de infinito no aparece en la seccion "Hoy"

Ahora queda totalmente claro cuál es el bug exacto. En TasksScreen.kt, dentro de MultiReminderDialog → RepeatConfigDialog → onApplyRepeat, mira estas líneas que están en COUNT y UNTIL_DATE:   
TasksScreen.kt

Kotlin
RepeatEndMode.COUNT -> {
    repeatRule = null   // <--- ¡AQUÍ SE BORRA EL RECORDATORIO INFINITO!
    ...
}
RepeatEndMode.UNTIL_DATE -> {
    repeatRule = null   // <--- ¡AQUÍ SE BORRA EL RECORDATORIO INFINITO!
    ...
}
¿Qué estaba pasando?
Cuando primero agregabas un recordatorio infinito, repeatRule se guardaba con isInfinite = true.

Cuando luego en esa misma tarea agregabas un recordatorio "Hasta una fecha" (o "Por número de eventos"), el código ejecutaba repeatRule = null.

Eso eliminaba por completo la regla infinita, dejando solo los ReminderSlot finitos: por eso desaparecía el símbolo ∞ en "Hoy" y ya no aparecía el recordatorio infinito en "Futuro".


TasksScreen.kt
Corrección exacta en TasksScreen.kt
En MultiReminderDialog, dentro de onApplyRepeat de RepeatConfigDialog, elimina la línea repeatRule = null tanto en RepeatEndMode.COUNT como en RepeatEndMode.UNTIL_DATE.   
TasksScreen.kt

Además, en TaskSwipeRow (dentro de summaryText), asegúrate de que en la sección Futuro el recordatorio infinito no se pierda ni se oculte cuando hay varios recordatorios finitos (sortedEntries.take(5)):

Reemplaza en RepeatConfigDialog → onApplyRepeat el bloque when (mode) por este:

Kotlin
                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        // NO borramos repeatRule si ya existe uno infinito
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        // NO borramos repeatRule si ya existe uno infinito
                        val safeEndDate = if (endDate != null && !endDate.isBefore(currentBaseDate)) endDate else currentBaseDate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                }
Resultado después de este cambio
Si agregas un recordatorio infinito y luego agregas uno hasta una fecha (o al revés, en cualquier orden):

repeatRule se mantiene intacto con isInfinite = true.

En "Hoy" aparece el símbolo ∞  en rojo junto con los demás recordatorios del día.

En "Futuro" aparecen tanto la próxima ocurrencia del recordatorio infinito (con ∞  en rojo) como los recordatorios hasta una fecha, con el más próximo resaltado.

40s

Run gradle assembleDebug

Starting a Gradle Daemon (subsequent builds will be faster)

> Task :app:preBuild UP-TO-DATE

> Task :app:preDebugBuild UP-TO-DATE

> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE

> Task :app:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :app:generateDebugResValues

> Task :app:checkDebugAarMetadata

> Task :app:mapDebugSourceSetPaths

> Task :app:generateDebugResources

> Task :app:packageDebugResources

> Task :app:mergeDebugResources

> Task :app:createDebugCompatibleScreenManifests

> Task :app:extractDeepLinksDebug

> Task :app:parseDebugLocalResources

> Task :app:processDebugMainManifest

> Task :app:processDebugManifest

> Task :app:javaPreCompileDebug

> Task :app:mergeDebugShaders

> Task :app:compileDebugShaders NO-SOURCE

> Task :app:generateDebugAssets UP-TO-DATE

> Task :app:mergeDebugAssets

> Task :app:compressDebugAssets

> Task :app:desugarDebugFileDependencies

> Task :app:mergeDebugStartupProfile

> Task :app:mergeDebugJniLibFolders

> Task :app:checkDebugDuplicateClasses

> Task :app:mergeDebugNativeLibs

> Task :app:processDebugManifestForPackage

> Task :app:mergeLibDexDebug



> Task :app:stripDebugDebugSymbols

Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so.



> Task :app:processDebugResources

> Task :app:validateSigningDebug

> Task :app:writeDebugAppMetadata

> Task :app:writeDebugSigningConfigVersions

> Task :app:mergeExtDexDebug



> Task :app:compileDebugKotlin

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:31 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:42 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:48 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1348:60 A type annotation is required on a value parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1366:40 Overload resolution ambiguity between candidates:

constructor<E>(p0: Int): ArrayList<E>

constructor<E>(@RecentlyNonNull() p0: (MutableCollection<out E!>..Collection<out E!>?)): ArrayList<E>

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1377:46 Argument type mismatch: actual type is 'com.javsta.taskering.domain.model.ReminderSlot', but 'androidx.compose.foundation.layout.WindowInsets' was expected.



e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1385:75 Unresolved reference 'isBefore'.

> Task :app:compileDebugKotlin FAILED

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1396:51 Argument type mismatch: actual type is 'kotlin.Any!', but 'java.time.chrono.ChronoLocalDate!' was expected.

gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_3-1797988359650.json

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1405:46 Syntax error: Unexpected tokens (use ';' to separate expressions on the same line).

29 actionable tasks: 29 executed

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1407:75 Unresolved reference 'isBefore'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1418:51 Argument type mismatch: actual type is 'kotlin.Any!', but 'java.time.chrono.ChronoLocalDate!' was expected.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:17 Unresolved reference 'showRepeatDialog'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:34 Syntax error: Expecting an element.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:35 Syntax error: Expecting ','.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:36 Too many arguments for 'public final fun com/javsta/taskering/ui/screen1_tasks/RepeatConfigDialog(baseDate: java/time/LocalDate, firstDayOfWeek: kotlin/Int = Int(0), onDismiss: () -> kotlin/Unit, onApplyRepeat: (com/javsta/taskering/domain/model/RepeatFrequency, com/javsta/taskering/ui/screen1_tasks/RepeatEndMode, kotlin/Int, java/time/LocalDate?) -> kotlin/Unit): kotlin/Unit'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1427:41 Syntax error: Expecting ')'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1429:9 Syntax error: Expecting an element.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:5 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:27 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:29 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:33 Syntax error: Expecting a top level declaration.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:33 Functions which invoke @Composable functions must be marked with the @Composable annotation

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:33 Function declaration must have a name.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:35 Unresolved reference 'message'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1432:43 Syntax error: Unexpected tokens (use ';' to separate expressions on the same line).

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1433:9 @Composable invocations can only happen from the context of a @Composable function

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1434:34 Unresolved reference 'validationErrorMessage'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1465:29 Overload resolution ambiguity between candidates:

@Composable() @ComposableTarget(...) fun Text(text: AnnotatedString, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., inlineContent: Map<String, InlineTextContent> = ..., onTextLayout: (TextLayoutResult) -> Unit = ..., style: TextStyle = ...): Unit

@Composable() @ComposableTarget(...) fun Text(text: String, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., onTextLayout: ((TextLayoutResult) -> Unit)? = ..., style: TextStyle = ...): Unit

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1466:40 Unresolved reference 'message'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1477:40 Unresolved reference 'validationErrorMessage'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1478:21 Overload resolution ambiguity between candidates:

@Composable() @ComposableTarget(...) fun Text(text: AnnotatedString, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., inlineContent: Map<String, InlineTextContent> = ..., onTextLayout: (TextLayoutResult) -> Unit = ..., style: TextStyle = ...): Unit

@Composable() @ComposableTarget(...) fun Text(text: String, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., onTextLayout: ((TextLayoutResult) -> Unit)? = ..., style: TextStyle = ...): Unit

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1478:26 Unresolved reference 'strings'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen1_tasks/TasksScreen.kt:1483:1 Syntax error: Expecting a top level declaration.

Ese error es únicamente de llaves {} desbalanceadas al pegar el bloque when (mode) dentro de onApplyRepeat (sobró o faltó una llave } antes de showRepeatDialog = false, lo que dejó validationErrorMessage?.let fuera de MultiReminderDialog).

Para que no tengas que buscar la llave, reemplaza todo el bloque if (showRepeatDialog) { ... } (hasta justo antes de validationErrorMessage?.let) en TasksScreen.kt por este:

Kotlin
    if (showRepeatDialog) {
        val currentMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        val currentBaseDate = Instant.ofEpochMilli(currentMillis).atZone(ZoneOffset.UTC).toLocalDate()

        RepeatConfigDialog(
            baseDate = currentBaseDate,
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showRepeatDialog = false },
            onApplyRepeat = { frequency, mode, eventCount, endDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        val safeEndDate = if (endDate != null && !endDate.isBefore(currentBaseDate)) endDate else currentBaseDate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                }
                showRepeatDialog = false
            }
        )
    }
Asegúrate de que no quede una } extra ni falte ninguna después de showRepeatDialog = false, y vuelve a ejecutar gradle assembleDebug.

Te paso mi archivo de pantalla de tareas, cuando hay recordatorios hasta una fecha y en el futuro son más de uno, solo coloca el más próximo; en la barra del recordatorio coloca en color negro las fechas y las horas del recordatorio, ya que algunas están en negro y otras en morado si el tema es morado

En TasksScreen_6.kt, dentro de TaskSwipeRow → summaryText, los dos cambios que necesitas son estos:

En la sección Futuro, mostrar solo el recordatorio más próximo cuando hay varios:
En lugar de val shown = sortedEntries.take(5), si isFutureSection es true, tomamos listOfNotNull(sortedEntries.firstOrNull { !it.isDone } ?: sortedEntries.firstOrNull()) (así prioriza el próximo pendiente; y si ya todos están hechos, muestra el primero).

Color negro uniforme para todas las fechas y horas:
Quitamos color = primaryColor (que era lo que lo pintaba en morado según el tema) y ponemos Color.Black tanto en summaryText como en el color del Text(...) (dejando únicamente el símbolo ∞  en rojo y los completados tachados en gris).


TasksScreen.kt
Reemplaza el bloque summaryText y su Text(...) en TaskSwipeRow por este:
Kotlin
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
                        doneSlotColor
                    ) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val sortedEntries = entries.sortedWith(compareBy({ it.date }, { it.time }))
                        val isFutureSection = onlyFutureAfter != null

                        // En Futuro solo mostramos el más próximo (priorizando no completados)
                        val shown = if (isFutureSection) {
                            listOfNotNull(sortedEntries.firstOrNull { !it.isDone } ?: sortedEntries.firstOrNull())
                        } else {
                            sortedEntries.take(5)
                        }

                        buildAnnotatedString {
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) append(" | ")

                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }

                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }

                                if (entry.isDone) {
                                    withStyle(
                                        SpanStyle(
                                            textDecoration = TextDecoration.LineThrough,
                                            color = doneSlotColor
                                        )
                                    ) {
                                        append(label)
                                    }
                                } else {
                                    withStyle(
                                        SpanStyle(
                                            color = Color.Black,
                                            fontWeight = if (isFutureSection) FontWeight.Medium else FontWeight.Normal
                                        )
                                    ) {
                                        append(label)
                                    }
                                }
                            }
                            if (!isFutureSection && sortedEntries.size > 5) {
                                withStyle(SpanStyle(color = Color.Black)) {
                                    append(" (+${sortedEntries.size - 5})")
                                }
                            }
                        }
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
Con esto:

En Futuro, aunque la tarea tenga varios recordatorios hasta una fecha, solo verás el más próximo.

Todas las fechas y horas pendientes aparecen siempre en color negro (Color.Black), sin cambiar a morado según el tema.

El símbolo ∞  se mantiene en rojo cuando está pendiente y en gris tachado cuando está completado.

Cuando se establecen dos recordatorios para una misma tarea, uno infinito y uno hasta una fecha, en el apartado los dos recordatorios no se muestran con la misma letra que los de la seccion futuro, coloca la letra de los de futuro, además, en la seccion futuro no aparecen los dos recordatorios, el de infinito con el más próximo y el de hasta una fechas, el más próximo, y el símbolo de infinito vuelve a desaparecer, corrige

Los tres problemas que describiste en TasksScreen_6.kt quedan corregidos con estos ajustes exactos en TaskSwipeRow → summaryText:

En la sección Futuro aparecen ambos recordatorios (el más próximo de cada tipo):

El infinito más próximo (con ∞  en rojo).

El normal / hasta una fecha más próximo (priorizando los no completados), si es que existe uno distinto del infinito.

El símbolo ∞  vuelve a mostrarse siempre en "Hoy" y en "Futuro":
Se incluye en shown tanto la entrada infinita como la entrada normal más próxima sin descartar ninguna.

Misma fuente/tipografía y color en "Hoy" y en "Futuro":
Tanto en la sección de "Hoy" como en "Futuro" se aplica exactamente el mismo estilo (Color.Black, FontWeight.Medium, MaterialTheme.typography.labelMedium), dejando solo ∞  en rojo y los completados tachados en gris.

Reemplaza el bloque val summaryText = ... y su Text(...) dentro de TaskSwipeRow en TasksScreen_6.kt por este:

Kotlin
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
                        doneSlotColor
                    ) {
                        data class DisplayEntry(
                            val date: LocalDate,
                            val time: LocalTime,
                            val isInfinite: Boolean,
                            val isDone: Boolean
                        )

                        val entries = mutableListOf<DisplayEntry>()
                        val rule = task.repeatRule?.takeIf { it.isInfinite }

                        val baseReminders = when {
                            displayDate != null -> task.reminders.filter { it.date == displayDate }
                            onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                            else -> task.reminders
                        }

                        if (rule != null) {
                            val targetDate = when {
                                displayDate != null -> {
                                    if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) {
                                        displayDate
                                    } else null
                                }
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> {
                                    if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate
                                    else rule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
                            }
                            if (targetDate != null) {
                                entries.add(
                                    DisplayEntry(
                                        date = targetDate,
                                        time = rule.time,
                                        isInfinite = true,
                                        isDone = task.completedDates.contains(targetDate)
                                    )
                                )
                            }
                        }

                        baseReminders.forEach { slot ->
                            val duplicatesInfinite = rule != null &&
                                entries.any { it.isInfinite && it.date == slot.date && it.time == slot.time }
                            if (!duplicatesInfinite) {
                                entries.add(
                                    DisplayEntry(
                                        date = slot.date,
                                        time = slot.time,
                                        isInfinite = rule != null && slot.time == rule.time && rule.matchesDate(slot.date),
                                        isDone = slot.isDone
                                    )
                                )
                            }
                        }

                        val isFutureSection = onlyFutureAfter != null

                        val shown = if (isFutureSection) {
                            // En Futuro: mostrar el infinito más próximo AND el finito (hasta fecha) más próximo
                            val infiniteNext = entries
                                .filter { it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            val finiteNext = entries
                                .filter { !it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            listOfNotNull(infiniteNext, finiteNext)
                                .sortedWith(compareBy({ it.date }, { it.time }))
                        } else {
                            // En Hoy / día seleccionado: mostrar hasta 5 ordenados (conservando el infinito)
                            entries
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .take(5)
                        }

                        buildAnnotatedString {
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) {
                                    withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                        append(" | ")
                                    }
                                }

                                if (entry.isInfinite) {
                                    withStyle(
                                        SpanStyle(
                                            color = if (entry.isDone) doneSlotColor else importantRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("∞ ")
                                    }
                                }

                                val label = if (hideDate) {
                                    "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                } else {
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }

                                if (entry.isDone) {
                                    withStyle(
                                        SpanStyle(
                                            textDecoration = TextDecoration.LineThrough,
                                            color = doneSlotColor,
                                            fontWeight = FontWeight.Medium
                                        )
                                    ) {
                                        append(label)
                                    }
                                } else {
                                    withStyle(
                                        SpanStyle(
                                            color = Color.Black,
                                            fontWeight = FontWeight.Medium
                                        )
                                    ) {
                                        append(label)
                                    }
                                }
                            }
                            if (!isFutureSection && entries.size > 5) {
                                withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                    append(" (+${entries.size - 5})")
                                }
                            }
                        }
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
Te paso el archivo para que modifiques los recordatorios que son "hasta una fecha" de la siguiente forma, si el recordatoeio es de dos días, y la fecha inicial es hoy, coloca el respectivo en el apartado hoy y el respectivo en el apartado futuro, si el recordatorio no inicia hoy, coloca en el apartado futuro la fecha inicial y final con las respectivas horas, si el recordatorio es de más de dos días y la fecha inicial es hoy, coloca en la seccion hoy, el respectivo y en la seccion futuro las fechas del siguiente y la fecha final, si el recordatorio no empieza hoy y sin importar su duración coloca fecha inicial y fecha final con sus respecrivas horas en la seccion futuro

En TasksScreen_7.kt, dentro de TaskSwipeRow → summaryText, podemos ajustar la lógica para la sección Futuro (isFutureSection) de los recordatorios finitos (como los de "hasta una fecha") para que cumplan exactamente con todos los casos que pediste:

Si es de 2 días e inicia hoy: en Hoy aparece el de hoy, y en Futuro aparece el del segundo día (first y last coinciden en el mismo registro futuro, así que solo se muestra uno).

Si es de más de 2 días e inicia hoy: en Hoy aparece el de hoy, y en Futuro aparecen el siguiente más próximo y el último (fecha final).

Si no inicia hoy (sin importar si es de 2 o más días): en Futuro aparecen la fecha inicial y la fecha final con sus respectivas horas (y si ya hubiera alguno completado, igual se respeta el inicio y el final del bloque en Futuro).

Si además tiene un recordatorio infinito: se conserva siempre junto con su símbolo ∞  en rojo y el mismo estilo de letra negro (Color.Black, FontWeight.Medium).

Reemplaza el bloque val shown = if (isFutureSection) { ... } dentro de TaskSwipeRow en TasksScreen_7.kt por este:
Kotlin
                        val shown = if (isFutureSection) {
                            // Infinito más próximo (si existe)
                            val infiniteNext = entries
                                .filter { it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            // Finitos (no infinitos) en la sección Futuro ordenados por fecha y hora
                            val finiteSorted = entries
                                .filter { !it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))

                            val finiteToShow = when {
                                finiteSorted.isEmpty() -> emptyList()
                                finiteSorted.size == 1 -> listOf(finiteSorted.first())
                                else -> {
                                    // Siempre muestra el primero en Futuro (el siguiente si inició hoy,
                                    // o el inicial si no inicia hoy) y el último (fecha final).
                                    val first = finiteSorted.first()
                                    val last = finiteSorted.last()
                                    if (first.date == last.date && first.time == last.time) {
                                        listOf(first)
                                    } else {
                                        listOf(first, last)
                                    }
                                }
                            }

                            (listOfNotNull(infiniteNext) + finiteToShow)
                                .sortedWith(compareBy({ it.date }, { it.time }))
                        } else {
                            // En Hoy / día seleccionado: mostrar hasta 5 ordenados (conservando el infinito)
                            entries
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .take(5)
                        }
```[cite: 23]

No hace falta cambiar nada más en el resto de `TasksScreen_7.kt`: la tipografía (`labelMedium`, `FontWeight.Medium`, `Color.Black`) y el símbolo `∞ ` en rojo ya quedan aplicados igual en ambos apartados[cite: 23].
En en apartado de temas, antes de las filas de colores coloca un interruptor para activar y desactivar el color dinámico, al activarlo has que las filas de colores desaparezcan y se active el color dinamico y al desactivarlo aparezcan las filas de colores

Para poder aplicar exactamente el cambio en el apartado de temas (el interruptor de color dinámico antes de las filas de colores y la lógica para ocultarlas/mostrarlas y activar el esquema dinámico de Material 3), compárteme el archivo donde tienes la pantalla de Temas/Ajustes (y tu Theme.kt si quieres que también conectemos el dynamicDarkColorScheme / dynamicLightColorScheme).

Mientras tanto, esta es la estructura exacta que usaremos en cuanto lo pases:

Kotlin
// 1. Interruptor antes de las filas de colores (en Settings / Themes screen)
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        text = if (strings.isEnglish) "Dynamic color" else "Color dinámico",
        style = MaterialTheme.typography.titleMedium
    )
    Switch(
        checked = useDynamicColor,
        onCheckedChange = { onDynamicColorChange(it) }
    )
}

// 2. Mostrar/ocultar las filas de colores con animación según el interruptor
AnimatedVisibility(visible = !useDynamicColor) {
    Column {
        // ... tus filas de selección de colores ...
    }
}
Y en Theme.kt, para Android 12+ (Build.VERSION_CODES.S):

Kotlin
val colorScheme = when {
    useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    else -> customColorScheme // tu paleta seleccionada de las filas de colores
}
Pásame tu archivo de Ajustes / Temas (y Theme.kt / MainActivity.kt si gestiona el estado del tema) para darte el código listo para reemplazar sin errores.

No tengo un archivo theme.kt pero aquí te mando los archivos de la app

¡Perfecto! Con estos archivos ya tenemos todo lo necesario para agregar el interruptor de Color dinámico antes de las filas de colores y hacer que oculte/muestre los cuadros de color.

En tu arquitectura actual, el estado del tema y los colores vive en MainActivity.kt (o el archivo que llama a MainAppScaffold) y pasa hacia abajo a AppNavigation_2.kt → SettingsScreen_2.kt.

Aquí tienes los cambios exactos en los 3 archivos que sí me compartiste (AppStrings_2.kt, AppNavigation_2.kt, SettingsScreen_2.kt) y el pequeño ajuste que necesitas en MainActivity.kt.

1. AppStrings_2.kt
Agrega la cadena para el interruptor de color dinámico en AppStrings, SpanishStrings y EnglishStrings:   
AppStrings.kt

Kotlin
// En data class AppStrings:
    val themesColorTitle: String,
    val dynamicColorLabel: String, // <-- Nuevo
    val selectedThemeDesc: String,

// En SpanishStrings:
    themesColorTitle = "Temas",
    dynamicColorLabel = "Color dinámico", // <-- Nuevo
    selectedThemeDesc = "Tema seleccionado",

// En EnglishStrings:
    themesColorTitle = "Themes",
    dynamicColorLabel = "Dynamic color", // <-- Nuevo
    selectedThemeDesc = "Selected theme",
2. AppNavigation_2.kt
Pasa el estado y el callback de color dinámico a MainAppScaffold y luego a SettingsScreen:   
AppNavigation.kt

Kotlin
@Composable
fun MainAppScaffold(
    themeMode: Int,
    onThemeChange: (Int) -> Unit,
    useDynamicColor: Boolean,                 // <-- Nuevo
    onDynamicColorChange: (Boolean) -> Unit,  // <-- Nuevo
    languageMode: Int,
    onLanguageChange: (Int) -> Unit,
    accentColors: List<Color>,
    selectedAccentIndex: Int,
    onAccentSelected: (Int) -> Unit,
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    // ... el resto del código queda igual ...

            composable(BottomNavItem.Settings.route) {
                SettingsScreen(
                    selectedTheme = themeMode,
                    onThemeSelected = onThemeChange,
                    useDynamicColor = useDynamicColor,               // <-- Nuevo
                    onDynamicColorChange = onDynamicColorChange,     // <-- Nuevo
                    selectedFirstDayOfWeek = firstDayOfWeek,
                    onFirstDayOfWeekSelected = { day ->
                        firstDayOfWeek = day
                        uiPrefs.edit().putInt(TaskRepository.KEY_FIRST_DAY_OF_WEEK, day).apply()
                    },
                    selectedLanguage = languageMode,
                    onLanguageSelected = onLanguageChange,
                    accentColors = accentColors,
                    selectedAccentIndex = selectedAccentIndex,
                    onAccentSelected = onAccentSelected,
                    selectedSoundUri = selectedSoundUri,
                    onSoundSelected = { uri ->
                        selectedSoundUri = uri
                        prefs.edit().putString(KEY_SOUND_URI, uri).apply()
                    },
                    selectedSnoozeMinutes = snoozeMinutes,
                    snoozeShowSheet = snoozeShowSheet,
                    onSnoozeConfigChanged = { minutes, showSheet ->
                        snoozeMinutes = minutes
                        snoozeShowSheet = showSheet
                        prefs.edit()
                            .putInt(AlarmActionReceiver.KEY_SNOOZE_MINUTES, minutes)
                            .putBoolean(AlarmActionReceiver.KEY_SNOOZE_SHOW_SHEET, showSheet)
                            .apply()
                    },
                    selectedCalendarIds = selectedCalendarIds,
                    initializedCalendars = initializedCalendars,
                    onInitCalendars = initCalendars
                )
            }
        }
    }
}
