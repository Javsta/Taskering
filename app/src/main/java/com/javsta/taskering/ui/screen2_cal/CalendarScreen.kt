package com.javsta.taskering.ui.screen2_cal

import android.Manifest
import android.content.ContentUris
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Today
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
import java.util.Locale

data class DeviceCalendarInfo(val id: Long, val name: String, val color: Int)
data class DeviceEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val isAllDay: Boolean,
    val color: Int
)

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

    val today = LocalDate.now()
    var selectedDate by remember { mutableStateOf(today) }
    val currentMonth = YearMonth.from(selectedDate)
    val firstDayOffset = currentMonth.atDay(1).dayOfWeek.value - 1
    val daysInMonth = (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }
    val weekHeaders = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM")

    // Estado explícito para forzar recomposición cada vez que cambia la lista de calendarios seleccionados
    val activeIds = selectedCalendarIds.toSet()

    val daysWithEvents = remember(currentMonth, hasPermission, activeIds) {
        if (hasPermission) fetchDaysWithEventsInMonth(context, currentMonth, activeIds) else emptySet()
    }

    val events = remember(selectedDate, hasPermission, activeIds) {
        if (hasPermission) readDeviceCalendarEvents(context, selectedDate, activeIds) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Encabezado con mes/año y botón de volver a hoy SIEMPRE visible
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es", "ES"))).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { selectedDate = LocalDate.now() }) {
                Icon(
                    imageVector = Icons.Default.Today,
                    contentDescription = "Ir a hoy",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Calendario cuadrado con puntos debajo de los días con eventos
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
                        val hasEvents = daysWithEvents.contains(date.dayOfMonth)

                        Column(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedDate = date },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (hasEvents) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(5.dp))
                            }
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
                items(events, key = { "${it.id}_${it.startMillis}" }) { event ->
                    val timeStr = if (event.isAllDay) {
                        "Todo el día"
                    } else {
                        Instant.ofEpochMilli(event.startMillis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalTime()
                            .format(DateTimeFormatter.ofPattern("HH:mm"))
                    }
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
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .fillMaxHeight()
                                    .background(eventColor)
                            )
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .weight(1f)
                            ) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = eventColor
                                )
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

fun fetchDaysWithEventsInMonth(
    context: Context,
    yearMonth: YearMonth,
    allowedCalendarIds: Set<Long>
): Set<Int> {
    if (allowedCalendarIds.isEmpty()) return emptySet()

    // Ampliamos 1 día antes y después para capturar eventos de todo el día almacenados en UTC
    val queryStart = yearMonth.atDay(1).minusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val queryEnd = yearMonth.plusMonths(1).atDay(1).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, queryStart)
    ContentUris.appendId(builder, queryEnd)

    val daysSet = mutableSetOf<Int>()
    val projection = arrayOf(
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.CALENDAR_ID
    )

    context.contentResolver.query(
        builder.build(),
        projection,
        null,
        null,
        null
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val calId = cursor.getLong(3)
            if (!allowedCalendarIds.contains(calId)) continue

            val begin = cursor.getLong(0)
            val isAllDay = cursor.getInt(2) == 1
            val eventDate = if (isAllDay) {
                Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
            } else {
                Instant.ofEpochMilli(begin).atZone(ZoneId.systemDefault()).toLocalDate()
            }

            if (YearMonth.from(eventDate) == yearMonth) {
                daysSet.add(eventDate.dayOfMonth)
            }
        }
    }
    return daysSet
}

fun readDeviceCalendarEvents(
    context: Context,
    date: LocalDate,
    allowedCalendarIds: Set<Long>
): List<DeviceEvent> {
    if (allowedCalendarIds.isEmpty()) return emptyList()

    // Rango amplio de 24h previas y posteriores para filtrar con precisión tanto eventos locales como UTC (todo el día)
    val queryStart = date.minusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val queryEnd = date.plusDays(2).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, queryStart)
    ContentUris.appendId(builder, queryEnd)

    val list = mutableListOf<DeviceEvent>()
    val projection = arrayOf(
        CalendarContract.Instances.EVENT_ID,
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.DISPLAY_COLOR,
        CalendarContract.Instances.CALENDAR_ID
    )

    context.contentResolver.query(
        builder.build(),
        projection,
        null,
        null,
        "${CalendarContract.Instances.BEGIN} ASC"
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val calId = cursor.getLong(5)
            if (!allowedCalendarIds.contains(calId)) continue

            val begin = cursor.getLong(2)
            val isAllDay = cursor.getInt(3) == 1
            val eventDate = if (isAllDay) {
                Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
            } else {
                Instant.ofEpochMilli(begin).atZone(ZoneId.systemDefault()).toLocalDate()
            }

            if (eventDate == date) {
                list.add(
                    DeviceEvent(
                        id = cursor.getLong(0),
                        title = cursor.getString(1) ?: "Evento sin título",
                        startMillis = begin,
                        isAllDay = isAllDay,
                        color = cursor.getInt(4)
                    )
                )
            }
        }
    }
    return list
}
