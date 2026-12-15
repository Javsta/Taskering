package com.javsta.taskering.ui.screen2_cal

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.time.*
import java.time.format.DateTimeFormatter

data class DeviceCalendarInfo(val id: Long, val name: String, val color: Int)
data class DeviceEvent(val id: Long, val title: String, val startMillis: Long, val color: Int)

@Composable
fun CalendarScreen(
    selectedCalendarIds: List<Long>,
    initializedCalendars: Boolean,
    onInitCalendars: (List<Long>) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission && !initializedCalendars) {
            val allCals = fetchAvailableCalendars(context)
            onInitCalendars(allCals.map { it.id })
        }
    }

    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val currentMonth = YearMonth.from(selectedDate)
    val firstDayOffset = currentMonth.atDay(1).dayOfWeek.value - 1 // Lunes = 0
    val daysInMonth = (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }
    val weekHeaders = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM")

    val events = remember(selectedDate, hasPermission, selectedCalendarIds.toList()) {
        if (hasPermission) readDeviceCalendarEvents(context, selectedDate, selectedCalendarIds) else emptyList()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Calendario cuadrado con cabecera de días de la semana
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.05f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEach { dayName ->
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(firstDayOffset) {
                        Box(modifier = Modifier.aspectRatio(1f))
                    }
                    items(daysInMonth.size) { index ->
                        val date = daysInMonth[index]
                        val isSelected = date == selectedDate
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedDate = date },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Eventos de hoy",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (!hasPermission) {
            Button(onClick = { launcher.launch(Manifest.permission.READ_CALENDAR) }) {
                Text("Permitir lectura de calendario")
            }
        } else if (events.isEmpty()) {
            Text("No hay eventos registrados.", color = Color.Gray)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(events) { event ->
                    val timeStr = Instant.ofEpochMilli(event.startMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalTime()
                        .format(DateTimeFormatter.ofPattern("HH:mm"))
                    val eventColor = if (event.color != 0) Color(event.color) else MaterialTheme.colorScheme.primary

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Ligera barra vertical izquierda con el color del evento
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .fillMaxHeight()
                                    .background(eventColor)
                            )
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(timeStr, fontWeight = FontWeight.Bold, color = eventColor)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(event.title, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun fetchAvailableCalendars(context: Context): List<DeviceCalendarInfo> {
    val calendars = mutableListOf<DeviceCalendarInfo>()
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
        return calendars
    }
    val projection = arrayOf(
        CalendarContract.Calendars._ID,
        CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
        CalendarContract.Calendars.CALENDAR_COLOR
    )
    context.contentResolver.query(
        CalendarContract.Calendars.CONTENT_URI,
        projection,
        null,
        null,
        null
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            calendars.add(
                DeviceCalendarInfo(
                    id = cursor.getLong(0),
                    name = cursor.getString(1) ?: "Calendario",
                    color = cursor.getInt(2)
                )
            )
        }
    }
    return calendars
}

fun readDeviceCalendarEvents(context: Context, date: LocalDate, allowedCalendarIds: List<Long>): List<DeviceEvent> {
    if (allowedCalendarIds.isEmpty()) return emptyList()
    val startMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val endMillis = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val list = mutableListOf<DeviceEvent>()

    val idsPlaceholder = allowedCalendarIds.joinToString(",")
    val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} < ? AND ${CalendarContract.Events.CALENDAR_ID} IN ($idsPlaceholder)"

    context.contentResolver.query(
        CalendarContract.Events.CONTENT_URI,
        arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DISPLAY_COLOR
        ),
        selection,
        arrayOf(startMillis.toString(), endMillis.toString()),
        "${CalendarContract.Events.DTSTART} ASC"
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            list.add(
                DeviceEvent(
                    id = cursor.getLong(0),
                    title = cursor.getString(1) ?: "Evento sin título",
                    startMillis = cursor.getLong(2),
                    color = cursor.getInt(3)
                )
            )
        }
    }
    return list
}
