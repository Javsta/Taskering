package com.javsta.taskering

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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

    private val requestRuntimePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Una vez que el usuario responde a los permisos normales (notificaciones y calendario),
        // verificamos y abrimos los ajustes de permisos especiales si aún faltan.
        requestSpecialPermissionsIfNeeded()
    }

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
            requestRuntimePermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            requestSpecialPermissionsIfNeeded()
        }
    }

    private fun requestSpecialPermissionsIfNeeded() {
        // 1. Android 14+: permiso para abrir la ventana de alarma en pantalla completa
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.canUseFullScreenIntent()) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:$packageName")
                )
                try {
                    startActivity(intent)
                    return
                } catch (_: Exception) {
                }
            }
        }

        // 2. Android 12+: permiso para programar alarmas exactas
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:$packageName")
                )
                try {
                    startActivity(intent)
                } catch (_: Exception) {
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
