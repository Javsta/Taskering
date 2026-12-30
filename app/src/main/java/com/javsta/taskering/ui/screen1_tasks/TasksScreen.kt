package com.javsta.taskering.ui.screen1_tasks

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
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
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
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
    dateFormatMode: Int = 0, // 0 = dd/MM/yyyy, 1 = yyyy/MM/dd, 2 = MM/dd/yyyy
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
                val rules = task.allInfiniteRules
                task.reminders.any { it.date == selectedDate } ||
                    rules.any { it.matchesDate(selectedDate) } ||
                    (rules.isNotEmpty() && task.completedDates.contains(selectedDate))
            }
        }
    }

    val futureTasks by remember(selectedDate) {
        derivedStateOf {
            tasks.filter { task ->
                task.reminders.any { it.date.isAfter(selectedDate) } ||
                    task.allInfiniteRules.any { it.nextDateAfter(selectedDate).isAfter(selectedDate) }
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
                                dateFormatMode = dateFormatMode,
                                onCompleteToggle = {
                                    val updated = TaskRepository.toggleTaskCompleteForDate(context, task.id, selectedDate)
                                    if (updated != null) {
                                        AlarmScheduler.cancelTaskAlarms(context, task)
                                        if (!updated.isCompleted) {
                                            AlarmScheduler.scheduleTaskAlarms(context, updated, soundUriString, strings.isEnglish)
                                        }
                                    }
                                },
                                onCompleteAllSwipe = {
                                    val updated = TaskRepository.completeTaskForDate(context, task.id, selectedDate)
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
                                dateFormatMode = dateFormatMode,
                                onCompleteToggle = {
                                    val nextInfiniteDate = task.allInfiniteRules
                                        .map { it.nextDateAfter(selectedDate) }
                                        .minOrNull()
                                    val nextFiniteDate = task.reminders
                                        .filter { it.date.isAfter(selectedDate) }
                                        .minOfOrNull { it.date }
                                    val nextFutureDate = listOfNotNull(nextInfiniteDate, nextFiniteDate).minOrNull()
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
                                onCompleteAllSwipe = {
                                    val nextInfiniteDate = task.allInfiniteRules
                                        .map { it.nextDateAfter(selectedDate) }
                                        .minOrNull()
                                    val nextFiniteDate = task.reminders
                                        .filter { it.date.isAfter(selectedDate) }
                                        .minOfOrNull { it.date }
                                    val nextFutureDate = listOfNotNull(nextInfiniteDate, nextFiniteDate).minOrNull()
                                    val updated = if (nextFutureDate != null) {
                                        TaskRepository.completeTaskForDate(context, task.id, nextFutureDate)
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
            dateFormatMode = dateFormatMode,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, notes, slots, repeatRules ->
                val newTask = Task(
                    title = title,
                    notes = notes,
                    reminders = slots,
                    repeatRule = repeatRules.firstOrNull(),
                    repeatRules = repeatRules
                )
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
            dateFormatMode = dateFormatMode,
            onDismiss = { editingTask = null },
            onConfirm = { title, notes, slots, repeatRules ->
                AlarmScheduler.cancelTaskAlarms(context, taskToEdit)

                val nowDateTime = LocalDateTime.now()
                val currentDay = LocalDate.now()
                val nowTime = LocalTime.now()

                val normalizedSlots = slots.map { slot ->
                    if (slot.date.atTime(slot.time).isAfter(nowDateTime)) {
                        slot.copy(isDone = false)
                    } else {
                        slot
                    }
                }

                val keysToRemove = repeatRules
                    .filter { it.isInfinite && it.matchesDate(currentDay) && it.time.isAfter(nowTime) }
                    .map { Task.occurrenceKey(currentDay, it.time) }
                    .toSet()

                val updatedCompletedDateTimes = taskToEdit.completedDateTimes - keysToRemove
                val updatedCompletedDates = if (keysToRemove.isNotEmpty()) {
                    taskToEdit.completedDates - currentDay
                } else {
                    taskToEdit.completedDates
                }

                val hasPendingFuture = normalizedSlots.any { !it.isDone } || repeatRules.any { it.isInfinite }
                val updated = taskToEdit.copy(
                    title = title,
                    notes = notes,
                    reminders = normalizedSlots,
                    repeatRule = repeatRules.firstOrNull(),
                    repeatRules = repeatRules,
                    isCompleted = if (hasPendingFuture) false else taskToEdit.isCompleted,
                    completedDate = if (hasPendingFuture) null else taskToEdit.completedDate,
                    completedDates = updatedCompletedDates,
                    completedDateTimes = updatedCompletedDateTimes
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
                    val rules = task.allInfiniteRules
                    task.reminders.any { it.date == date } ||
                        rules.any { it.matchesDate(date) } ||
                        (rules.isNotEmpty() && task.completedDates.contains(date))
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
    dateFormatMode: Int = 0,
    onCompleteToggle: () -> Unit,
    onCompleteAllSwipe: () -> Unit,
    onImportantToggle: () -> Unit,
    onEditRequest: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var notesExpanded by remember(task.id) { mutableStateOf(false) }

    val dateFormatter = remember(dateFormatMode) {
        val pattern = when (dateFormatMode) {
            1 -> "yyyy/MM/dd"
            2 -> "MM/dd/yyyy"
            else -> "dd/MM/yyyy"
        }
        DateTimeFormatter.ofPattern(pattern)
    }

    val pageBgColor = MaterialTheme.colorScheme.background
    val importantOrange = Color(0xFFEF6C00)
    val deleteRed = Color(0xFFD32F2F)
    val editBlue = Color(0xFF1976D2)
    val completeGreen = Color(0xFF4CAF50)
    val doneSlotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    val cardContainerColor = if (task.isImportant) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val infiniteRules = task.allInfiniteRules

    val isCompletedForRow = when {
        displayDate != null -> {
            val matchingRules = infiniteRules.filter { it.matchesDate(displayDate) }
            val infDone = matchingRules.all { task.isInfiniteDone(displayDate, it.time) }
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == displayDate && matchingRules.none { it.time == slot.time }
            }
            val normalDone = dayNormalSlots.all { it.isDone }
            (matchingRules.isNotEmpty() || dayNormalSlots.isNotEmpty()) && infDone && normalDone
        }
        onlyFutureAfter != null -> {
            val futureSlots = task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
            val nextInfDates = infiniteRules.map { it.nextDateAfter(onlyFutureAfter) to it.time }
            val infDone = nextInfDates.all { (d, t) -> task.isInfiniteDone(d, t) }
            val normalDone = futureSlots.all { it.isDone }
            (futureSlots.isNotEmpty() || nextInfDates.isNotEmpty()) && infDone && normalDone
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

    val infId = "inf_symbol"
    val infDoneId = "inf_symbol_done"
    val allInlineContent = remember(doneSlotColor, Color(0xFFE53935)) {
        mapOf(
            infId to InlineTextContent(
                Placeholder(
                    width = 16.sp,
                    height = 16.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "∞",
                        color = Color(0xFFE53935),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 14.sp,
                        softWrap = false
                    )
                }
            },
            infDoneId to InlineTextContent(
                Placeholder(
                    width = 16.sp,
                    height = 16.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "∞",
                        color = doneSlotColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 14.sp,
                        softWrap = false
                    )
                }
            }
        )
    }

    val actionButtonWidth = 62.dp
    val totalActionsWidthPx = with(density) { (actionButtonWidth * 3).toPx() }
    val completeThresholdPx = with(density) { 80.dp.toPx() }
    val maxDragRightPx = with(density) { 120.dp.toPx() }

    val offsetX = remember { Animatable(0f) }
    var lastHapticZone by remember { mutableIntStateOf(0) }

    val currentOffset = offsetX.value

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    currentOffset < 0f -> importantOrange
                    currentOffset > 0f -> completeGreen
                    else -> Color.Transparent
                }
            )
    ) {
        // Fondo verde con palomita blanca al deslizar de izquierda a derecha
        if (currentOffset > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(completeGreen)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = strings.completeDesc,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Tira de 3 botones al deslizar de derecha a izquierda
        if (currentOffset < 0f) {
            Row(
                modifier = Modifier
                    .matchParentSize(),
                horizontalArrangement = Arrangement.End
            ) {
                // 1. Botón Importante (anaranjado)
                Box(
                    modifier = Modifier
                        .width(actionButtonWidth)
                        .fillMaxHeight()
                        .background(importantOrange)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onImportantToggle()
                            scope.launch {
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = strings.importantTaskDesc,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 2. Botón Editar (azul)
                Box(
                    modifier = Modifier
                        .width(actionButtonWidth)
                        .fillMaxHeight()
                        .background(editBlue)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                            onEditRequest()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 3. Botón Eliminar (rojo, esquinas derechas redondeadas igual que la tarjeta)
                Box(
                    modifier = Modifier
                        .width(actionButtonWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
                        .background(deleteRed)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                            }
                            onDeleteRequest()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(task.id, totalActionsWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).coerceIn(-totalActionsWidthPx, maxDragRightPx)
                                offsetX.snapTo(next)

                                val currentZone = when {
                                    next >= completeThresholdPx -> 1
                                    next <= -totalActionsWidthPx * 0.5f -> -1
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
                                lastHapticZone = 0
                                when {
                                    offsetX.value >= completeThresholdPx -> {
                                        onCompleteAllSwipe()
                                        offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                                    }
                                    offsetX.value <= -totalActionsWidthPx * 0.35f -> {
                                        offsetX.animateTo(-totalActionsWidthPx, animationSpec = tween(durationMillis = 180))
                                    }
                                    else -> {
                                        offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                lastHapticZone = 0
                                if (offsetX.value <= -totalActionsWidthPx * 0.35f) {
                                    offsetX.animateTo(-totalActionsWidthPx, animationSpec = tween(durationMillis = 180))
                                } else {
                                    offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                                }
                            }
                        }
                    )
                },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardContainerColor)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                            task.repeatRules,
                            task.completedDates,
                            task.completedDateTimes,
                            strings,
                            hideDate,
                            displayDate,
                            onlyFutureAfter,
                            dateFormatMode,
                            doneSlotColor
                        ) {
                            data class DisplayEntry(
                                val date: LocalDate,
                                val time: LocalTime,
                                val isInfinite: Boolean,
                                val isDone: Boolean
                            )

                            val entries = mutableListOf<DisplayEntry>()
                            val rules = task.allInfiniteRules

                            val baseReminders = when {
                                displayDate != null -> task.reminders.filter { it.date == displayDate }
                                onlyFutureAfter != null -> task.reminders.filter { it.date.isAfter(onlyFutureAfter) }
                                else -> task.reminders
                            }

                            rules.forEach { rule ->
                                val targetDate = when {
                                    displayDate != null -> {
                                        if (rule.matchesDate(displayDate)) displayDate else null
                                    }
                                    onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                    else -> {
                                        if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate
                                        else rule.nextDateAfter(LocalDate.now().minusDays(1))
                                    }
                                }
                                if (targetDate != null && entries.none { it.date == targetDate && it.time == rule.time }) {
                                    entries.add(
                                        DisplayEntry(
                                            date = targetDate,
                                            time = rule.time,
                                            isInfinite = true,
                                            isDone = task.isInfiniteDone(targetDate, rule.time)
                                        )
                                    )
                                }
                            }

                            baseReminders.forEach { slot ->
                                val matchesInf = rules.any { it.matchesDate(slot.date) && it.time == slot.time }
                                if (!matchesInf && entries.none { it.date == slot.date && it.time == slot.time }) {
                                    entries.add(
                                        DisplayEntry(
                                            date = slot.date,
                                            time = slot.time,
                                            isInfinite = false,
                                            isDone = slot.isDone
                                        )
                                    )
                                }
                            }

                            val isFutureSection = onlyFutureAfter != null
                            val sorted = entries.sortedWith(compareBy({ it.date }, { it.time }))

                            buildAnnotatedString {
                                if (hideDate) {
                                    sorted.forEachIndexed { idx, entry ->
                                        if (idx > 0) {
                                            withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                                append(", ")
                                            }
                                        }
                                        if (entry.isInfinite) {
                                            appendInlineContent(if (entry.isDone) infDoneId else infId, "∞")
                                            append(" ")
                                        }
                                        val timeLabel = "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                        withStyle(
                                            SpanStyle(
                                                textDecoration = if (entry.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (entry.isDone) doneSlotColor else Color.Black,
                                                fontWeight = FontWeight.Medium
                                            )
                                        ) {
                                            append(timeLabel)
                                        }
                                    }
                                } else {
                                    val groupedByDate = sorted.groupBy { it.date }.toSortedMap()
                                    val datesToShow = if (isFutureSection) {
                                        groupedByDate.keys.toList().take(1)
                                    } else {
                                        groupedByDate.keys.toList()
                                    }

                                    datesToShow.forEachIndexed { dIdx, date ->
                                        if (dIdx > 0) {
                                            withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                                append(" | ")
                                            }
                                        }
                                        withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                            append("${date.format(dateFormatter)} ")
                                        }
                                        val dayEntries = groupedByDate[date].orEmpty()
                                        dayEntries.forEachIndexed { tIdx, entry ->
                                            if (tIdx > 0) {
                                                withStyle(SpanStyle(color = Color.Black, fontWeight = FontWeight.Medium)) {
                                                    append(", ")
                                                }
                                            }
                                            if (entry.isInfinite) {
                                                appendInlineContent(if (entry.isDone) infDoneId else infId, "∞")
                                                append(" ")
                                            }
                                            val timeLabel = "%02d:%02d".format(entry.time.hour, entry.time.minute)
                                            withStyle(
                                                SpanStyle(
                                                    textDecoration = if (entry.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                    color = if (entry.isDone) doneSlotColor else Color.Black,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            ) {
                                                append(timeLabel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = summaryText,
                            inlineContent = allInlineContent,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Ícono de clip (a la izquierda de la bandera si es importante, o al final si no lo es)
                    if (task.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { notesExpanded = !notesExpanded },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (notesExpanded) Icons.Default.ExpandLess else Icons.Default.AttachFile,
                                contentDescription = if (notesExpanded) "Ocultar nota" else "Ver nota",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (task.isImportant) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = strings.importantTaskDesc,
                            tint = importantOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Contenido de la nota con animación hacia abajo
                AnimatedVisibility(
                    visible = notesExpanded && task.notes.isNotBlank(),
                    enter = expandVertically(animationSpec = tween(220)),
                    exit = shrinkVertically(animationSpec = tween(180))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 54.dp, end = 14.dp, bottom = 12.dp)
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
    dateFormatMode: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<ReminderSlot>, List<RepeatRule>) -> Unit
) {
    val strings = LocalStrings.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val dateFormatter = remember(dateFormatMode) {
        val pattern = when (dateFormatMode) {
            1 -> "yyyy/MM/dd"
            2 -> "MM/dd/yyyy"
            else -> "dd/MM/yyyy"
        }
        DateTimeFormatter.ofPattern(pattern)
    }

    val singleReminder = remember(initialTask) {
        if (initialTask != null && initialTask.reminders.size == 1 && initialTask.allInfiniteRules.size <= 1) {
            initialTask.reminders.first()
        } else {
            null
        }
    }

    var step by remember { mutableIntStateOf(initialStep) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    val maxNotesLength = 250
    var notesSectionExpanded by remember { mutableStateOf(false) }
    val notesArrowRotation by animateFloatAsState(
        targetValue = if (notesSectionExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "notesArrowRotation"
    )

    val repeatRules = remember {
        mutableStateListOf<RepeatRule>().apply {
            if (initialTask != null) addAll(initialTask.allInfiniteRules)
        }
    }
    var editingSlotId by remember { mutableStateOf<Int?>(singleReminder?.id) }
    val reminderList = remember {
        mutableStateListOf<ReminderSlot>().apply {
            if (initialTask != null) {
                val rules = initialTask.allInfiniteRules
                addAll(
                    initialTask.reminders.filterNot { slot ->
                        rules.any { it.matchesDate(slot.date) && it.time == slot.time }
                    }
                )
            }
        }
    }

    val effectiveInitialDate = singleReminder?.date
        ?: repeatRules.firstOrNull()?.baseDate
        ?: initialDate
    val initialMillis = remember(effectiveInitialDate) {
        effectiveInitialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    var initialHour by remember {
        mutableIntStateOf(
            singleReminder?.time?.hour
                ?: repeatRules.firstOrNull()?.time?.hour
                ?: 0
        )
    }
    var initialMinute by remember {
        mutableIntStateOf(
            singleReminder?.time?.minute
                ?: repeatRules.firstOrNull()?.time?.minute
                ?: 0
        )
    }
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
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = {
                                Text(
                                    text = if (strings.isEnglish) "Task name" else "Nombre de la tarea",
                                    color = Color.LightGray
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )

                        // Línea central con botón circular desplegable (igual al de la pantalla de tareas)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { notesSectionExpanded = !notesSectionExpanded }
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (notesSectionExpanded) "Ocultar notas" else "Mostrar notas",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer { rotationZ = notesArrowRotation }
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }

                        // Cuadro de Notas (oculto por defecto)
                        AnimatedVisibility(
                            visible = notesSectionExpanded,
                            enter = expandVertically(animationSpec = tween(220)),
                            exit = shrinkVertically(animationSpec = tween(180))
                        ) {
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { if (it.length <= maxNotesLength) notes = it },
                                placeholder = {
                                    Text(
                                        text = strings.notesPlaceholder,
                                        color = Color.LightGray
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        tint = Color.Gray
                                    )
                                },
                                supportingText = {
                                    Text(
                                        text = "${notes.length}/$maxNotesLength",
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.End
                                    )
                                },
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedTextColor = Color.Black,
                                    unfocusedTextColor = Color.Black
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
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
                                if (!hasConfiguredTime && reminderList.isEmpty() && repeatRules.isEmpty()) {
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
                                    if (!hasConfiguredTime && reminderList.isEmpty() && repeatRules.isEmpty()) {
                                        validationErrorMessage = strings.configureTimeFirstError
                                    } else {
                                        if (reminderList.isEmpty() && repeatRules.isEmpty()) {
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
                                    if (!hasConfiguredTime && reminderList.isEmpty() && repeatRules.isEmpty()) {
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

                        val extraSlots = reminderList.filterNot { slot ->
                            repeatRules.any { it.matchesDate(slot.date) && it.time == slot.time }
                        }
                        val totalConfirmedCount = extraSlots.size + repeatRules.size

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

                            repeatRules.forEach { rule ->
                                val nextDate = if (!rule.baseDate.isBefore(LocalDate.now())) {
                                    rule.baseDate
                                } else {
                                    rule.nextDateAfter(LocalDate.now().minusDays(1))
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
                                            append("${nextDate.format(dateFormatter)} • %02d:%02d".format(rule.time.hour, rule.time.minute))
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            repeatRules.remove(rule)
                                            reminderList.removeAll { it.date == rule.baseDate && it.time == rule.time }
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
                                        text = "${slot.date.format(dateFormatter)} • %02d:%02d".format(slot.time.hour, slot.time.minute),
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
                            val millis = datePickerState.selectedDateMillis
                            val finalRepeatRules = repeatRules.toMutableList()
                            val finalSlots = mutableListOf<ReminderSlot>()

                            // 1. Conservar todos los recordatorios no infinitos
                            val normalSlots = reminderList.filterNot { slot ->
                                finalRepeatRules.any { it.matchesDate(slot.date) && it.time == slot.time }
                            }
                            finalSlots.addAll(normalSlots)

                            // 2. Generar/conservar el próximo slot de cada regla infinita
                            finalRepeatRules.forEach { rule ->
                                val nextDate = if (!rule.baseDate.isBefore(LocalDate.now())) {
                                    rule.baseDate
                                } else {
                                    rule.nextDateAfter(LocalDate.now().minusDays(1))
                                }
                                if (finalSlots.none { it.date == nextDate && it.time == rule.time }) {
                                    finalSlots.add(ReminderSlot(date = nextDate, time = rule.time))
                                }
                            }

                            if (singleReminder != null && millis != null && finalSlots.size == 1 && finalRepeatRules.size <= 1) {
                                val updatedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                val updatedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                finalSlots[0] = finalSlots[0].copy(
                                    date = updatedDate,
                                    time = updatedTime
                                )
                                if (finalRepeatRules.size == 1) {
                                    finalRepeatRules[0] = finalRepeatRules[0].copy(
                                        baseDate = updatedDate,
                                        time = updatedTime
                                    )
                                }
                            } else if (finalSlots.isEmpty() && millis != null) {
                                val currentD = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                val currentT = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                finalSlots.add(ReminderSlot(date = currentD, time = currentT))
                            }

                            if (title.isNotBlank() && finalSlots.isNotEmpty()) {
                                onConfirm(title, notes.trim(), finalSlots, finalRepeatRules)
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
            onApplyRepeat = { frequency, mode, eventCount, endDate, selectedDaysOfWeek, customBaseDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)
                val todayDate = LocalDate.now()
                val nowTime = LocalTime.now()

                val effectiveBaseDate = when (frequency) {
                    RepeatFrequency.MONTHLY, RepeatFrequency.YEARLY -> customBaseDate ?: currentBaseDate
                    else -> currentBaseDate
                }

                val activeDays = if (selectedDaysOfWeek.isEmpty()) setOf(effectiveBaseDate.dayOfWeek) else selectedDaysOfWeek

                fun nextValidDate(from: LocalDate): LocalDate {
                    return when (frequency) {
                        RepeatFrequency.WEEKLY -> {
                            var d = from.plusDays(1)
                            while (!activeDays.contains(d.dayOfWeek)) {
                                d = d.plusDays(1)
                            }
                            d
                        }
                        RepeatFrequency.MONTHLY -> {
                            val targetDay = effectiveBaseDate.dayOfMonth
                            val nextMonth = from.plusMonths(1)
                            nextMonth.withDayOfMonth(targetDay.coerceAtMost(nextMonth.lengthOfMonth()))
                        }
                        RepeatFrequency.YEARLY -> {
                            val nextYear = from.plusYears(1)
                            val targetMonth = effectiveBaseDate.monthValue
                            val targetDay = effectiveBaseDate.dayOfMonth
                            val maxDay = java.time.YearMonth.of(nextYear.year, targetMonth).lengthOfMonth()
                            LocalDate.of(nextYear.year, targetMonth, targetDay.coerceAtMost(maxDay))
                        }
                        else -> RepeatRule(frequency, effectiveBaseDate, time, false).nextDateAfter(from)
                    }
                }

                var candidate = when (frequency) {
                    RepeatFrequency.WEEKLY -> {
                        var d = effectiveBaseDate
                        while (!activeDays.contains(d.dayOfWeek) || (d == todayDate && time.isBefore(nowTime))) {
                            d = d.plusDays(1)
                        }
                        d
                    }
                    RepeatFrequency.WEEKDAYS -> {
                        var d = effectiveBaseDate
                        if (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) {
                            d = RepeatRule(frequency, effectiveBaseDate, time, false).nextDateAfter(d)
                        }
                        d
                    }
                    else -> effectiveBaseDate
                }

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (frequency == RepeatFrequency.WEEKLY) {
                            activeDays.forEach { targetDow ->
                                var firstDate = effectiveBaseDate
                                while (firstDate.dayOfWeek != targetDow || (firstDate == todayDate && time.isBefore(nowTime))) {
                                    firstDate = firstDate.plusDays(1)
                                }
                                if (reminderList.none { it.date == firstDate && it.time == time }) {
                                    reminderList.add(ReminderSlot(date = firstDate, time = time))
                                }
                                val newRule = RepeatRule(
                                    frequency = frequency,
                                    baseDate = firstDate,
                                    time = time,
                                    isInfinite = true
                                )
                                if (repeatRules.none { it.frequency == newRule.frequency && it.baseDate == newRule.baseDate && it.time == newRule.time }) {
                                    repeatRules.add(newRule)
                                }
                            }
                        } else {
                            if (reminderList.none { it.date == candidate && it.time == time }) {
                                reminderList.add(ReminderSlot(date = candidate, time = time))
                            }
                            val newRule = RepeatRule(
                                frequency = frequency,
                                baseDate = candidate,
                                time = time,
                                isInfinite = true
                            )
                            if (repeatRules.none { it.frequency == newRule.frequency && it.baseDate == newRule.baseDate && it.time == newRule.time }) {
                                repeatRules.add(newRule)
                            }
                        }
                    }
                    
                    RepeatEndMode.COUNT -> {
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>()
                        val totalSlots = if (frequency == RepeatFrequency.WEEKLY) {
                            eventCount * activeDays.size
                        } else {
                            eventCount
                        }

                        var count = 0
                        while (count < totalSlots && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            count++
                            candidate = nextValidDate(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        val safeEndDate = if (endDate != null && !endDate.isBefore(candidate)) endDate else candidate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()

                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = nextValidDate(candidate)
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
    onApplyRepeat: (
        frequency: RepeatFrequency,
        mode: RepeatEndMode,
        eventCount: Int,
        endDate: LocalDate?,
        selectedDaysOfWeek: Set<DayOfWeek>,
        customBaseDate: LocalDate?
    ) -> Unit
) {
    val strings = LocalStrings.current
    var selectedFrequency by remember { mutableStateOf(RepeatFrequency.DAILY) }
    var endMode by remember { mutableStateOf(RepeatEndMode.COUNT) }
    var countText by remember { mutableStateOf("5") }
    var endDate by remember(baseDate) { mutableStateOf(baseDate.plusWeeks(1)) }
    var showEndDateCalendar by remember { mutableStateOf(false) }

    var selectedDaysOfWeek by remember(baseDate) {
        mutableStateOf(setOf(baseDate.dayOfWeek))
    }

    var customRepeatDate by remember(baseDate) { mutableStateOf(baseDate) }
    var showCustomDateCalendar by remember { mutableStateOf(false) }

    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM yyyy", strings.locale)
    }
    val monthDayFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM", strings.locale)
    }

    val orderedDays = remember(firstDayOfWeek) {
        if (firstDayOfWeek == 1) {
            listOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
            )
        } else {
            listOf(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
            )
        }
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

                    if (freq == RepeatFrequency.WEEKLY && selectedFrequency == RepeatFrequency.WEEKLY) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            orderedDays.forEach { dow ->
                                val isSelected = selectedDaysOfWeek.contains(dow)
                                val isSunday = dow == DayOfWeek.SUNDAY
                                val initial = dow.getDisplayName(TextStyle.NARROW, strings.locale).uppercase()

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                        .border(
                                            width = if (isSelected) 0.dp else 1.dp,
                                            color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            selectedDaysOfWeek = if (isSelected) {
                                                if (selectedDaysOfWeek.size > 1) selectedDaysOfWeek - dow
                                                else selectedDaysOfWeek
                                            } else {
                                                selectedDaysOfWeek + dow
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initial,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSelected -> Color.White
                                            isSunday -> Color(0xFFD32F2F)
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (freq == RepeatFrequency.MONTHLY && selectedFrequency == RepeatFrequency.MONTHLY) {
                        OutlinedButton(
                            onClick = { showCustomDateCalendar = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, bottom = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(customRepeatDate.format(dateFormatter))
                        }
                    }

                    if (freq == RepeatFrequency.YEARLY && selectedFrequency == RepeatFrequency.YEARLY) {
                        OutlinedButton(
                            onClick = { showCustomDateCalendar = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, bottom = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(customRepeatDate.format(monthDayFormatter))
                        }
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
                    onApplyRepeat(
                        selectedFrequency,
                        endMode,
                        count,
                        if (endMode == RepeatEndMode.UNTIL_DATE) endDate else null,
                        selectedDaysOfWeek,
                        if (selectedFrequency == RepeatFrequency.MONTHLY || selectedFrequency == RepeatFrequency.YEARLY) customRepeatDate else null
                    )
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

    if (showCustomDateCalendar) {
        EndDateCalendarDialog(
            initialDate = customRepeatDate,
            minDate = LocalDate.now(),
            firstDayOfWeek = firstDayOfWeek,
            onDismiss = { showCustomDateCalendar = false },
            onDateSelected = { picked ->
                customRepeatDate = picked
                showCustomDateCalendar = false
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
