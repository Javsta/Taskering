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

                val nowDateTime = LocalDateTime.now()
                val currentDay = LocalDate.now()
                val nowTime = LocalTime.now()

                // Si la fecha/hora del recordatorio es futura, se reactiva (isDone = false)
                val normalizedSlots = slots.map { slot ->
                    if (slot.date.atTime(slot.time).isAfter(nowDateTime)) {
                        slot.copy(isDone = false)
                    } else {
                        slot
                    }
                }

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

                val hasPendingFuture = normalizedSlots.any { !it.isDone } || repeatRule?.isInfinite == true
                val updated = taskToEdit.copy(
                    title = title,
                    reminders = normalizedSlots,
                    repeatRule = repeatRule,
                    isCompleted = if (hasPendingFuture) false else taskToEdit.isCompleted,
                    completedDate = if (hasPendingFuture) null else taskToEdit.completedDate,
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
            val rule = task.repeatRule
            val infiniteAppliesToDay = rule.matchesDate(displayDate)
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == displayDate && !(infiniteAppliesToDay && slot.time == rule.time)
            }
            val normalDone = dayNormalSlots.isEmpty() || dayNormalSlots.all { it.isDone }

            if (infiniteAppliesToDay) {
                task.completedDates.contains(displayDate) && normalDone
            } else {
                // El infinito aún no inicia hoy: depende únicamente de los recordatorios normales de hoy
                dayNormalSlots.isNotEmpty() && normalDone
            }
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

    val singleReminder = remember(initialTask) {
        if (initialTask != null && initialTask.reminders.size == 1) {
            initialTask.reminders.first()
        } else {
            null
        }
    }

    var step by remember { mutableIntStateOf(initialStep) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var repeatRule by remember { mutableStateOf(initialTask?.repeatRule) }
    var editingSlotId by remember { mutableStateOf<Int?>(singleReminder?.id) }
    val reminderList = remember {
        mutableStateListOf<ReminderSlot>().apply {
            if (initialTask != null) addAll(initialTask.reminders)
        }
    }

    val effectiveInitialDate = singleReminder?.date
        ?: initialTask?.repeatRule?.takeIf { it.isInfinite }?.baseDate
        ?: initialDate
    val initialMillis = remember(effectiveInitialDate) {
        effectiveInitialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    var initialHour by remember {
        mutableIntStateOf(
            singleReminder?.time?.hour
                ?: initialTask?.repeatRule?.takeIf { it.isInfinite }?.time?.hour
                ?: 0
        )
    }
    var initialMinute by remember {
        mutableIntStateOf(
            singleReminder?.time?.minute
                ?: initialTask?.repeatRule?.takeIf { it.isInfinite }?.time?.minute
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
                            val millis = datePickerState.selectedDateMillis
                            val finalSlots = reminderList.toMutableList()
                            var finalRepeatRule = repeatRule

                            if (singleReminder != null && millis != null && finalSlots.size == 1) {
                                val updatedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                val updatedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                finalSlots[0] = finalSlots[0].copy(
                                    date = updatedDate,
                                    time = updatedTime
                                )
                                if (finalRepeatRule?.isInfinite == true) {
                                    finalRepeatRule = finalRepeatRule.copy(
                                        baseDate = updatedDate,
                                        time = updatedTime
                                    )
                                }
                            } else if (finalSlots.isEmpty() && millis != null) {
                                val currentD = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                val currentT = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                finalSlots.add(ReminderSlot(date = currentD, time = currentT))
                                if (finalRepeatRule?.isInfinite == true) {
                                    finalRepeatRule = finalRepeatRule.copy(
                                        baseDate = currentD,
                                        time = currentT
                                    )
                                }
                            }

                            if (title.isNotBlank() && finalSlots.isNotEmpty()) {
                                onConfirm(title, finalSlots, finalRepeatRule)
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

                // Fecha efectiva de inicio según la frecuencia elegida
                val effectiveBaseDate = when (frequency) {
                    RepeatFrequency.MONTHLY, RepeatFrequency.YEARLY -> customBaseDate ?: currentBaseDate
                    else -> currentBaseDate
                }

                // Helper para saber si una fecha coincide con los días elegidos en WEEKLY
                val activeDays = if (selectedDaysOfWeek.isEmpty()) setOf(effectiveBaseDate.dayOfWeek) else selectedDaysOfWeek

                // Helper para calcular la siguiente fecha válida a partir de 'from'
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

                // Primera fecha válida (>= hoy o >= effectiveBaseDate)
                var candidate = when (frequency) {
                    RepeatFrequency.WEEKLY -> {
                        var d = effectiveBaseDate
                        // Si la fecha base ya no tiene un día seleccionado, avanzamos al primero válido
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
                        if (reminderList.none { it.date == candidate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = candidate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = candidate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>()
                        val totalSlots = if (frequency == RepeatFrequency.WEEKLY) {
                            // En semanal por N "eventos" = N ciclos semanales * días seleccionados
                            // (ej. 3 semanas x [L, M, J] = 9 recordatorios; si hoy es martes,
                            // semana 1: mié/jue, semana 2: lun/mié/jue, semana 3: lun/mié/jue, semana 4: lun)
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

    // Días seleccionados para repetición semanal (por defecto el día del recordatorio)
    var selectedDaysOfWeek by remember(baseDate) {
        mutableStateOf(setOf(baseDate.dayOfWeek))
    }

    // Fecha personalizada para repetición mensual o anual
    var customRepeatDate by remember(baseDate) { mutableStateOf(baseDate) }
    var showCustomDateCalendar by remember { mutableStateOf(false) }

    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM yyyy", strings.locale)
    }
    val monthDayFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM", strings.locale)
    }

    // Orden de los días según la configuración (0 = Domingo, 1 = Lunes)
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

                    // Fila de círculos para Por semana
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
                                                // Evita dejar 0 días seleccionados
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

                    // Botón de fecha para Por mes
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

                    // Botón de día y mes para Por año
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
