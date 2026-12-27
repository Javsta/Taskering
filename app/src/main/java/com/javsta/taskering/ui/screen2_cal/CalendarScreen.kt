package com.javsta.taskering.ui.screen2_cal

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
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
import com.javsta.taskering.ui.theme.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.*
import java.time.format.DateTimeFormatter

data class DeviceCalendarInfo(val id: Long, val name: String, val color: Int)
data class DeviceEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val isAllDay: Boolean,
    val color: Int
)

private data class MonthCalendarData(
    val eventsByDay: Map<Int, List<DeviceEvent>> = emptyMap(),
    val colorsByDay: Map<Int, List<Int>> = emptyMap()
)

@Composable
fun CalendarScreen(
    selectedCalendarIds: List<Long>,
    initializedCalendars: Boolean,
    onInitCalendars: (List<Long>) -> Unit,
    firstDayOfWeek: Int = 0 // 0 = Domingo, 1 = Lunes
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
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
            val allCals = withContext(Dispatchers.IO) { fetchAvailableCalendars(context) }
            onInitCalendars(allCals.map { it.id })
        }
    }

    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }

    val weekHeaders = remember(strings, firstDayOfWeek) {
        if (firstDayOfWeek == 1) strings.weekHeadersMonday else strings.weekHeadersSunday
    }

    val firstDayOffset = remember(currentMonth, firstDayOfWeek) {
        val dowValue = currentMonth.atDay(1).dayOfWeek.value // 1=Lunes .. 7=Domingo
        if (firstDayOfWeek == 1) dowValue - 1 else dowValue % 7
    }

    val daysInMonth = remember(currentMonth) {
        (1..currentMonth.lengthOfMonth()).map { currentMonth.atDay(it) }
    }

    val calendarIdsKey by remember {
        derivedStateOf { selectedCalendarIds.toSet() }
    }
    val monthFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", strings.locale)
    }

    var monthData by remember { mutableStateOf(MonthCalendarData()) }

    LaunchedEffect(currentMonth, hasPermission, calendarIdsKey) {
        monthData = if (hasPermission && calendarIdsKey.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                fetchMonthCalendarData(context, currentMonth, calendarIdsKey)
            }
        } else {
            MonthCalendarData()
        }
    }

    LaunchedEffect(monthData, hasPermission) {
        if (hasPermission && monthData.eventsByDay.isNotEmpty()) {
            val prefs = context.getSharedPreferences(
                com.javsta.taskering.alarm.AlarmActionReceiver.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val soundUri = prefs.getString("notification_sound_uri", null)
            val allMonthEvents = monthData.eventsByDay.values.flatten()
            withContext(Dispatchers.IO) {
                com.javsta.taskering.alarm.CalendarEventScheduler.scheduleEvents(
                    context = context,
                    events = allMonthEvents,
                    soundUriString = soundUri,
                    isEnglish = strings.isEnglish
                )
            }
        }
    }
    val selectedMonth = remember(selectedDate) { YearMonth.from(selectedDate) }
    var events by remember { mutableStateOf<List<DeviceEvent>>(emptyList()) }

    LaunchedEffect(selectedDate, selectedMonth, currentMonth, monthData, hasPermission, calendarIdsKey) {
        events = if (!hasPermission || calendarIdsKey.isEmpty()) {
            emptyList()
        } else if (selectedMonth == currentMonth) {
            monthData.eventsByDay[selectedDate.dayOfMonth].orEmpty()
        } else {
            withContext(Dispatchers.IO) {
                fetchMonthCalendarData(context, selectedMonth, calendarIdsKey)
                    .eventsByDay[selectedDate.dayOfMonth]
                    .orEmpty()
            }
        }
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val zoneId = remember { ZoneId.systemDefault() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            shape = CircleShape
                        )
                        .clickable { currentMonth = currentMonth.minusMonths(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = if (strings.isEnglish) "Previous month" else "Mes anterior",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            shape = CircleShape
                        )
                        .clickable { currentMonth = currentMonth.plusMonths(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = if (strings.isEnglish) "Next month" else "Mes siguiente",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = currentMonth.format(monthFormatter).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = {
                val now = LocalDate.now()
                selectedDate = now
                currentMonth = YearMonth.from(now)
            }) {
                Icon(
                    imageVector = Icons.Default.Today,
                    contentDescription = strings.goToTodayDesc,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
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
                                val cellIndex = row * 7 + col
                                val dayIndex = cellIndex - firstDayOffset
                                if (dayIndex < 0 || dayIndex >= daysInMonth.size) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val date = daysInMonth[dayIndex]
                                    val isSelected = date == selectedDate
                                    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
                                    val dayColors = monthData.colorsByDay[date.dayOfMonth].orEmpty()

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable { selectedDate = date },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            color = when {
                                                isSelected -> Color.White
                                                isSunday -> Color(0xFFD32F2F)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.height(6.dp)
                                        ) {
                                            dayColors.forEach { rawColor ->
                                                val dotColor = if (rawColor != 0) Color(rawColor) else MaterialTheme.colorScheme.primary
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                        .then(
                                                            if (isSelected) Modifier.border(0.5.dp, Color.White, CircleShape)
                                                            else Modifier
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = strings.eventsTodayTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (!hasPermission) {
            Button(onClick = { launcher.launch(Manifest.permission.READ_CALENDAR) }) {
                Text(strings.allowCalendarPermission)
            }
        } else if (events.isEmpty()) {
            Text(strings.noEventsRegistered, color = Color.Gray)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(events, key = { "${it.id}_${it.startMillis}" }) { event ->
                    val timeStr = remember(event.startMillis, event.isAllDay, strings.allDayLabel) {
                        if (event.isAllDay) {
                            strings.allDayLabel
                        } else {
                            Instant.ofEpochMilli(event.startMillis)
                                .atZone(zoneId)
                                .toLocalTime()
                                .format(timeFormatter)
                        }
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
                    name = cursor.getString(1) ?: "Calendar",
                    color = cursor.getInt(2)
                )
            )
        }
    }
    return calendars
}

private fun fetchMonthCalendarData(
    context: Context,
    yearMonth: YearMonth,
    allowedCalendarIds: Set<Long>
): MonthCalendarData {
    if (allowedCalendarIds.isEmpty()) return MonthCalendarData()

    val zone = ZoneId.systemDefault()
    val queryStart = yearMonth.atDay(1).minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val queryEnd = yearMonth.plusMonths(1).atDay(1).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, queryStart)
    ContentUris.appendId(builder, queryEnd)

    val eventsMap = mutableMapOf<Int, MutableList<DeviceEvent>>()
    val colorsMap = mutableMapOf<Int, MutableList<Int>>()

    val projection = arrayOf(
        CalendarContract.Instances.EVENT_ID,
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.DISPLAY_COLOR
    )

    val placeholders = allowedCalendarIds.joinToString(",") { "?" }
    val selection = "${CalendarContract.Instances.CALENDAR_ID} IN ($placeholders)"
    val selectionArgs = allowedCalendarIds.map { it.toString() }.toTypedArray()

    context.contentResolver.query(
        builder.build(),
        projection,
        selection,
        selectionArgs,
        "${CalendarContract.Instances.BEGIN} ASC"
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val begin = cursor.getLong(2)
            val isAllDay = cursor.getInt(3) == 1
            val color = cursor.getInt(4)
            val eventDate = if (isAllDay) {
                Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
            } else {
                Instant.ofEpochMilli(begin).atZone(zone).toLocalDate()
            }

            if (YearMonth.from(eventDate) == yearMonth) {
                val day = eventDate.dayOfMonth
                eventsMap.getOrPut(day) { mutableListOf() }.add(
                    DeviceEvent(
                        id = cursor.getLong(0),
                        title = cursor.getString(1) ?: "Untitled event",
                        startMillis = begin,
                        isAllDay = isAllDay,
                        color = color
                    )
                )
                val colorList = colorsMap.getOrPut(day) { mutableListOf() }
                if (colorList.size < 3) {
                    colorList.add(color)
                }
            }
        }
    }
    return MonthCalendarData(eventsByDay = eventsMap, colorsByDay = colorsMap)
}
