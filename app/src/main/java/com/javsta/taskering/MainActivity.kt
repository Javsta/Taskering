package com.javsta.taskering

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.javsta.taskering.domain.TaskRepository
import com.javsta.taskering.ui.navigation.MainAppScaffold
import com.javsta.taskering.ui.theme.EnglishStrings
import com.javsta.taskering.ui.theme.LocalStrings
import com.javsta.taskering.ui.theme.SpanishStrings
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var pendingEditTaskId by mutableStateOf<Long?>(null)

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        TaskRepository.init(applicationContext)
        handleNotificationIntent(intent)

        val uiPrefs = getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
        val firstLaunchDone = uiPrefs.getBoolean("first_launch_permissions_requested", false)
        if (!firstLaunchDone) {
            uiPrefs.edit().putBoolean("first_launch_permissions_requested", true).apply()
            requestInitialPermissions()
        }

        setContent {
            var themeMode by remember { mutableIntStateOf(uiPrefs.getInt("theme_mode", 0)) }
            var useDynamicColor by remember { mutableStateOf(uiPrefs.getBoolean("use_dynamic_color", false)) }
            var languageMode by remember { mutableIntStateOf(uiPrefs.getInt("language_mode", 0)) }
            var selectedAccentIndex by remember { mutableIntStateOf(uiPrefs.getInt("accent_index", 0)) }

            val activeStrings = remember(languageMode) {
                when (languageMode) {
                    1 -> SpanishStrings
                    2 -> EnglishStrings
                    else -> {
                        if (Locale.getDefault().language == "es") SpanishStrings else EnglishStrings
                    }
                }
            }

            val accentColors = listOf(
                Color(0xFF6750A4), // 0: Morado (Predeterminado)
                Color(0xFF1976D2), // 1: Azul
                Color(0xFF2E7D32), // 2: Verde
                Color(0xFFD32F2F), // 3: Rojo
                Color(0xFFEF6C00), // 4: Naranja
                Color(0xFFC2185B), // 5: Rosa
                Color(0xFF00838F), // 6: Turquesa
                Color(0xFFF9A825), // 7: Dorado / Ámbar
                Color(0xFF3949AB), // 8: Índigo (Recomendado)
                Color(0xFF455A64)  // 9: Pizarra / Grafito (Recomendado)
            )
            val activeAccent = accentColors.getOrElse(selectedAccentIndex) { accentColors[0] }

            val darkTheme = when (themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            val colorScheme = when {
                useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    if (darkTheme) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
                }
                darkTheme -> {
                    darkColorScheme(
                        primary = activeAccent,
                        onPrimary = Color.White,
                        primaryContainer = activeAccent.copy(alpha = 0.28f),
                        onPrimaryContainer = Color.White,
                        secondary = activeAccent,
                        secondaryContainer = activeAccent.copy(alpha = 0.22f)
                    )
                }
                else -> {
                    lightColorScheme(
                        primary = activeAccent,
                        onPrimary = Color.White,
                        primaryContainer = activeAccent.copy(alpha = 0.16f),
                        onPrimaryContainer = activeAccent,
                        secondary = activeAccent,
                        secondaryContainer = activeAccent.copy(alpha = 0.14f)
                    )
                }
            }

            CompositionLocalProvider(LocalStrings provides activeStrings) {
                MaterialTheme(colorScheme = colorScheme) {
                    MainAppScaffold(
                        themeMode = themeMode,
                        onThemeChange = {
                            themeMode = it
                            uiPrefs.edit().putInt("theme_mode", it).commit()
                            com.javsta.taskering.widget.requestTasksWidgetUpdate(this@MainActivity)
                        },
                        useDynamicColor = useDynamicColor,
                        onDynamicColorChange = {
                            useDynamicColor = it
                            uiPrefs.edit().putBoolean("use_dynamic_color", it).commit()
                            com.javsta.taskering.widget.requestTasksWidgetUpdate(this@MainActivity)
                        },
                        languageMode = languageMode,
                        onLanguageChange = {
                            languageMode = it
                            uiPrefs.edit().putInt("language_mode", it).commit()
                            com.javsta.taskering.widget.requestTasksWidgetUpdate(this@MainActivity)
                        },
                        accentColors = accentColors,
                        selectedAccentIndex = selectedAccentIndex,
                        onAccentSelected = {
                            selectedAccentIndex = it
                            uiPrefs.edit().putInt("accent_index", it).commit()
                            com.javsta.taskering.widget.requestTasksWidgetUpdate(this@MainActivity)
                        },
                        editTaskIdFromNotification = pendingEditTaskId,
                        onEditTaskHandled = { pendingEditTaskId = null }
                    )
                }
            }
        }
    }

    private fun requestInitialPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsToRequest.add(Manifest.permission.READ_CALENDAR)
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        TaskRepository.cleanupPreviousDayCompleted(applicationContext)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val taskId = intent?.getLongExtra("OPEN_EDIT_TASK_ID", -1L) ?: -1L
        if (taskId != -1L) {
            pendingEditTaskId = taskId
            val alarmId = intent?.getIntExtra("NOTIFICATION_ALARM_ID", -1) ?: -1
            if (alarmId != -1) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(alarmId)
            }
            intent?.removeExtra("OPEN_EDIT_TASK_ID")
        }
    }
}
```[cite: 13]

---

### 2. `TasksWidget.kt`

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
            // Al leer refresh_tick dentro de provideContent, Glance recompondrá
            // TODO el widget cada vez que cambiemos esta clave.
            val prefs = currentState<Preferences>()
            val refreshTick = prefs[KEY_REFRESH_TICK] ?: 0L

            val uiPrefs = appContext.getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)
            val showFuture = uiPrefs.getBoolean("widget_tasks_show_future", true)
            val bgOpacity = uiPrefs.getInt("widget_tasks_bg_opacity", 100).coerceIn(0, 100)
            val firstDayOfWeek = uiPrefs.getInt(TaskRepository.KEY_FIRST_DAY_OF_WEEK, 0)
            val themeMode = uiPrefs.getInt("theme_mode", 0)
            val useDynamicColor = uiPrefs.getBoolean("use_dynamic_color", false)
            val accentIndex = uiPrefs.getInt("accent_index", 0)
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
        val dateFormatter = DateTimeFormatter.ofPattern("d MMM", locale)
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
            // Se aplica clickable tanto al Box exterior como al interior para que
            // al desmarcar la palomita (Text) nunca se pierda el toque.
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

        // Forzamos la recomposición del estado de Glance de inmediato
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
