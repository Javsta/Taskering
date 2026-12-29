package com.javsta.taskering.ui.navigation

import android.content.Context
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import com.javsta.taskering.widget.requestTasksWidgetUpdate

private const val KEY_SOUND_URI = "notification_sound_uri"
private const val UI_PREFS_NAME = "taskering_ui_prefs"

sealed class BottomNavItem(val route: String, val icon: ImageVector) {
    data object Tasks : BottomNavItem("tasks", Icons.Default.TaskAlt)
    data object Calendar : BottomNavItem("calendar", Icons.Default.DateRange)
    data object Settings : BottomNavItem("settings", Icons.Default.Settings)
}

@Composable
fun MainAppScaffold(
    themeMode: Int,
    onThemeChange: (Int) -> Unit,
    useDynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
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
    // 0 = dd/MM/yyyy (default), 1 = yyyy/MM/dd, 2 = MM/dd/yyyy
    var dateFormatMode by remember {
        mutableIntStateOf(uiPrefs.getInt("date_format_mode", 0))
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
            enterTransition = {
                fadeIn(animationSpec = tween(220, delayMillis = 90)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(220, delayMillis = 90))
            },
            exitTransition = {
                fadeOut(animationSpec = tween(90))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220, delayMillis = 90)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(220, delayMillis = 90))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(90))
            },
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
                    dateFormatMode = dateFormatMode,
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
            composable(BottomNavItem.Settings.route) {
                SettingsScreen(
                    selectedTheme = themeMode,
                    onThemeSelected = onThemeChange,
                    useDynamicColor = useDynamicColor,
                    onDynamicColorChange = onDynamicColorChange,
                    selectedFirstDayOfWeek = firstDayOfWeek,
                    onFirstDayOfWeekSelected = { day ->
                        firstDayOfWeek = day
                        uiPrefs.edit().putInt(TaskRepository.KEY_FIRST_DAY_OF_WEEK, day).commit()
                        requestTasksWidgetUpdate(context)
                    },
                    selectedLanguage = languageMode,
                    onLanguageSelected = onLanguageChange,
                    selectedDateFormat = dateFormatMode,
                    onDateFormatSelected = { mode ->
                        dateFormatMode = mode
                        uiPrefs.edit().putInt("date_format_mode", mode).commit()
                        requestTasksWidgetUpdate(context)
                    },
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
```[cite: 16]

---

### `SettingsScreen.kt`

```kotlin
package com.javsta.taskering.ui.screen3_config

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.javsta.taskering.ui.screen2_cal.DeviceCalendarInfo
import com.javsta.taskering.ui.screen2_cal.fetchAvailableCalendars
import com.javsta.taskering.ui.theme.LocalStrings
import com.javsta.taskering.widget.requestTasksWidgetUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun Modifier.verticalScrollbar(
    scrollState: ScrollState,
    color: Color,
    width: Dp = 4.dp,
    endPadding: Dp = 4.dp
): Modifier = drawWithContent {
    drawContent()
    val maxScroll = scrollState.maxValue
    if (maxScroll > 0) {
        val viewportHeight = size.height
        val totalHeight = viewportHeight + maxScroll.toFloat()
        val thumbHeight = (viewportHeight * (viewportHeight / totalHeight))
            .coerceIn(36.dp.toPx(), viewportHeight)
        val scrollableTrack = (viewportHeight - thumbHeight).coerceAtLeast(1f)
        val thumbOffsetY = (scrollState.value.toFloat() / maxScroll.toFloat()) * scrollableTrack
        val widthPx = width.toPx()
        val xOffset = size.width - widthPx - endPadding.toPx()

        drawRoundRect(
            color = color.copy(alpha = 0.14f),
            topLeft = Offset(x = xOffset, y = 0f),
            size = Size(widthPx, viewportHeight),
            cornerRadius = CornerRadius(widthPx / 2f, widthPx / 2f)
        )
        drawRoundRect(
            color = color.copy(alpha = 0.65f),
            topLeft = Offset(x = xOffset, y = thumbOffsetY),
            size = Size(widthPx, thumbHeight),
            cornerRadius = CornerRadius(widthPx / 2f, widthPx / 2f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    selectedTheme: Int,
    onThemeSelected: (Int) -> Unit,
    useDynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    selectedFirstDayOfWeek: Int,
    onFirstDayOfWeekSelected: (Int) -> Unit,
    selectedLanguage: Int,
    onLanguageSelected: (Int) -> Unit,
    selectedDateFormat: Int,
    onDateFormatSelected: (Int) -> Unit,
    accentColors: List<Color>,
    selectedAccentIndex: Int,
    onAccentSelected: (Int) -> Unit,
    selectedSoundUri: String?,
    onSoundSelected: (String?) -> Unit,
    selectedSnoozeMinutes: Int,
    snoozeShowSheet: Boolean,
    onSnoozeConfigChanged: (Int, Boolean) -> Unit,
    selectedCalendarIds: MutableList<Long>,
    initializedCalendars: Boolean,
    onInitCalendars: (List<Long>) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val scrollState = rememberScrollState()

    var showSnoozeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDateFormatDialog by remember { mutableStateOf(false) }
    var showCalendarsDialog by remember { mutableStateOf(false) }
    var showWidgetConfigDialog by remember { mutableStateOf(false) }

    val themeSegments = remember(strings) {
        listOf(
            Pair(strings.themeAuto, 0),
            Pair(strings.themeDark, 2),
            Pair(strings.themeLight, 1)
        )
    }

    val firstDaySegments = remember(strings) {
        listOf(
            Pair(strings.sundayLabel, 0),
            Pair(strings.mondayLabel, 1)
        )
    }

    val languageOptions = remember(strings) {
        listOf(
            strings.languageDefault,
            strings.languageSpanish,
            strings.languageEnglish
        )
    }

    val dateFormatOptions = remember(strings) {
        val today = java.time.LocalDate.now()
        val dmy = today.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        val ymd = today.format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"))
        val mdy = today.format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy"))
        if (strings.isEnglish) {
            listOf(
                "$dmy (Day/Month/Year)",
                "$ymd (Year/Month/Day)",
                "$mdy (Month/Day/Year)"
            )
        } else {
            listOf(
                "$dmy (Día/Mes/Año)",
                "$ymd (Año/Mes/Día)",
                "$mdy (Mes/Día/Año)"
            )
        }
    }

    var availableCalendars by remember { mutableStateOf<List<DeviceCalendarInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { fetchAvailableCalendars(context) }
        availableCalendars = loaded
        if (!initializedCalendars && loaded.isNotEmpty()) {
            onInitCalendars(loaded.map { it.id })
        }
    }

    val defaultNotificationUri = remember {
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    var soundName by remember(strings) { mutableStateOf(strings.defaultNotificationSound) }
    LaunchedEffect(selectedSoundUri, strings) {
        soundName = withContext(Dispatchers.IO) {
            val activeUri = if (!selectedSoundUri.isNullOrEmpty()) Uri.parse(selectedSoundUri) else defaultNotificationUri
            if (activeUri != null) {
                RingtoneManager.getRingtone(context, activeUri)?.getTitle(context) ?: strings.defaultNotificationSound
            } else {
                strings.defaultNotificationSound
            }
        }
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            onSoundSelected(uri?.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScrollbar(
                scrollState = scrollState,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            .verticalScroll(scrollState)
            .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 22.dp)
    ) {
        Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        // Modo de pantalla: Automático / Oscuro / Claro
        Text(strings.appearanceTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            themeSegments.forEachIndexed { index, (label, modeValue) ->
                SegmentedButton(
                    selected = selectedTheme == modeValue,
                    onClick = { onThemeSelected(modeValue) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = themeSegments.size),
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Primer día de la semana: Domingo / Lunes
        Text(strings.firstDayOfWeekTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            firstDaySegments.forEachIndexed { index, (label, dayValue) ->
                SegmentedButton(
                    selected = selectedFirstDayOfWeek == dayValue,
                    onClick = { onFirstDayOfWeekSelected(dayValue) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = firstDaySegments.size),
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Sección Temas: interruptor de Color dinámico + 10 cuadros en 2 filas x 5 columnas
        Text(strings.themesColorTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onDynamicColorChange(!useDynamicColor) }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.dynamicColorLabel,
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(
                checked = useDynamicColor,
                onCheckedChange = onDynamicColorChange
            )
        }

        AnimatedVisibility(visible = !useDynamicColor) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                accentColors.chunked(5).forEachIndexed { rowIndex, rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowColors.forEachIndexed { colIndex, color ->
                            val globalIndex = rowIndex * 5 + colIndex
                            val isSelected = selectedAccentIndex == globalIndex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onAccentSelected(globalIndex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = strings.selectedThemeDesc,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Sonido de notificación
        Text(strings.notificationsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val currentUri = if (!selectedSoundUri.isNullOrEmpty()) Uri.parse(selectedSoundUri) else defaultNotificationUri
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, strings.notificationPickerTitle)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultNotificationUri)
                }
                ringtoneLauncher.launch(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(soundName)
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Apartado Posponer recordatorio (abre ventana de diálogo)
        Text(strings.snoozeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showSnoozeDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (snoozeShowSheet) {
                        strings.snoozeShowSheetOption
                    } else {
                        strings.snoozeDefaultSummary(selectedSnoozeMinutes)
                    }
                )
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Apartado Idioma (abre ventana de diálogo)
        Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showLanguageDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(languageOptions.getOrElse(selectedLanguage) { strings.languageDefault })
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Apartado Formato de fecha (abre ventana de diálogo)
        Text(strings.dateFormatTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showDateFormatDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dateFormatOptions.getOrElse(selectedDateFormat) { dateFormatOptions[0] })
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Apartado Calendarios (abre ventana de diálogo)
        Text(strings.calendarsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showCalendarsDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.selectCalendarsButton)
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Apartado Configuración de widget (abre ventana de diálogo)
        Text(
            text = "Widgets",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showWidgetConfigDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (strings.isEnglish) "Widget settings" else "Configuración de widget")
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }
        }
    }

    // Ventana para configurar Posponer recordatorio
    if (showSnoozeDialog) {
        var tempShowSheet by remember { mutableStateOf(snoozeShowSheet) }
        var tempMinutesText by remember { mutableStateOf(selectedSnoozeMinutes.toString()) }

        AlertDialog(
            onDismissRequest = { showSnoozeDialog = false },
            title = { Text(strings.snoozeDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { tempShowSheet = false }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        RadioButton(
                            selected = !tempShowSheet,
                            onClick = { tempShowSheet = false }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.snoozeDefaultOption, style = MaterialTheme.typography.bodyLarge)
                    }

                    if (!tempShowSheet) {
                        OutlinedTextField(
                            value = tempMinutesText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() } && input.length <= 4) {
                                    tempMinutesText = input
                                }
                            },
                            label = { Text(strings.snoozeMinutesLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, bottom = 6.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { tempShowSheet = true }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        RadioButton(
                            selected = tempShowSheet,
                            onClick = { tempShowSheet = true }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.snoozeShowSheetOption, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minutes = tempMinutesText.toIntOrNull()?.coerceIn(1, 1440) ?: 10
                        onSnoozeConfigChanged(minutes, tempShowSheet)
                        showSnoozeDialog = false
                    }
                ) {
                    Text(strings.acceptButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSnoozeDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    // Ventana para seleccionar Idioma
    if (showLanguageDialog) {
        var tempLanguage by remember { mutableIntStateOf(selectedLanguage) }

        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.languageTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    languageOptions.forEachIndexed { index, label ->
                        val isSelected = tempLanguage == index
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { tempLanguage = index }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { tempLanguage = index }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onLanguageSelected(tempLanguage)
                        showLanguageDialog = false
                    }
                ) {
                    Text(strings.acceptButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    // Ventana para seleccionar Formato de fecha
    if (showDateFormatDialog) {
        var tempDateFormat by remember { mutableIntStateOf(selectedDateFormat) }

        AlertDialog(
            onDismissRequest = { showDateFormatDialog = false },
            title = { Text(strings.dateFormatTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    dateFormatOptions.forEachIndexed { index, label ->
                        val isSelected = tempDateFormat == index
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { tempDateFormat = index }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { tempDateFormat = index }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDateFormatSelected(tempDateFormat)
                        showDateFormatDialog = false
                    }
                ) {
                    Text(strings.acceptButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateFormatDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    // Ventana para seleccionar Calendarios
    if (showCalendarsDialog) {
        val tempSelectedIds = remember {
            mutableStateListOf<Long>().apply { addAll(selectedCalendarIds) }
        }

        AlertDialog(
            onDismissRequest = { showCalendarsDialog = false },
            title = { Text(strings.calendarsTitle) },
            text = {
                if (availableCalendars.isEmpty()) {
                    Text(
                        text = strings.calendarPermissionHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableCalendars.forEach { cal ->
                            val isChecked = tempSelectedIds.contains(cal.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (isChecked) tempSelectedIds.remove(cal.id)
                                        else tempSelectedIds.add(cal.id)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            if (!tempSelectedIds.contains(cal.id)) tempSelectedIds.add(cal.id)
                                        } else {
                                            tempSelectedIds.remove(cal.id)
                                        }
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(Color(cal.color), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(cal.name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedCalendarIds.clear()
                        selectedCalendarIds.addAll(tempSelectedIds)
                        showCalendarsDialog = false
                    }
                ) {
                    Text(strings.acceptButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarsDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    // Ventana para configurar el Widget
    if (showWidgetConfigDialog) {
        val uiPrefs = remember(context) {
            context.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
        }
        var tempShowFuture by remember {
            mutableStateOf(uiPrefs.getBoolean("widget_tasks_show_future", true))
        }
        var tempBgOpacity by remember {
            mutableIntStateOf(uiPrefs.getInt("widget_tasks_bg_opacity", 100))
        }

        AlertDialog(
            onDismissRequest = { showWidgetConfigDialog = false },
            title = {
                Text(
                    text = if (strings.isEnglish) "Widget settings" else "Configuración de widget"
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { tempShowFuture = !tempShowFuture }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (strings.isEnglish) "Show future section" else "Mostrar sección Futuro",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = tempShowFuture,
                            onCheckedChange = { tempShowFuture = it }
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Background opacity" else "Opacidad del fondo",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "$tempBgOpacity%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = tempBgOpacity.toFloat(),
                            onValueChange = { tempBgOpacity = it.toInt() },
                            valueRange = 0f..100f
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        uiPrefs.edit()
                            .putBoolean("widget_tasks_show_future", tempShowFuture)
                            .putInt("widget_tasks_bg_opacity", tempBgOpacity)
                            .commit()
                        requestTasksWidgetUpdate(context)
                        showWidgetConfigDialog = false
                    }
                ) {
                    Text(strings.acceptButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWidgetConfigDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}
```[cite: 14]

---

### `TasksScreen.kt`

```kotlin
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
            dateFormatMode = dateFormatMode,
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
            dateFormatMode = dateFormatMode,
            onDismiss = { editingTask = null },
            onConfirm = { title, slots, repeatRule ->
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
    dateFormatMode: Int = 0,
    onCompleteToggle: () -> Unit,
    onImportantToggle: () -> Unit,
    onEditRequest: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val dateFormatter = remember(dateFormatMode) {
        val pattern = when (dateFormatMode) {
            1 -> "yyyy/MM/dd"
            2 -> "MM/dd/yyyy"
            else -> "dd/MM/yyyy"
        }
        DateTimeFormatter.ofPattern(pattern)
    }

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
                            val infiniteNext = entries
                                .filter { it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            val finiteSorted = entries
                                .filter { !it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))

                            val finiteToShow = when {
                                finiteSorted.isEmpty() -> emptyList()
                                finiteSorted.size == 1 -> listOf(finiteSorted.first())
                                else -> {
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
                                    "${entry.date.format(dateFormatter)} %02d:%02d".format(entry.time.hour, entry.time.minute)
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
    dateFormatMode: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (String, List<ReminderSlot>, RepeatRule?) -> Unit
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
                                            append("${nextDate.format(dateFormatter)} • %02d:%02d".format(infiniteRule.time.hour, infiniteRule.time.minute))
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
```[cite: 13]

---

### `TasksWidget.kt`

```kotlin
package com.javsta.taskering.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.javsta.taskering.MainActivity
import com.javsta.taskering.alarm.AlarmActionReceiver
import com.javsta.taskering.alarm.AlarmScheduler
import com.javsta.taskering.domain.TaskRepository
import com.javsta.taskering.domain.model.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val KEY_TASK_ID = ActionParameters.Key<Long>("task_id")
private val KEY_TARGET_DATE = ActionParameters.Key<String>("target_date")
private val KEY_REFRESH_TICK = longPreferencesKey("refresh_tick")

private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private val WIDGET_ACCENT_COLORS = listOf(
    Color(0xFF6750A4), // 0: Morado
    Color(0xFF1976D2), // 1: Azul
    Color(0xFF2E7D32), // 2: Verde
    Color(0xFFD32F2F), // 3: Rojo
    Color(0xFFEF6C00), // 4: Naranja
    Color(0xFFC2185B), // 5: Rosa
    Color(0xFF00838F), // 6: Turquesa
    Color(0xFFF9A825), // 7: Dorado / Ámbar
    Color(0xFF3949AB), // 8: Índigo
    Color(0xFF455A64)  // 9: Pizarra / Grafito
)

class TasksWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        TaskRepository.init(appContext)

        provideContent {
            val prefs = currentState<Preferences>()
            val refreshTick = prefs[KEY_REFRESH_TICK] ?: 0L

            val uiPrefs = appContext.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
            val showFuture = uiPrefs.getBoolean("widget_tasks_show_future", true)
            val bgOpacity = uiPrefs.getInt("widget_tasks_bg_opacity", 100).coerceIn(0, 100)
            val firstDayOfWeek = uiPrefs.getInt(TaskRepository.KEY_FIRST_DAY_OF_WEEK, 0)
            val themeMode = uiPrefs.getInt("theme_mode", 0)
            val useDynamicColor = uiPrefs.getBoolean("use_dynamic_color", false)
            val accentIndex = uiPrefs.getInt("accent_index", 0)
            val dateFormatMode = uiPrefs.getInt("date_format_mode", 0)
            val alpha = bgOpacity / 100f

            val systemDark = (appContext.resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            val isDark = when (themeMode) {
                1 -> false
                2 -> true
                else -> systemDark
            }

            val today = LocalDate.now()
            val allTasks = TaskRepository.tasks.toList()

            val todayTasks = allTasks.filter { task ->
                task.reminders.any { it.date == today } ||
                    (task.repeatRule?.isInfinite == true && (
                        task.repeatRule.matchesDate(today) ||
                            task.completedDates.contains(today)
                        ))
            }

            val futureTasks = if (showFuture) {
                allTasks.filter { task ->
                    task.reminders.any { it.date.isAfter(today) } ||
                        (task.repeatRule?.isInfinite == true &&
                            task.repeatRule.nextDateAfter(today).isAfter(today))
                }
            } else {
                emptyList()
            }

            val startDay = if (firstDayOfWeek == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
            val weekStart = today.with(TemporalAdjusters.previousOrSame(startDay))
            val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }
            val languageMode = uiPrefs.getInt("language_mode", 0)
            val isEnglish = when (languageMode) {
                1 -> false // Español
                2 -> true  // Inglés
                else -> Locale.getDefault().language != "es" // Predeterminado del sistema
            }

            GlanceTheme {
                TasksWidgetContent(
                    context = appContext,
                    today = today,
                    weekDays = weekDays,
                    todayTasks = todayTasks,
                    futureTasks = futureTasks,
                    showFuture = showFuture,
                    bgAlpha = alpha,
                    isEnglish = isEnglish,
                    isDark = isDark,
                    useDynamicColor = useDynamicColor,
                    accentIndex = accentIndex,
                    dateFormatMode = dateFormatMode,
                    refreshTick = refreshTick
                )
            }
        }
    }
}

@Composable
private fun TasksWidgetContent(
    context: Context,
    today: LocalDate,
    weekDays: List<LocalDate>,
    todayTasks: List<Task>,
    futureTasks: List<Task>,
    showFuture: Boolean,
    bgAlpha: Float,
    isEnglish: Boolean,
    isDark: Boolean,
    useDynamicColor: Boolean,
    accentIndex: Int,
    dateFormatMode: Int,
    refreshTick: Long
) {
    val dynamicScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val accent = WIDGET_ACCENT_COLORS.getOrElse(accentIndex) { WIDGET_ACCENT_COLORS[0] }
    val baseBg = dynamicScheme?.background ?: if (isDark) Color(0xFF1C1B1F) else Color(0xFFF7F7FA)
    val bgColor = baseBg.copy(alpha = bgAlpha)

    val primaryColor = dynamicScheme?.primary ?: accent
    val onPrimary = dynamicScheme?.onPrimary ?: Color.White
    val dayBoxBg = dynamicScheme?.surfaceContainerLow ?: if (isDark) Color(0xFF2B2930) else Color(0xFFFFFFFF)
    val taskCardBg = dynamicScheme?.surfaceContainerHigh ?: if (isDark) Color(0xFF2B2930) else Color(0xFFFFFFFF)
    val onSurface = dynamicScheme?.onSurface ?: if (isDark) Color(0xFFE6E1E5) else Color(0xFF1C1B1F)
    val mutedColor = dynamicScheme?.onSurfaceVariant ?: if (isDark) Color(0xFFACA8B3) else Color(0xFF6B6B6B)

    val uncheckedCircleBorder = if (isDark) Color(0xFF8A8494) else Color(0xFFB8B4C2)
    val uncheckedCircleBg = if (isDark) Color(0xFF3A3642) else Color(0xFFECEBF2)

    val locale = if (isEnglish) Locale.ENGLISH else Locale("es", "ES")

    val openMainIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(20.dp)
                .background(ColorProvider(bgColor))
                .padding(16.dp)
        ) {
            // Encabezado
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Taskering",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = ColorProvider(onSurface)
                    ),
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(openMainIntent))
                )
                Text(
                    text = today.month.getDisplayName(JavaTextStyle.SHORT, locale)
                        .replace(".", "")
                        .replaceFirstChar { it.uppercase() } + " ${today.year}",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = ColorProvider(mutedColor)
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            // Tira semanal
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                weekDays.forEach { date ->
                    val isToday = date == today
                    val cellBg = if (isToday) primaryColor else dayBoxBg
                    val dayTextColor = if (isToday) onPrimary else onSurface
                    val weekLabelColor = if (isToday) onPrimary else mutedColor

                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .padding(horizontal = 2.dp)
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(10.dp)
                                .background(ColorProvider(cellBg))
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale)
                                    .take(2)
                                    .uppercase(),
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    color = ColorProvider(weekLabelColor)
                                )
                            )
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = TextStyle(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = ColorProvider(dayTextColor)
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(12.dp))

            // Lista de tareas
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                item {
                    Text(
                        text = if (isEnglish) "Today (${todayTasks.size})" else "Hoy (${todayTasks.size})",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ColorProvider(primaryColor)
                        ),
                        modifier = GlanceModifier.padding(bottom = 6.dp)
                    )
                }

                if (todayTasks.isEmpty()) {
                    item {
                        Text(
                            text = if (isEnglish) "No tasks for today" else "Sin tareas para hoy",
                            style = TextStyle(fontSize = 12.sp, color = ColorProvider(mutedColor)),
                            modifier = GlanceModifier.padding(bottom = 8.dp)
                        )
                    }
                } else {
                    items(todayTasks, itemId = { it.id }) { task ->
                        val isDone = isTaskDoneForDate(task, today)
                        WidgetTaskRow(
                            context = context,
                            task = task,
                            today = today,
                            targetDate = today,
                            isDone = isDone,
                            isFuture = false,
                            cardBg = taskCardBg,
                            uncheckedBorder = uncheckedCircleBorder,
                            uncheckedBg = uncheckedCircleBg,
                            textColor = onSurface,
                            mutedColor = mutedColor,
                            dateFormatMode = dateFormatMode,
                            locale = locale
                        )
                    }
                }

                if (showFuture) {
                    item {
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Text(
                            text = if (isEnglish) "Future (${futureTasks.size})" else "Futuro (${futureTasks.size})",
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ColorProvider(primaryColor)
                            ),
                            modifier = GlanceModifier.padding(bottom = 6.dp)
                        )
                    }

                    if (futureTasks.isEmpty()) {
                        item {
                            Text(
                                text = if (isEnglish) "No upcoming tasks" else "Sin tareas futuras",
                                style = TextStyle(fontSize = 12.sp, color = ColorProvider(mutedColor)),
                                modifier = GlanceModifier.padding(bottom = 6.dp)
                            )
                        }
                    } else {
                        items(futureTasks.take(5), itemId = { 1_000_000L + it.id }) { task ->
                            val nextDate = if (task.repeatRule?.isInfinite == true) {
                                task.repeatRule.nextDateAfter(today)
                            } else {
                                task.reminders
                                    .filter { it.date.isAfter(today) }
                                    .minOfOrNull { it.date } ?: today
                            }
                            val isFutureDone = isTaskDoneForDate(task, nextDate)
                            WidgetTaskRow(
                                context = context,
                                task = task,
                                today = today,
                                targetDate = nextDate,
                                isDone = isFutureDone,
                                isFuture = true,
                                cardBg = taskCardBg,
                                uncheckedBorder = uncheckedCircleBorder,
                                uncheckedBg = uncheckedCircleBg,
                                textColor = onSurface,
                                mutedColor = mutedColor,
                                dateFormatMode = dateFormatMode,
                                locale = locale
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTaskRow(
    context: Context,
    task: Task,
    today: LocalDate,
    targetDate: LocalDate,
    isDone: Boolean,
    isFuture: Boolean,
    cardBg: Color,
    uncheckedBorder: Color,
    uncheckedBg: Color,
    textColor: Color,
    mutedColor: Color,
    dateFormatMode: Int,
    locale: Locale
) {
    val openEditIntent = Intent(context, MainActivity::class.java).apply {
        putExtra("OPEN_EDIT_TASK_ID", task.id)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val subText = if (isFuture) {
        val nextSlot = task.reminders
            .filter { it.date.isAfter(today) }
            .minByOrNull { it.date.atTime(it.time) }
        val pattern = when (dateFormatMode) {
            1 -> "yyyy/MM/dd"
            2 -> "MM/dd/yyyy"
            else -> "dd/MM/yyyy"
        }
        val dateFormatter = DateTimeFormatter.ofPattern(pattern, locale)
        when {
            nextSlot != null -> "${nextSlot.date.format(dateFormatter)} · ${nextSlot.time.toString().take(5)}"
            task.repeatRule?.isInfinite == true -> {
                val nextDate = task.repeatRule.nextDateAfter(today)
                "${nextDate.format(dateFormatter)} · ${task.repeatRule.time.toString().take(5)}"
            }
            else -> ""
        }
    } else {
        val todayTimes = task.reminders
            .filter { it.date == today }
            .sortedBy { it.time }
            .map { it.time.toString().take(5) }
            .toMutableList()
        val rule = task.repeatRule
        if (rule?.isInfinite == true && rule.matchesDate(today)) {
            val ruleTime = rule.time.toString().take(5)
            if (!todayTimes.contains(ruleTime)) todayTimes.add(ruleTime)
        }
        todayTimes.joinToString(" · ")
    }

    val toggleAction = actionRunCallback<ToggleTaskCompleteAction>(
        actionParametersOf(
            KEY_TASK_ID to task.id,
            KEY_TARGET_DATE to targetDate.toString()
        )
    )

    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(12.dp)
                .background(ColorProvider(cardBg))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(26.dp)
                    .cornerRadius(13.dp)
                    .background(ColorProvider(if (isDone) Color(0xFF4CAF50) else uncheckedBorder))
                    .padding(if (isDone) 0.dp else 1.5.dp)
                    .clickable(toggleAction),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Text(
                        text = "✓",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = ColorProvider(Color.White)
                        ),
                        modifier = GlanceModifier.clickable(toggleAction)
                    )
                } else {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .cornerRadius(11.dp)
                            .background(ColorProvider(uncheckedBg))
                            .clickable(toggleAction)
                    ) {}
                }
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openEditIntent))
            ) {
                Text(
                    text = task.title,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = ColorProvider(if (isDone) mutedColor else textColor),
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 1
                )
                if (subText.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = subText,
                        style = TextStyle(
                            fontSize = 11.sp,
                            color = ColorProvider(mutedColor)
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun isTaskDoneForDate(task: Task, date: LocalDate): Boolean {
    val rule = task.repeatRule
    return if (rule?.isInfinite == true) {
        val infiniteApplies = rule.matchesDate(date)
        val dayNormalSlots = task.reminders.filter { slot ->
            slot.date == date && !(infiniteApplies && slot.time == rule.time)
        }
        val normalDone = dayNormalSlots.isEmpty() || dayNormalSlots.all { it.isDone }
        if (infiniteApplies) {
            task.completedDates.contains(date) && normalDone
        } else {
            dayNormalSlots.isNotEmpty() && normalDone
        }
    } else {
        val daySlots = task.reminders.filter { it.date == date }
        daySlots.isNotEmpty() && daySlots.all { it.isDone }
    }
}

class ToggleTaskCompleteAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        val taskId = parameters[KEY_TASK_ID] ?: return
        val targetDate = parameters[KEY_TARGET_DATE]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.now()

        val updated = TaskRepository.toggleTaskCompleteForDate(appContext, taskId, targetDate)
        if (updated != null) {
            AlarmScheduler.cancelTaskAlarms(appContext, updated)
            if (!updated.isCompleted) {
                val prefs = appContext.getSharedPreferences(
                    AlarmActionReceiver.PREFS_NAME,
                    Context.MODE_PRIVATE
                )
                val soundUri = prefs.getString("notification_sound_uri", null)
                AlarmScheduler.scheduleTaskAlarms(appContext, updated, soundUri)
            }
        }

        updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[KEY_REFRESH_TICK] = System.currentTimeMillis()
        }
        TasksWidget().update(appContext, glanceId)
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}

fun requestTasksWidgetUpdate(context: Context) {
    val appContext = context.applicationContext
    widgetUpdateScope.launch {
        val manager = GlanceAppWidgetManager(appContext)
        val glanceIds = manager.getGlanceIds(TasksWidget::class.java)
        val now = System.currentTimeMillis()
        val widget = TasksWidget()
        glanceIds.forEach { glanceId ->
            updateAppWidgetState(appContext, glanceId) { prefs ->
                prefs[KEY_REFRESH_TICK] = now
            }
            widget.update(appContext, glanceId)
        }
    }
}
