package com.javsta.taskering

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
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
import com.javsta.taskering.domain.TaskRepository
import com.javsta.taskering.ui.navigation.MainAppScaffold
import com.javsta.taskering.ui.theme.EnglishStrings
import com.javsta.taskering.ui.theme.LocalStrings
import com.javsta.taskering.ui.theme.SpanishStrings
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var pendingEditTaskId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        TaskRepository.init(applicationContext)
        handleNotificationIntent(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val requestPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
            requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val uiPrefs = getSharedPreferences("taskering_ui_prefs", Context.MODE_PRIVATE)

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
                            uiPrefs.edit().putInt("theme_mode", it).apply()
                        },
                        useDynamicColor = useDynamicColor,
                        onDynamicColorChange = {
                            useDynamicColor = it
                            uiPrefs.edit().putBoolean("use_dynamic_color", it).apply()
                        },
                        languageMode = languageMode,
                        onLanguageChange = {
                            languageMode = it
                            uiPrefs.edit().putInt("language_mode", it).apply()
                        },
                        accentColors = accentColors,
                        selectedAccentIndex = selectedAccentIndex,
                        onAccentSelected = {
                            selectedAccentIndex = it
                            uiPrefs.edit().putInt("accent_index", it).apply()
                        },
                        editTaskIdFromNotification = pendingEditTaskId,
                        onEditTaskHandled = { pendingEditTaskId = null }
                    )
                }
            }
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
