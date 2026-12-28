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

    var widgetShowFuture by remember {
        mutableStateOf(uiPrefs.getBoolean("widget_tasks_show_future", true))
    }
    var widgetBgOpacity by remember {
        mutableIntStateOf(uiPrefs.getInt("widget_tasks_bg_opacity", 100))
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
                    onInitCalendars = initCalendars,
                    onOpenTasksWidgetSettings = {
                        navController.navigate("widget_tasks_settings")
                    }
                )
            }
            composable("widget_tasks_settings") {
                com.javsta.taskering.ui.screen3_config.TasksWidgetSettingsScreen(
                    showFuture = widgetShowFuture,
                    onShowFutureChange = { value ->
                        widgetShowFuture = value
                        uiPrefs.edit().putBoolean("widget_tasks_show_future", value).apply()
                        com.javsta.taskering.widget.requestTasksWidgetUpdate(context)
                    },
                    bgOpacity = widgetBgOpacity,
                    onBgOpacityChange = { value ->
                        widgetBgOpacity = value
                        uiPrefs.edit().putInt("widget_tasks_bg_opacity", value).apply()
                        com.javsta.taskering.widget.requestTasksWidgetUpdate(context)
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        } {
            composable(BottomNavItem.Settings.route) {
                SettingsScreen(
                    selectedTheme = themeMode,
                    onThemeSelected = onThemeChange,
                    useDynamicColor = useDynamicColor,
                    onDynamicColorChange = onDynamicColorChange,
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
                    onInitCalendars = initCalendars,
                    onOpenTasksWidgetSettings = {
                        navController.navigate("widget_tasks_settings")
                    }
                )
            }
            composable("widget_tasks_settings") {
                com.javsta.taskering.ui.screen3_config.TasksWidgetSettingsScreen(
                    showFuture = widgetShowFuture,
                    onShowFutureChange = { value ->
                        widgetShowFuture = value
                        uiPrefs.edit().putBoolean("widget_tasks_show_future", value).apply()
                        com.javsta.taskering.widget.requestTasksWidgetUpdate(context)
                    },
                    bgOpacity = widgetBgOpacity,
                    onBgOpacityChange = { value ->
                        widgetBgOpacity = value
                        uiPrefs.edit().putInt("widget_tasks_bg_opacity", value).apply()
                        com.javsta.taskering.widget.requestTasksWidgetUpdate(context)
                    },
                    onBack = { navController.popBackStack() }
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
