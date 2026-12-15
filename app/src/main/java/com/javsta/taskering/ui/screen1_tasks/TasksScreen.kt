package com.javsta.taskering.ui.screen1_tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.javsta.taskering.domain.model.Task
import java.time.*
import java.time.format.TextStyle
import java.util.Locale

val LightGrayBg = Color(0xFFE0E0E0)

@Composable
fun TasksScreen(tasks: MutableList<Task>) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var todayExpanded by remember { mutableStateOf(true) }
    var futureExpanded by remember { mutableStateOf(true) }

    val today = LocalDate.now()
    val todayTasks = tasks.filter { it.date == today }
    val futureTasks = tasks.filter { it.date.isAfter(today) }

    Scaffold(
        containerColor = LightGrayBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar tarea", tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LightGrayBg)
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            WeeklyStripHeader()
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Categoría HOY
                item {
                    CategoryHeader(
                        title = "Hoy (${todayTasks.size})",
                        expanded = todayExpanded,
                        onToggle = { todayExpanded = !todayExpanded }
                    )
                }
                if (todayExpanded) {
                    items(todayTasks, key = { it.id }) { task ->
                        TaskSwipeRow(
                            task = task,
                            onCompleteToggle = {
                                val idx = tasks.indexOf(task)
                                if (idx != -1) tasks[idx] = task.copy(isCompleted = !task.isCompleted)
                            },
                            onEditRequest = { editingTask = task }
                        )
                    }
                }

                // Categoría FUTURO
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    CategoryHeader(
                        title = "Futuro (${futureTasks.size})",
                        expanded = futureExpanded,
                        onToggle = { futureExpanded = !futureExpanded }
                    )
                }
                if (futureExpanded) {
                    items(futureTasks, key = { it.id }) { task ->
                        TaskSwipeRow(
                            task = task,
                            onCompleteToggle = {
                                val idx = tasks.indexOf(task)
                                if (idx != -1) tasks[idx] = task.copy(isCompleted = !task.isCompleted)
                            },
                            onEditRequest = { editingTask = task }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DateAndClockDialog(
            initialTask = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, date, time ->
                tasks.add(Task(title = title, date = date, time = time))
                showAddDialog = false
            }
        )
    }

    editingTask?.let { taskToEdit ->
        DateAndClockDialog(
            initialTask = taskToEdit,
            onDismiss = { editingTask = null },
            onConfirm = { title, date, time ->
                val idx = tasks.indexOf(taskToEdit)
                if (idx != -1) tasks[idx] = taskToEdit.copy(title = title, date = date, time = time)
                editingTask = null
            }
        )
    }
}

@Composable
fun WeeklyStripHeader() {
    val today = LocalDate.now()
    val monday = today.with(DayOfWeek.MONDAY)
    val weekDays = (0..6).map { monday.plusDays(it.toLong()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        weekDays.forEach { date ->
            val isToday = date == today
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("es")).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) Color.White else Color.DarkGray
                )
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) Color.White else Color.Black
                )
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
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.Black)
        Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = null,
            tint = Color.Black
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSwipeRow(
    task: Task,
    onCompleteToggle: () -> Unit,
    onEditRequest: () -> Unit
) {
    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> { // Izquierda -> Completar
                    onCompleteToggle()
                    false
                }
                SwipeToDismissBoxValue.StartToEnd -> { // Derecha -> Editar fecha/hora
                    onEditRequest()
                    false
                }
                else -> false
            }
        }
    )

    SwipeToDismissBox(
        state = swipeState,
        backgroundContent = {
            val isLeft = swipeState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            val bgColor = if (isLeft) Color(0xFF4CAF50) else Color(0xFF1976D2)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(horizontal = 16.dp),
                contentAlignment = if (isLeft) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Icon(
                    imageVector = if (isLeft) Icons.Default.Check else Icons.Default.Edit,
                    contentDescription = null,
                    tint = Color.White
                )
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) Color(0xFF4CAF50) else LightGrayBg)
                    .border(1.5.dp, if (task.isCompleted) Color(0xFF4CAF50) else Color.Gray, CircleShape)
                    .clickable { onCompleteToggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Completar",
                    tint = if (task.isCompleted) Color.White else LightGrayBg,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Black,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = "${task.date} • %02d:%02d".format(task.time.hour, task.time.minute),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateAndClockDialog(
    initialTask: Task?,
    onDismiss: () -> Unit,
    onConfirm: (String, LocalDate, LocalTime) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    val datePickerState = rememberDatePickerState()
    val timePickerState = rememberTimePickerState(
        initialHour = initialTask?.time?.hour ?: 0,
        initialMinute = initialTask?.time?.minute ?: 0,
        is24Hour = true
    )

    if (step == 1) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = { if (datePickerState.selectedDateMillis != null) step = 2 },
                    enabled = datePickerState.selectedDateMillis != null
                ) { Text("Siguiente") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
        ) {
            DatePicker(state = datePickerState)
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(if (initialTask == null) "Nuevo recordatorio" else "Editar fecha y hora") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Título de la tarea") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    // Muestra cuadros 00:00 y reloj analógico con manecillas
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis ?: return@TextButton
                        val selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        if (title.isNotBlank()) {
                            onConfirm(title, selectedDate, LocalTime.of(timePickerState.hour, timePickerState.minute))
                        }
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
        )
    }
}
