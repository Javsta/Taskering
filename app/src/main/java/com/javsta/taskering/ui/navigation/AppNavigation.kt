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

sealed class BottomNavItem(val route: String, val icon: ImageVector) {
    data object Tasks : BottomNavItem("tasks", Icons.Default.TaskAlt)
    data object Calendar : BottomNavItem("calendar", Icons.Default.DateRange)
    data object Settings : BottomNavItem("settings", Icons.Default.Settings)
}

@Composable
fun MainAppScaffold(
    themeMode: Int,
    onThemeChange: (Int) -> Unit,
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
                    editTaskIdFromNotification = editTaskIdFromNotification,
                    onEditTaskHandled = onEditTaskHandled
                )
            }
            composable(BottomNavItem.Calendar.route) {
                CalendarScreen(
                    selectedCalendarIds = selectedCalendarIds,
                    initializedCalendars = initializedCalendars,
                    onInitCalendars = initCalendars
                )
            }
            composable(BottomNavItem.Settings.route) {
                SettingsScreen(
                    selectedTheme = themeMode,
                    onThemeSelected = onThemeChange,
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
```[cite: 8]

---

### 2. `AlarmScheduler.kt` (menos asignaciones al cancelar alarmas)

```kotlin
package com.javsta.taskering.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.javsta.taskering.domain.model.Task
import java.time.ZoneId
import java.util.Locale

object AlarmScheduler {
    private const val MAX_SCHEDULED_PER_TASK = 30

    fun scheduleTaskAlarms(
        context: Context,
        task: Task,
        soundUriString: String?,
        isEnglish: Boolean = Locale.getDefault().language != "es"
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        val upcomingSlots = task.reminders
            .asSequence()
            .filter { !it.isDone }
            .map { slot ->
                val triggerMillis = slot.date.atTime(slot.time)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                slot to triggerMillis
            }
            .filter { (_, triggerMillis) -> triggerMillis > nowMillis }
            .sortedBy { (_, triggerMillis) -> triggerMillis }
            .take(MAX_SCHEDULED_PER_TASK)

        for ((slot, triggerMillis) in upcomingSlots) {
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("TASK_ID", task.id)
                putExtra("TASK_TITLE", task.title)
                putExtra("ALARM_ID", slot.id)
                putExtra("SOUND_URI", soundUriString)
                putExtra("IS_ENGLISH", isEnglish)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                slot.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        }
    }

    fun cancelTaskAlarms(context: Context, task: Task) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val baseIntent = Intent(context, AlarmReceiver::class.java)
        task.reminders.forEach { slot ->
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                slot.id,
                baseIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
```[cite: 7]

---

### 3. `CalendarScreen.kt` (evita recomposiciones y asignaciones extra)

Solo reemplaza estas líneas dentro de `CalendarScreen` (líneas de `calendarIdsKey`):

```kotlin
    val calendarIdsKey by remember {
        derivedStateOf { selectedCalendarIds.toSet() }
    }
```[cite: 12]

---

### 4. `build.gradle.kts` (sin dependencia sin uso)

Elimina esta línea del bloque `dependencies`:
```kotlin
    implementation("androidx.datastore:datastore-preferences:1.1.1")
```[cite: 11]

---

### 5. `gradle.properties` (compilación más rápida en CI)

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
org.gradle.caching=true
org.gradle.parallel=true
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```[cite: 13]

---

### Nota rápida sobre `AlarmReceiver.kt`
En Android 8+, el canal `taskering_alarms_v2` guarda el sonido de notificación la primera vez que se crea[cite: 6]. Si en algún momento notas que al cambiar el tono en Configuración no cambia el sonido de la alerta, se puede resolver creando el canal con el sonido actualizado o usando un `channelId` por tono (o dejando que el usuario elija el sonido desde los ajustes de notificación del sistema).
