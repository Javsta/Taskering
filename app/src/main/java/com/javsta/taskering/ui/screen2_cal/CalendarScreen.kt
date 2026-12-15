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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.time.*
import java.time.format.DateTimeFormatter

data class DeviceEvent(val id: Long, val title: String, val startMillis: Long)

@Composable
fun CalendarScreen() {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }

    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val currentMonth = YearMonth.from(selectedDate)
    val daysInMonth = (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }

    val events = remember(selectedDate, hasPermission) {
        if (hasPermission) readDeviceCalendarEvents(context, selectedDate) else emptyList()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Calendario cuadrado superior
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f),
            shape = RoundedCornerShape(16.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.padding(12.dp)
            ) {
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

        Spacer(modifier = Modifier.height(16.dp))
        Text("Eventos del calendario (${selectedDate})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        if (!hasPermission) {
            Button(onClick = { launcher.launch(Manifest.permission.READ_CALENDAR) }) {
                Text("Permitir lectura de calendario")
            }
        } else if (events.isEmpty()) {
            Text("No hay eventos registrados para este día.", color = Color.Gray)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(events) { event ->
                    val timeStr = Instant.ofEpochMilli(event.startMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalTime()
                        .format(DateTimeFormatter.ofPattern("HH:mm"))
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(timeStr, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(event.title)
                        }
                    }
                }
            }
        }
    }
}

fun readDeviceCalendarEvents(context: Context, date: LocalDate): List<DeviceEvent> {
    val startMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val endMillis = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val list = mutableListOf<DeviceEvent>()

    context.contentResolver.query(
        CalendarContract.Events.CONTENT_URI,
        arrayOf(CalendarContract.Events._ID, CalendarContract.Events.TITLE, CalendarContract.Events.DTSTART),
        "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} < ?",
        arrayOf(startMillis.toString(), endMillis.toString()),
        "${CalendarContract.Events.DTSTART} ASC"
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            list.add(
                DeviceEvent(
                    id = cursor.getLong(0),
                    title = cursor.getString(1) ?: "Evento sin título",
                    startMillis = cursor.getLong(2)
                )
            )
        }
    }
    return list
}
