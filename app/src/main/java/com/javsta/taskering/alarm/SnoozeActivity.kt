
Conversación con Gemini
Te paso mi archivo de pantalla de tareas, cuando hay recordatorios hasta una fecha y en el futuro son más de uno, solo coloca el más próximo; en la barra del recordatorio coloca en color negro las fechas y las horas del recordatorio, ya que algunas están en negro y otras en morado si el tema es morado

En TasksScreen_6.kt, dentro de TaskSwipeRow → summaryText, los dos cambios que necesitas son estos:

En la sección Futuro, mostrar solo el recordatorio más próximo cuando hay varios:
En lugar de val shown = sortedEntries.take(5), si isFutureSection es true, tomamos listOfNotNull(sortedEntries.firstOrNull { !it.isDone } ?: sortedEntries.firstOrNull()) (así prioriza el próximo pendiente; y si ya todos están hechos, muestra el primero).

Color negro uniforme para todas las fechas y horas:
Quitamos color = primaryColor (que era lo que lo pintaba en morado según el tema) y ponemos Color.Black tanto en summaryText como en el color del Text(...) (dejando únicamente el símbolo ∞  en rojo y los completados tachados en gris).


TasksScreen.kt
Reemplaza el bloque summaryText y su Text(...) en TaskSwipeRow por este:
Kotlin
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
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
                                displayDate != null -> if (rule.matchesDate(displayDate) || task.completedDates.contains(displayDate)) displayDate else null
                                onlyFutureAfter != null -> rule.nextDateAfter(onlyFutureAfter)
                                else -> if (!rule.baseDate.isBefore(LocalDate.now())) rule.baseDate else rule.nextDateAfter(LocalDate.now().minusDays(1))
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

                        val sortedEntries = entries.sortedWith(compareBy({ it.date }, { it.time }))
                        val isFutureSection = onlyFutureAfter != null

                        // En Futuro solo mostramos el más próximo (priorizando no completados)
                        val shown = if (isFutureSection) {
                            listOfNotNull(sortedEntries.firstOrNull { !it.isDone } ?: sortedEntries.firstOrNull())
                        } else {
                            sortedEntries.take(5)
                        }

                        buildAnnotatedString {
                            shown.forEachIndexed { index, entry ->
                                if (index > 0) append(" | ")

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
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
                                }

                                if (entry.isDone) {
                                    withStyle(
                                        SpanStyle(
                                            textDecoration = TextDecoration.LineThrough,
                                            color = doneSlotColor
                                        )
                                    ) {
                                        append(label)
                                    }
                                } else {
                                    withStyle(
                                        SpanStyle(
                                            color = Color.Black,
                                            fontWeight = if (isFutureSection) FontWeight.Medium else FontWeight.Normal
                                        )
                                    ) {
                                        append(label)
                                    }
                                }
                            }
                            if (!isFutureSection && sortedEntries.size > 5) {
                                withStyle(SpanStyle(color = Color.Black)) {
                                    append(" (+${sortedEntries.size - 5})")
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
Con esto:

En Futuro, aunque la tarea tenga varios recordatorios hasta una fecha, solo verás el más próximo.

Todas las fechas y horas pendientes aparecen siempre en color negro (Color.Black), sin cambiar a morado según el tema.

El símbolo ∞  se mantiene en rojo cuando está pendiente y en gris tachado cuando está completado.

Cuando se establecen dos recordatorios para una misma tarea, uno infinito y uno hasta una fecha, en el apartado los dos recordatorios no se muestran con la misma letra que los de la seccion futuro, coloca la letra de los de futuro, además, en la seccion futuro no aparecen los dos recordatorios, el de infinito con el más próximo y el de hasta una fechas, el más próximo, y el símbolo de infinito vuelve a desaparecer, corrige

Los tres problemas que describiste en TasksScreen_6.kt quedan corregidos con estos ajustes exactos en TaskSwipeRow → summaryText:

En la sección Futuro aparecen ambos recordatorios (el más próximo de cada tipo):

El infinito más próximo (con ∞  en rojo).

El normal / hasta una fecha más próximo (priorizando los no completados), si es que existe uno distinto del infinito.

El símbolo ∞  vuelve a mostrarse siempre en "Hoy" y en "Futuro":
Se incluye en shown tanto la entrada infinita como la entrada normal más próxima sin descartar ninguna.

Misma fuente/tipografía y color en "Hoy" y en "Futuro":
Tanto en la sección de "Hoy" como en "Futuro" se aplica exactamente el mismo estilo (Color.Black, FontWeight.Medium, MaterialTheme.typography.labelMedium), dejando solo ∞  en rojo y los completados tachados en gris.

Reemplaza el bloque val summaryText = ... y su Text(...) dentro de TaskSwipeRow en TasksScreen_6.kt por este:

Kotlin
                    val summaryText = remember(
                        task.reminders,
                        task.repeatRule,
                        task.completedDates,
                        strings,
                        hideDate,
                        displayDate,
                        onlyFutureAfter,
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
                            // En Futuro: mostrar el infinito más próximo AND el finito (hasta fecha) más próximo
                            val infiniteNext = entries
                                .filter { it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            val finiteNext = entries
                                .filter { !it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            listOfNotNull(infiniteNext, finiteNext)
                                .sortedWith(compareBy({ it.date }, { it.time }))
                        } else {
                            // En Hoy / día seleccionado: mostrar hasta 5 ordenados (conservando el infinito)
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
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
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
Te paso el archivo para que modifiques los recordatorios que son "hasta una fecha" de la siguiente forma, si el recordatoeio es de dos días, y la fecha inicial es hoy, coloca el respectivo en el apartado hoy y el respectivo en el apartado futuro, si el recordatorio no inicia hoy, coloca en el apartado futuro la fecha inicial y final con las respectivas horas, si el recordatorio es de más de dos días y la fecha inicial es hoy, coloca en la seccion hoy, el respectivo y en la seccion futuro las fechas del siguiente y la fecha final, si el recordatorio no empieza hoy y sin importar su duración coloca fecha inicial y fecha final con sus respecrivas horas en la seccion futuro

En TasksScreen_7.kt, dentro de TaskSwipeRow → summaryText, podemos ajustar la lógica para la sección Futuro (isFutureSection) de los recordatorios finitos (como los de "hasta una fecha") para que cumplan exactamente con todos los casos que pediste:

Si es de 2 días e inicia hoy: en Hoy aparece el de hoy, y en Futuro aparece el del segundo día (first y last coinciden en el mismo registro futuro, así que solo se muestra uno).

Si es de más de 2 días e inicia hoy: en Hoy aparece el de hoy, y en Futuro aparecen el siguiente más próximo y el último (fecha final).

Si no inicia hoy (sin importar si es de 2 o más días): en Futuro aparecen la fecha inicial y la fecha final con sus respectivas horas (y si ya hubiera alguno completado, igual se respeta el inicio y el final del bloque en Futuro).

Si además tiene un recordatorio infinito: se conserva siempre junto con su símbolo ∞  en rojo y el mismo estilo de letra negro (Color.Black, FontWeight.Medium).

Reemplaza el bloque val shown = if (isFutureSection) { ... } dentro de TaskSwipeRow en TasksScreen_7.kt por este:
Kotlin
                        val shown = if (isFutureSection) {
                            // Infinito más próximo (si existe)
                            val infiniteNext = entries
                                .filter { it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .let { list -> list.firstOrNull { !it.isDone } ?: list.firstOrNull() }

                            // Finitos (no infinitos) en la sección Futuro ordenados por fecha y hora
                            val finiteSorted = entries
                                .filter { !it.isInfinite }
                                .sortedWith(compareBy({ it.date }, { it.time }))

                            val finiteToShow = when {
                                finiteSorted.isEmpty() -> emptyList()
                                finiteSorted.size == 1 -> listOf(finiteSorted.first())
                                else -> {
                                    // Siempre muestra el primero en Futuro (el siguiente si inició hoy,
                                    // o el inicial si no inicia hoy) y el último (fecha final).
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
                            // En Hoy / día seleccionado: mostrar hasta 5 ordenados (conservando el infinito)
                            entries
                                .sortedWith(compareBy({ it.date }, { it.time }))
                                .take(5)
                        }
```[cite: 23]

No hace falta cambiar nada más en el resto de `TasksScreen_7.kt`: la tipografía (`labelMedium`, `FontWeight.Medium`, `Color.Black`) y el símbolo `∞ ` en rojo ya quedan aplicados igual en ambos apartados[cite: 23].
En en apartado de temas, antes de las filas de colores coloca un interruptor para activar y desactivar el color dinámico, al activarlo has que las filas de colores desaparezcan y se active el color dinamico y al desactivarlo aparezcan las filas de colores

Para poder aplicar exactamente el cambio en el apartado de temas (el interruptor de color dinámico antes de las filas de colores y la lógica para ocultarlas/mostrarlas y activar el esquema dinámico de Material 3), compárteme el archivo donde tienes la pantalla de Temas/Ajustes (y tu Theme.kt si quieres que también conectemos el dynamicDarkColorScheme / dynamicLightColorScheme).

Mientras tanto, esta es la estructura exacta que usaremos en cuanto lo pases:

Kotlin
// 1. Interruptor antes de las filas de colores (en Settings / Themes screen)
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        text = if (strings.isEnglish) "Dynamic color" else "Color dinámico",
        style = MaterialTheme.typography.titleMedium
    )
    Switch(
        checked = useDynamicColor,
        onCheckedChange = { onDynamicColorChange(it) }
    )
}

// 2. Mostrar/ocultar las filas de colores con animación según el interruptor
AnimatedVisibility(visible = !useDynamicColor) {
    Column {
        // ... tus filas de selección de colores ...
    }
}
Y en Theme.kt, para Android 12+ (Build.VERSION_CODES.S):

Kotlin
val colorScheme = when {
    useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    else -> customColorScheme // tu paleta seleccionada de las filas de colores
}
Pásame tu archivo de Ajustes / Temas (y Theme.kt / MainActivity.kt si gestiona el estado del tema) para darte el código listo para reemplazar sin errores.

No tengo un archivo theme.kt pero aquí te mando los archivos de la app

¡Perfecto! Con estos archivos ya tenemos todo lo necesario para agregar el interruptor de Color dinámico antes de las filas de colores y hacer que oculte/muestre los cuadros de color.

En tu arquitectura actual, el estado del tema y los colores vive en MainActivity.kt (o el archivo que llama a MainAppScaffold) y pasa hacia abajo a AppNavigation_2.kt → SettingsScreen_2.kt.

Aquí tienes los cambios exactos en los 3 archivos que sí me compartiste (AppStrings_2.kt, AppNavigation_2.kt, SettingsScreen_2.kt) y el pequeño ajuste que necesitas en MainActivity.kt.

1. AppStrings_2.kt
Agrega la cadena para el interruptor de color dinámico en AppStrings, SpanishStrings y EnglishStrings:   
AppStrings.kt

Kotlin
// En data class AppStrings:
    val themesColorTitle: String,
    val dynamicColorLabel: String, // <-- Nuevo
    val selectedThemeDesc: String,

// En SpanishStrings:
    themesColorTitle = "Temas",
    dynamicColorLabel = "Color dinámico", // <-- Nuevo
    selectedThemeDesc = "Tema seleccionado",

// En EnglishStrings:
    themesColorTitle = "Themes",
    dynamicColorLabel = "Dynamic color", // <-- Nuevo
    selectedThemeDesc = "Selected theme",
2. AppNavigation_2.kt
Pasa el estado y el callback de color dinámico a MainAppScaffold y luego a SettingsScreen:   
AppNavigation.kt

Kotlin
@Composable
fun MainAppScaffold(
    themeMode: Int,
    onThemeChange: (Int) -> Unit,
    useDynamicColor: Boolean,                 // <-- Nuevo
    onDynamicColorChange: (Boolean) -> Unit,  // <-- Nuevo
    languageMode: Int,
    onLanguageChange: (Int) -> Unit,
    accentColors: List<Color>,
    selectedAccentIndex: Int,
    onAccentSelected: (Int) -> Unit,
    editTaskIdFromNotification: Long? = null,
    onEditTaskHandled: () -> Unit = {}
) {
    // ... el resto del código queda igual ...

            composable(BottomNavItem.Settings.route) {
                SettingsScreen(
                    selectedTheme = themeMode,
                    onThemeSelected = onThemeChange,
                    useDynamicColor = useDynamicColor,               // <-- Nuevo
                    onDynamicColorChange = onDynamicColorChange,     // <-- Nuevo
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
3. SettingsScreen_2.kt
Agrega el import de AnimatedVisibility:   
SettingsScreen.kt

Kotlin
import androidx.compose.animation.AnimatedVisibility
Agrega los dos parámetros en la firma de SettingsScreen:   
SettingsScreen.kt

Kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    selectedTheme: Int,
    onThemeSelected: (Int) -> Unit,
    useDynamicColor: Boolean,                 // <-- Nuevo
    onDynamicColorChange: (Boolean) -> Unit,  // <-- Nuevo
    selectedFirstDayOfWeek: Int,
    // ... resto igual ...
Y reemplaza la sección Temas por este bloque (coloca el interruptor justo antes de las filas de colores y las oculta/muestra con animación):   
SettingsScreen.kt

Kotlin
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
4. En tu MainActivity.kt (donde llamas a MaterialTheme y MainAppScaffold)
Guarda la preferencia use_dynamic_color y aplica el esquema dinámico en Android 12+ (Build.VERSION_CODES.S):

Kotlin
// Imports necesarios en MainActivity.kt:
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme

// Estado guardado en SharedPreferences (junto a themeMode y selectedAccentIndex):
var useDynamicColor by remember {
    mutableStateOf(prefs.getBoolean("use_dynamic_color", false))
}

// Al construir el colorScheme para MaterialTheme:
val colorScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    if (isDarkTheme) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
} else {
    // tu colorScheme actual basado en accentColors[selectedAccentIndex]
}

// Al llamar a MainAppScaffold:
MainAppScaffold(
    themeMode = themeMode,
    onThemeChange = { ... },
    useDynamicColor = useDynamicColor,
    onDynamicColorChange = { enabled ->
        useDynamicColor = enabled
        prefs.edit().putBoolean("use_dynamic_color", enabled).apply()
    },
    // ... resto de tus parámetros ...
)
Si quieres que te dé MainActivity.kt ya editado línea por línea, compártemelo y lo ajusto enseguida.

Aquí tienes el archivo

Aquí tienes MainActivity.kt actualizado con el soporte para Color dinámico (dynamicDarkColorScheme / dynamicLightColorScheme en Android 12+) y guardado persistente en SharedPreferences (taskering_ui_prefs) para que recuerde tu elección al cerrar y abrir la app.   
AppNavigation.kt
+ 1

Solo reemplaza tu MainActivity.kt actual por este:

Kotlin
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
```[cite: 24, 25]

Con los cambios anteriores en **`AppStrings.kt`**, **`AppNavigation.kt`**, **`SettingsScreen.kt`** y este **`MainActivity.kt`**, al activar el interruptor de **Color dinámico** desaparecerán las filas de colores y se aplicará la paleta del sistema (Android 12+), y al desactivarlo volverán a aparecer los 10 colores[cite: 21, 23, 24, 25].
Dame el archivo AppNavigarion.kt completo para pegar

Aquí tienes el archivo AppNavigation.kt completo con los parámetros useDynamicColor y onDynamicColorChange ya conectados a SettingsScreen, listo para copiar y pegar:   
AppNavigation.kt

Kotlin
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
                    onInitCalendars = initCalendars
                )
            }
        }
    }
}
```[cite: 14]
Dame el archivo completo SettingsScreen.kt

Aquí tienes el archivo SettingsScreen.kt completo con el interruptor de Color dinámico antes de las filas de colores y la animación AnimatedVisibility para ocultarlas o mostrarlas, listo para copiar y pegar:   
SettingsScreen.kt

Kotlin
package com.javsta.taskering.ui.screen3_config

import android.app.Activity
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
    var showCalendarsDialog by remember { mutableStateOf(false) }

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
}
```[cite: 11]
35s

Run gradle assembleDebug

Starting a Gradle Daemon (subsequent builds will be faster)

> Task :app:preBuild UP-TO-DATE

> Task :app:preDebugBuild UP-TO-DATE

> Task :app:mergeDebugNativeDebugMetadata NO-SOURCE

> Task :app:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :app:generateDebugResValues

> Task :app:checkDebugAarMetadata

> Task :app:mapDebugSourceSetPaths

> Task :app:generateDebugResources

> Task :app:packageDebugResources

> Task :app:mergeDebugResources

> Task :app:createDebugCompatibleScreenManifests

> Task :app:extractDeepLinksDebug

> Task :app:parseDebugLocalResources

> Task :app:processDebugMainManifest

> Task :app:processDebugManifest

> Task :app:javaPreCompileDebug

> Task :app:mergeDebugShaders

> Task :app:compileDebugShaders NO-SOURCE

> Task :app:generateDebugAssets UP-TO-DATE

> Task :app:mergeDebugAssets

> Task :app:compressDebugAssets

> Task :app:desugarDebugFileDependencies

> Task :app:mergeDebugStartupProfile

> Task :app:mergeDebugJniLibFolders

> Task :app:checkDebugDuplicateClasses

> Task :app:mergeDebugNativeLibs

> Task :app:processDebugManifestForPackage

> Task :app:mergeLibDexDebug



> Task :app:stripDebugDebugSymbols

Unable to strip the following libraries, packaging them as they are: libandroidx.graphics.path.so.



> Task :app:processDebugResources

> Task :app:validateSigningDebug

> Task :app:writeDebugAppMetadata

> Task :app:writeDebugSigningConfigVersions

> Task :app:mergeExtDexDebug

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen3_config/SettingsScreen.kt:212:9 Overload resolution ambiguity between candidates:



@Composable() @ComposableTarget(...) fun Text(text: AnnotatedString, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., inlineContent: Map<String, InlineTextContent> = ..., onTextLayout: (TextLayoutResult) -> Unit = ..., style: TextStyle = ...): Unit

> Task :app:compileDebugKotlin FAILED

@Composable() @ComposableTarget(...) fun Text(text: String, modifier: Modifier = ..., color: Color = ..., fontSize: TextUnit = ..., fontStyle: FontStyle? = ..., fontWeight: FontWeight? = ..., fontFamily: FontFamily? = ..., letterSpacing: TextUnit = ..., textDecoration: TextDecoration? = ..., textAlign: TextAlign? = ..., lineHeight: TextUnit = ..., overflow: TextOverflow = ..., softWrap: Boolean = ..., maxLines: Int = ..., minLines: Int = ..., onTextLayout: ((TextLayoutResult) -> Unit)? = ..., style: TextStyle = ...): Unit

gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_3-1798225259155.json

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen3_config/SettingsScreen.kt:212:22 Overload resolution ambiguity between candidates:

val themesColorTitle: String

val themesColorTitle: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/screen3_config/SettingsScreen.kt:264:70 Overload resolution ambiguity between candidates:

val selectedThemeDesc: String

val selectedThemeDesc: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:67:9 Conflicting declarations:

themesColorTitle: String

themesColorTitle: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:67:9 Conflicting declarations:

val themesColorTitle: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:68:9 Conflicting declarations:

selectedThemeDesc: String

selectedThemeDesc: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:68:9 Conflicting declarations:

val selectedThemeDesc: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:104:9 Conflicting declarations:

themesColorTitle: String

themesColorTitle: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:104:9 Conflicting declarations:

val themesColorTitle: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:106:9 Conflicting declarations:

selectedThemeDesc: String

selectedThemeDesc: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:106:9 Conflicting declarations:

val selectedThemeDesc: String

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:200:5 Argument already passed for this parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:202:5 Argument already passed for this parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:202:5 No value passed for parameter 'themesColorTitle'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:202:5 No value passed for parameter 'selectedThemeDesc'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:296:5 Argument already passed for this parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:298:5 Argument already passed for this parameter.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:298:5 No value passed for parameter 'themesColorTitle'.

e: file:///home/runner/work/Taskering/Taskering/app/src/main/java/com/javsta/taskering/ui/theme/AppStrings.kt:298:5 No value passed for parameter 'selectedThemeDesc'.



FAILURE: Build failed with an exception.

El error es muy simple: en AppStrings.kt se quedaron duplicadas las líneas de themesColorTitle y selectedThemeDesc (están dos veces en data class AppStrings, dos veces en SpanishStrings y dos veces en EnglishStrings). Por eso también falla SettingsScreen.kt (no sabe cuál de las dos themesColorTitle o selectedThemeDesc usar).

Solo reemplaza todo tu AppStrings.kt por esta versión limpia y sin duplicados:

Kotlin
package com.javsta.taskering.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

data class AppStrings(
    val isEnglish: Boolean,
    val locale: Locale,
    // Navegación
    val navTasks: String,
    val navCalendar: String,
    val navSettings: String,
    // Pantalla Tareas
    val todayLabel: String,
    val tasksOfPrefix: String,
    val futureLabel: String,
    val addTaskDesc: String,
    val goToTodayDesc: String,
    val completeDesc: String,
    val importantTaskDesc: String,
    // Diálogos de tarea y repetición
    val newTaskTitle: String,
    val editTaskTitle: String,
    val taskNameLabel: String,
    val nextButton: String,
    val backButton: String,
    val cancelButton: String,
    val acceptButton: String,
    val saveButton: String,
    val applyButton: String,
    val repeatReminderButton: String,
    val addReminderButton: String,
    val addAnotherButton: String,
    val confirmedReminders: (Int) -> String,
    val andMoreReminders: (Int) -> String,
    val removeDesc: String,
    val repeatDialogTitle: String,
    val frequencyLabel: String,
    val repeatDaily: String,
    val repeatWeekly: String,
    val repeatMonthly: String,
    val repeatYearly: String,
    val repeatWeekdays: String,
    val repeatUntilDateOption: String,
    val selectEndDateButton: String,
    val repeatModeLabel: String,
    val repeatByCountOption: String,
    val repeatInfiniteOption: String,
    val repeatInfiniteBadge: String,
    val eventCountLabel: String,
    // Pantalla Calendario
    val weekHeadersMonday: List<String>,
    val weekHeadersSunday: List<String>,
    val eventsTodayTitle: String,
    val allowCalendarPermission: String,
    val noEventsRegistered: String,
    val allDayLabel: String,
    // Pantalla Configuración
    val settingsTitle: String,
    val appearanceTitle: String,
    val themeAuto: String,
    val themeDark: String,
    val themeLight: String,
    val firstDayOfWeekTitle: String,
    val sundayLabel: String,
    val mondayLabel: String,
    val themesColorTitle: String,
    val dynamicColorLabel: String,
    val selectedThemeDesc: String,
    val notificationsTitle: String,
    val defaultNotificationSound: String,
    val notificationSoundButton: (String) -> String,
    val notificationPickerTitle: String,
    val snoozeTitle: String,
    val snoozeDialogTitle: String,
    val snoozeButton: (String) -> String,
    val snoozeDefaultOption: String,
    val snoozeMinutesLabel: String,
    val snoozeShowSheetOption: String,
    val snoozeDefaultSummary: (Int) -> String,
    val snooze10Min: String,
    val snooze30Min: String,
    val snooze1Hour: String,
    val snooze3Hours: String,
    val languageTitle: String,
    val languageDefault: String,
    val languageSpanish: String,
    val languageEnglish: String,
    val calendarsTitle: String,
    val selectCalendarsButton: String,
    val calendarPermissionHint: String,
    // Alarmas y notificaciones
    val defaultReminderTitle: String,
    val alarmChannelName: String,
    val alarmChannelDesc: String,
    val completeAction: String,
    val editAction: String,
    val snoozeAction: String,
    val closeAction: String,
    // Errores de validación
    val pastDateError: String,
    val pastTimeError: String,
    val configureTimeFirstError: String
)

val SpanishStrings = AppStrings(
    isEnglish = false,
    locale = Locale("es", "ES"),
    navTasks = "Tareas",
    navCalendar = "Calendario",
    navSettings = "Configuración",
    todayLabel = "Hoy",
    tasksOfPrefix = "Tareas del",
    futureLabel = "Futuro",
    addTaskDesc = "Agregar tarea",
    goToTodayDesc = "Ir a hoy",
    completeDesc = "Completar",
    importantTaskDesc = "Tarea importante",
    newTaskTitle = "Nueva tarea",
    editTaskTitle = "Editar tarea",
    taskNameLabel = "Nombre de la tarea",
    nextButton = "Siguiente",
    backButton = "Atrás",
    cancelButton = "Cancelar",
    acceptButton = "Aceptar",
    saveButton = "Guardar",
    applyButton = "Aplicar",
    repeatReminderButton = "Repetir recordatorio",
    addReminderButton = "Añadir",
    addAnotherButton = "Añadir otro",
    confirmedReminders = { count -> "Recordatorios confirmados ($count):" },
    andMoreReminders = { count -> "... y $count más" },
    removeDesc = "Quitar",
    repeatDialogTitle = "Repetir recordatorio",
    frequencyLabel = "Frecuencia:",
    repeatDaily = "Por día",
    repeatWeekly = "Por semana",
    repeatMonthly = "Por mes",
    repeatYearly = "Por año",
    repeatWeekdays = "Días laborables",
    repeatUntilDateOption = "Hasta una fecha",
    selectEndDateButton = "Seleccionar fecha",
    repeatModeLabel = "Duración:",
    repeatByCountOption = "Por número de eventos",
    repeatInfiniteOption = "Repetir infinitamente",
    repeatInfiniteBadge = "Infinito",
    eventCountLabel = "Número de eventos",
    weekHeadersMonday = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM"),
    weekHeadersSunday = listOf("DOM", "LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB"),
    eventsTodayTitle = "Eventos de hoy",
    allowCalendarPermission = "Permitir lectura de calendario",
    noEventsRegistered = "No hay eventos registrados.",
    allDayLabel = "Todo el día",
    settingsTitle = "Configuración",
    appearanceTitle = "Apariencia",
    themeAuto = "Automático",
    themeDark = "Oscuro",
    themeLight = "Claro",
    firstDayOfWeekTitle = "Primer día de la semana",
    sundayLabel = "Domingo",
    mondayLabel = "Lunes",
    themesColorTitle = "Temas",
    dynamicColorLabel = "Color dinámico",
    selectedThemeDesc = "Tema seleccionado",
    notificationsTitle = "Sonido de notificación",
    defaultNotificationSound = "Notificación por defecto",
    notificationSoundButton = { name -> "Sonido de notificación: $name" },
    notificationPickerTitle = "Sonido de notificación",
    snoozeTitle = "Posponer recordatorio",
    snoozeDialogTitle = "Posponer recordatorio",
    snoozeButton = { label -> "Posponer: $label" },
    snoozeDefaultOption = "Predeterminado",
    snoozeMinutesLabel = "Minutos para posponer",
    snoozeShowSheetOption = "Mostrar pestaña de opciones",
    snoozeDefaultSummary = { min -> "Predeterminado ($min min)" },
    snooze10Min = "10 minutos",
    snooze30Min = "30 minutos",
    snooze1Hour = "1 hora",
    snooze3Hours = "3 horas",
    languageTitle = "Idioma",
    languageDefault = "Por defecto",
    languageSpanish = "Español",
    languageEnglish = "Inglés",
    calendarsTitle = "Calendarios",
    selectCalendarsButton = "Seleccionar calendarios",
    calendarPermissionHint = "Concede el permiso de calendario en la pestaña Calendario para ver tus cuentas aquí.",
    defaultReminderTitle = "Recordatorio",
    alarmChannelName = "Alarmas de Taskering",
    alarmChannelDesc = "Notificaciones de recordatorios programados",
    completeAction = "Completar",
    editAction = "Editar",
    snoozeAction = "Posponer",
    closeAction = "Cerrar",
    pastDateError = "No pueden configurarse fechas pasadas",
    pastTimeError = "No pueden configurarse horas pasadas",
    configureTimeFirstError = "Configure una hora"
)

val EnglishStrings = AppStrings(
    isEnglish = true,
    locale = Locale.US,
    navTasks = "Tasks",
    navCalendar = "Calendar",
    navSettings = "Settings",
    todayLabel = "Today",
    tasksOfPrefix = "Tasks for",
    futureLabel = "Upcoming",
    addTaskDesc = "Add task",
    goToTodayDesc = "Go to today",
    completeDesc = "Complete",
    importantTaskDesc = "Important task",
    newTaskTitle = "New task",
    editTaskTitle = "Edit task",
    taskNameLabel = "Task name",
    nextButton = "Next",
    backButton = "Back",
    cancelButton = "Cancel",
    acceptButton = "Accept",
    saveButton = "Save",
    applyButton = "Apply",
    repeatReminderButton = "Repeat reminder",
    addReminderButton = "Add",
    addAnotherButton = "Add another",
    confirmedReminders = { count -> "Confirmed reminders ($count):" },
    andMoreReminders = { count -> "... and $count more" },
    removeDesc = "Remove",
    repeatDialogTitle = "Repeat reminder",
    frequencyLabel = "Frequency:",
    repeatDaily = "Daily",
    repeatWeekly = "Weekly",
    repeatMonthly = "Monthly",
    repeatYearly = "Yearly",
    repeatWeekdays = "Weekdays (Mon–Fri)",
    repeatUntilDateOption = "Until a date",
    selectEndDateButton = "Select date",
    repeatModeLabel = "Duration:",
    repeatByCountOption = "By number of events",
    repeatInfiniteOption = "Repeat infinitely",
    repeatInfiniteBadge = "Infinite",
    eventCountLabel = "Number of events",
    weekHeadersMonday = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
    weekHeadersSunday = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"),
    eventsTodayTitle = "Events today",
    allowCalendarPermission = "Allow calendar access",
    noEventsRegistered = "No events scheduled.",
    allDayLabel = "All day",
    settingsTitle = "Settings",
    appearanceTitle = "Appearance",
    themeAuto = "Automatic",
    themeDark = "Dark",
    themeLight = "Light",
    firstDayOfWeekTitle = "First day of the week",
    sundayLabel = "Sunday",
    mondayLabel = "Monday",
    themesColorTitle = "Themes",
    dynamicColorLabel = "Dynamic color",
    selectedThemeDesc = "Selected theme",
    notificationsTitle = "Notification sound",
    defaultNotificationSound = "Default notification",
    notificationSoundButton = { name -> "Notification sound: $name" },
    notificationPickerTitle = "Notification sound",
    snoozeTitle = "Snooze reminder",
    snoozeDialogTitle = "Snooze reminder",
    snoozeButton = { label -> "Snooze: $label" },
    snoozeDefaultOption = "Default",
    snoozeMinutesLabel = "Minutes to snooze",
    snoozeShowSheetOption = "Show options sheet",
    snoozeDefaultSummary = { min -> "Default ($min min)" },
    snooze10Min = "10 minutes",
    snooze30Min = "30 minutes",
    snooze1Hour = "1 hour",
    snooze3Hours = "3 hours",
    languageTitle = "Language",
    languageDefault = "Default",
    languageSpanish = "Spanish",
    languageEnglish = "English",
    calendarsTitle = "Calendars",
    selectCalendarsButton = "Select calendars",
    calendarPermissionHint = "Grant calendar permission in the Calendar tab to see your accounts here.",
    defaultReminderTitle = "Reminder",
    alarmChannelName = "Taskering Alarms",
    alarmChannelDesc = "Scheduled reminder notifications",
    completeAction = "Complete",
    editAction = "Edit",
    snoozeAction = "Snooze",
    closeAction = "Close",
    pastDateError = "Past dates cannot be set",
    pastTimeError = "Past times cannot be set",
    configureTimeFirstError = "Please set a time first"
)

val LocalStrings = staticCompositionLocalOf { SpanishStrings }
```[cite: 13]

Con esto desaparecerán todos los errores de compilación tanto en `AppStrings.kt` como en `SettingsScreen.kt`.
Vamos a implementar un recordatorio tipo alarma, para ello, en la primera ventana de configuracion de recordatorio, abajo de donde se solicita el nombre coloca dos opciones de selección, "Tipo notificación" y "Tipo alarma", la primera opción será predeterminada y tendrá el mismo funcionamiento que hasta ahora (usar notificaciones), si se selecciona la segunda opción, en lugar de mandar una notificación se mandara una ventana con las mismas opciones de la notificación, "Completar", "Editar" y "Posponer" y será una ventana un poco más pequeña que el ancho de la pantalla del teléfono y de altura un poco menos que el ancho, el contorno será transparente y el sonido lanzado será el sonido de la alarma predeterminado; para cambiar el sonido de la alarma, en la pantalla de configuracion, en la misma seleccion de sonido de notificación, coloca una nueva opción para seleccionar tambien el sonido de la alarma, de la misma forma en la que se selecciona el sonido de notificación

Para implementar el recordatorio tipo alarma en toda la app (con selección en el paso 1, guardado en el modelo/repositorio, selector de sonido de alarma en Configuración y ventana flotante con contorno transparente y sonido de alarma), necesitamos actualizar varios archivos.

Primero te dejo los cambios exactos en los archivos que ya tengo en contexto (Task_2.kt, TaskRepository_2.kt, AppStrings.kt, AppNavigation.kt, SettingsScreen.kt y TasksScreen_6.kt). Al final te indico los dos archivos nuevos/faltantes que necesitamos (AlarmActivity.kt y tu AlarmReceiver.kt / AlarmScheduler.kt / AndroidManifest.xml).

1. Task_2.kt — Agregar isAlarm al modelo Task
En data class Task, añade el campo isAlarm: Boolean = false:   
Task.kt

Kotlin
data class Task(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val reminders: List<ReminderSlot>,
    val isCompleted: Boolean = false,
    val isImportant: Boolean = false,
    val isAlarm: Boolean = false,
    val completedDate: LocalDate? = null,
    val completedDates: Set<LocalDate> = emptySet(),
    val repeatRule: RepeatRule? = null
) {
    val primaryDate: LocalDate
        get() = reminders.minByOrNull { it.date.atTime(it.time) }?.date ?: LocalDate.now()
}
2. TaskRepository_2.kt — Guardar y leer isAlarm en JSON
En saveToDiskAsync, agrega put("isAlarm", task.isAlarm) dentro del JSONObject de cada tarea:   
TaskRepository.kt

Kotlin
                val taskObj = JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("isCompleted", task.isCompleted)
                    put("isImportant", task.isImportant)
                    put("isAlarm", task.isAlarm)
                    put("completedDate", task.completedDate?.toString() ?: "")
                    // ... resto igual ...
Y en loadFromDisk, lee isAlarm al construir el objeto Task:   
TaskRepository.kt

Kotlin
                loaded.add(
                    Task(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        reminders = slots,
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isImportant = obj.optBoolean("isImportant", false),
                        isAlarm = obj.optBoolean("isAlarm", false),
                        completedDate = if (completedDateStr.isNotEmpty()) LocalDate.parse(completedDateStr) else null,
                        completedDates = completedDatesSet,
                        repeatRule = repeatRule
                    )
                )
3. AppStrings.kt — Nuevas cadenas para tipo alarma y sonido de alarma
Agrega estas propiedades en data class AppStrings:   
AppStrings.kt

Kotlin
    val reminderTypeLabel: String,
    val reminderTypeNotification: String,
    val reminderTypeAlarm: String,
    val alarmSoundTitle: String,
    val defaultAlarmSound: String,
    val alarmSoundPickerTitle: String,
En SpanishStrings:   
AppStrings.kt

Kotlin
    reminderTypeLabel = "Tipo de recordatorio",
    reminderTypeNotification = "Tipo notificación",
    reminderTypeAlarm = "Tipo alarma",
    alarmSoundTitle = "Sonido de alarma",
    defaultAlarmSound = "Alarma por defecto",
    alarmSoundPickerTitle = "Sonido de alarma",
En EnglishStrings:   
AppStrings.kt

Kotlin
    reminderTypeLabel = "Reminder type",
    reminderTypeNotification = "Notification type",
    reminderTypeAlarm = "Alarm type",
    alarmSoundTitle = "Alarm sound",
    defaultAlarmSound = "Default alarm",
    alarmSoundPickerTitle = "Alarm sound",
4. AppNavigation.kt — Guardar y pasar alarmSoundUri
Agrega la constante KEY_ALARM_SOUND_URI arriba junto a KEY_SOUND_URI:   
AppNavigation.kt

Kotlin
private const val KEY_SOUND_URI = "notification_sound_uri"
private const val KEY_ALARM_SOUND_URI = "alarm_sound_uri"
Dentro de MainAppScaffold, crea el estado selectedAlarmSoundUri:   
AppNavigation.kt

Kotlin
    var selectedSoundUri by remember {
        mutableStateOf(prefs.getString(KEY_SOUND_URI, null))
    }
    var selectedAlarmSoundUri by remember {
        mutableStateOf(prefs.getString(KEY_ALARM_SOUND_URI, null))
    }
Y en composable(BottomNavItem.Settings.route) pásalo a SettingsScreen:   
AppNavigation.kt

Kotlin
                    selectedSoundUri = selectedSoundUri,
                    onSoundSelected = { uri ->
                        selectedSoundUri = uri
                        prefs.edit().putString(KEY_SOUND_URI, uri).apply()
                    },
                    selectedAlarmSoundUri = selectedAlarmSoundUri,
                    onAlarmSoundSelected = { uri ->
                        selectedAlarmSoundUri = uri
                        prefs.edit().putString(KEY_ALARM_SOUND_URI, uri).apply()
                    },
5. SettingsScreen.kt — Selector de sonido de alarma junto al de notificación
Agrega los dos parámetros a SettingsScreen:   
SettingsScreen.kt

Kotlin
    selectedSoundUri: String?,
    onSoundSelected: (String?) -> Unit,
    selectedAlarmSoundUri: String?,
    onAlarmSoundSelected: (String?) -> Unit,
Justo debajo de defaultNotificationUri, soundName y ringtoneLauncher, agrega los equivalentes para la alarma:   
SettingsScreen.kt

Kotlin
    val defaultAlarmUri = remember {
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    var alarmSoundName by remember(strings) { mutableStateOf(strings.defaultAlarmSound) }
    LaunchedEffect(selectedAlarmSoundUri, strings) {
        alarmSoundName = withContext(Dispatchers.IO) {
            val activeUri = if (!selectedAlarmSoundUri.isNullOrEmpty()) Uri.parse(selectedAlarmSoundUri) else defaultAlarmUri
            if (activeUri != null) {
                RingtoneManager.getRingtone(context, activeUri)?.getTitle(context) ?: strings.defaultAlarmSound
            } else {
                strings.defaultAlarmSound
            }
        }
    }

    val alarmRingtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            onAlarmSoundSelected(uri?.toString())
        }
    }
Y en la sección Sonido de notificación, justo debajo del OutlinedButton del sonido de notificación, agrega el selector de Sonido de alarma:   
SettingsScreen.kt

Kotlin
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

        Spacer(modifier = Modifier.height(12.dp))

        // Sonido de alarma
        Text(strings.alarmSoundTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val currentUri = if (!selectedAlarmSoundUri.isNullOrEmpty()) Uri.parse(selectedAlarmSoundUri) else defaultAlarmUri
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, strings.alarmSoundPickerTitle)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultAlarmUri)
                }
                alarmRingtoneLauncher.launch(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(alarmSoundName)
        }
6. TasksScreen_6.kt — Dos opciones de selección en el paso 1 de MultiReminderDialog
Cambia la firma de onConfirm en MultiReminderDialog para incluir isAlarm: Boolean:   
TasksScreen.kt

Kotlin
    onConfirm: (String, List<ReminderSlot>, RepeatRule?, Boolean) -> Unit
Agrega el estado isAlarm dentro de MultiReminderDialog:   
TasksScreen.kt

Kotlin
    var isAlarm by remember { mutableStateOf(initialTask?.isAlarm ?: false) }
En el step 1 del AlertDialog, debajo de OutlinedTextField del nombre, coloca las dos opciones ("Tipo notificación" predeterminada y "Tipo alarma"):   
TasksScreen.kt

Kotlin
        1 -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(if (initialTask == null) strings.newTaskTitle else strings.editTaskTitle) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text(strings.taskNameLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.reminderTypeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isAlarm = false }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = !isAlarm,
                                onClick = { isAlarm = false }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.reminderTypeNotification)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isAlarm = true }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = isAlarm,
                                onClick = { isAlarm = true }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.reminderTypeAlarm)
                        }
                    }
                },
                // ... confirmButton y dismissButton iguales ...
            )
        }
En el botón Guardar (step 3), pasa isAlarm a onConfirm:   
TasksScreen.kt

Kotlin
onConfirm(title, finalSlots, repeatRule, isAlarm)
Y en las dos llamadas a MultiReminderDialog dentro de TasksScreen (crear y editar):   
TasksScreen.kt

Kotlin
// Al crear:
onConfirm = { title, slots, repeatRule, isAlarm ->
    val newTask = Task(title = title, reminders = slots, repeatRule = repeatRule, isAlarm = isAlarm)
    TaskRepository.addTask(context, newTask)
    AlarmScheduler.scheduleTaskAlarms(context, newTask, soundUriString, strings.isEnglish)
    showAddDialog = false
}

// Al editar:
onConfirm = { title, slots, repeatRule, isAlarm ->
    // ...
    val updated = taskToEdit.copy(
        title = title,
        reminders = slots,
        repeatRule = repeatRule,
        isAlarm = isAlarm,
        completedDates = updatedCompletedDates
    )
    // ...
}
7. Nueva ventana de alarma flotante (AlarmActivity.kt)
Crea un archivo nuevo AlarmActivity.kt en com.javsta.taskering.alarm para la ventana flotante:

Ancho: un poco menor que el ancho de pantalla (0.88f).

Alto: un poco menor que ese ancho (0.78f del ancho de pantalla).

Contorno transparente (Color.Transparent).

Reproduce el sonido guardado en alarm_sound_uri (o TYPE_ALARM predeterminado).

Botones: Completar, Editar y Posponer.

Para conectar el disparo real cuando llega la hora de una tarea con isAlarm = true, pásame tus archivos AlarmScheduler.kt, AlarmReceiver.kt (o el BroadcastReceiver que muestra la notificación) y AlarmActionReceiver.kt / AndroidManifest.xml. Con eso te doy el código exacto para que dispare AlarmActivity cuando sea Tipo alarma y siga mandando notificación normal cuando sea Tipo notificación.

Dame los archivos completos a modificar

Aquí tienes los 6 archivos completos ya modificados con el soporte para recordatorio tipo alarma y selector de sonido de alarma, listos para copiar y pegar.

1. Task_2.kt (modelo Task con isAlarm)
Kotlin
package com.javsta.taskering.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class RepeatFrequency {
    DAILY, WEEKLY, MONTHLY, YEARLY, WEEKDAYS
}

data class RepeatRule(
    val frequency: RepeatFrequency,
    val baseDate: LocalDate,
    val time: LocalTime,
    val isInfinite: Boolean = true
) {
    fun matchesDate(date: LocalDate): Boolean {
        if (date.isBefore(baseDate)) return false
        return when (frequency) {
            RepeatFrequency.DAILY -> true
            RepeatFrequency.WEEKDAYS -> date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
            RepeatFrequency.WEEKLY -> date.dayOfWeek == baseDate.dayOfWeek
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    date.withDayOfMonth(1)
                )
                baseDate.plusMonths(months) == date
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    date.withDayOfYear(1)
                )
                baseDate.plusYears(years) == date
            }
        }
    }

    fun nextDateAfter(afterDate: LocalDate): LocalDate {
        val ref = if (afterDate.isBefore(baseDate)) baseDate.minusDays(1) else afterDate
        return when (frequency) {
            RepeatFrequency.DAILY -> ref.plusDays(1)
            RepeatFrequency.WEEKDAYS -> {
                var candidate = ref.plusDays(1)
                while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }
            RepeatFrequency.WEEKLY -> {
                val weeks = ChronoUnit.WEEKS.between(baseDate, ref).coerceAtLeast(0)
                var candidate = baseDate.plusWeeks(weeks)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusWeeks(1)
                }
                candidate
            }
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    ref.withDayOfMonth(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusMonths(months)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusMonths(1)
                }
                candidate
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    ref.withDayOfYear(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusYears(years)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusYears(1)
                }
                candidate
            }
        }
    }
}

data class ReminderSlot(
    val id: Int = (System.nanoTime() % Int.MAX_VALUE).toInt(),
    val date: LocalDate,
    val time: LocalTime,
    val isDone: Boolean = false
)

data class Task(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val reminders: List<ReminderSlot>,
    val isCompleted: Boolean = false,
    val isImportant: Boolean = false,
    val isAlarm: Boolean = false,
    val completedDate: LocalDate? = null,
    val completedDates: Set<LocalDate> = emptySet(),
    val repeatRule: RepeatRule? = null
) {
    val primaryDate: LocalDate
        get() = reminders.minByOrNull { it.date.atTime(it.time) }?.date ?: LocalDate.now()
}
2. TaskRepository_2.kt (persistencia de isAlarm en JSON)
Kotlin
package com.javsta.taskering.domain

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.javsta.taskering.alarm.AlarmScheduler
import com.javsta.taskering.domain.model.ReminderSlot
import com.javsta.taskering.domain.model.RepeatFrequency
import com.javsta.taskering.domain.model.RepeatRule
import com.javsta.taskering.domain.model.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

object TaskRepository {
    private const val PREFS_NAME = "taskering_storage"
    private const val KEY_TASKS = "saved_tasks_json"

    private const val UI_PREFS_NAME = "taskering_ui_prefs"
    const val KEY_FIRST_DAY_OF_WEEK = "first_day_of_week" // 0 = Domingo (default), 1 = Lunes

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    val tasks = mutableStateListOf<Task>()
    private var isLoaded = false

    fun getStartOfCurrentWeek(context: Context, today: LocalDate = LocalDate.now()): LocalDate {
        val uiPrefs = context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
        val firstDayPref = uiPrefs.getInt(KEY_FIRST_DAY_OF_WEEK, 0)
        val firstDayOfWeek = if (firstDayPref == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        return today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }

    fun init(context: Context) {
        if (!isLoaded) {
            loadFromDisk(context.applicationContext)
            isLoaded = true
        }
        cleanupPreviousDayCompleted(context.applicationContext)
    }

    fun addTask(context: Context, task: Task) {
        init(context)
        tasks.add(task)
        saveToDiskAsync(context.applicationContext)
    }

    fun updateTask(context: Context, updatedTask: Task) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == updatedTask.id }
        if (idx != -1) {
            tasks[idx] = updatedTask
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun deleteTask(context: Context, taskId: Long) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            val task = tasks.removeAt(idx)
            AlarmScheduler.cancelTaskAlarms(context.applicationContext, task)
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun toggleTaskComplete(context: Context, taskId: Long): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null
        val current = tasks[idx]
        val newCompleted = !current.isCompleted
        val updated = current.copy(
            isCompleted = newCompleted,
            completedDate = if (newCompleted) LocalDate.now() else null
        )
        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun completeTaskForDate(
        context: Context,
        taskId: Long,
        date: LocalDate = LocalDate.now()
    ): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null

        val task = tasks[idx]
        val rule = task.repeatRule

        val updated = if (rule?.isInfinite == true) {
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))
            }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))) {
                    slot.copy(isDone = true)
                } else {
                    slot
                }
            }
            val hasPendingNormalToday = dayNormalSlots.any { !it.isDone }
            val updatedCompletedDates = if (!hasPendingNormalToday && rule.matchesDate(date)) {
                task.completedDates + date
            } else {
                task.completedDates
            }
            task.copy(
                isCompleted = false,
                reminders = updatedReminders,
                completedDates = updatedCompletedDates
            )
        } else {
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = true) else slot
            }
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else task.completedDate,
                completedDates = task.completedDates + date
            )
        }

        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun toggleTaskCompleteForDate(
        context: Context,
        taskId: Long,
        date: LocalDate = LocalDate.now()
    ): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null

        val task = tasks[idx]
        val rule = task.repeatRule

        val updated = if (rule?.isInfinite == true) {
            val isInfiniteToday = rule.matchesDate(date)
            val isInfiniteDone = task.completedDates.contains(date)
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && isInfiniteToday)
            }
            val hasPendingNormal = dayNormalSlots.any { !it.isDone }

            if (hasPendingNormal) {
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && !(slot.time == rule.time && isInfiniteToday)) {
                        slot.copy(isDone = true)
                    } else {
                        slot
                    }
                }
                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders
                )
            } else {
                val markInfiniteDone = !isInfiniteDone
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && slot.time == rule.time && isInfiniteToday) {
                        slot.copy(isDone = markInfiniteDone)
                    } else {
                        slot
                    }
                }.toMutableList()

                val updatedCompletedDates = if (markInfiniteDone) {
                    val nextDate = rule.nextDateAfter(date)
                    if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                        updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
                    }
                    task.completedDates + date
                } else {
                    task.completedDates - date
                }

                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders,
                    completedDates = updatedCompletedDates
                )
            }
        } else {
            val daySlots = task.reminders.filter { it.date == date }
            if (daySlots.isEmpty()) return toggleTaskComplete(context, taskId)

            val markAsDone = !daySlots.all { it.isDone }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = markAsDone) else slot
            }
            val updatedCompletedDates = if (markAsDone) {
                task.completedDates + date
            } else {
                task.completedDates - date
            }
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }

            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else null,
                completedDates = updatedCompletedDates
            )
        }

        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun toggleTaskImportant(context: Context, taskId: Long) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            val current = tasks[idx]
            tasks[idx] = current.copy(isImportant = !current.isImportant)
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun completeReminderSlot(
        context: Context,
        taskId: Long,
        reminderId: Int,
        soundUriString: String? = null
    ) {
        init(context)
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index == -1) return

        val task = tasks[index]
        val targetSlot = task.reminders.find { it.id == reminderId } ?: return

        val rule = task.repeatRule
        val isInfinite = rule?.isInfinite == true
        val isTargetTheInfiniteSlot = isInfinite &&
            rule != null &&
            targetSlot.time == rule.time &&
            rule.matchesDate(targetSlot.date)

        val updatedReminders = task.reminders.map { slot ->
            if (slot.id == reminderId) slot.copy(isDone = true) else slot
        }.toMutableList()

        val updatedCompletedDates = if (isTargetTheInfiniteSlot) {
            val nextDate = rule!!.nextDateAfter(targetSlot.date)
            if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
            }
            task.completedDates + targetSlot.date
        } else {
            task.completedDates
        }

        val allDone = !isInfinite && updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
        val updatedTask = task.copy(
            reminders = updatedReminders,
            isCompleted = allDone,
            completedDate = if (allDone) LocalDate.now() else task.completedDate,
            completedDates = updatedCompletedDates
        )
        tasks[index] = updatedTask
        saveToDiskAsync(context.applicationContext)

        if (isInfinite) {
            AlarmScheduler.scheduleTaskAlarms(context.applicationContext, updatedTask, soundUriString)
        } else if (allDone) {
            AlarmScheduler.cancelTaskAlarms(context.applicationContext, updatedTask)
        }
    }

    fun scheduleNextInfiniteOccurrence(
        context: Context,
        taskId: Long,
        triggeredDate: LocalDate,
        soundUriString: String?,
        isEnglish: Boolean
    ) {
        init(context)
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index == -1) return

        val task = tasks[index]
        val rule = task.repeatRule ?: return
        if (!rule.isInfinite) return

        val nextDate = rule.nextDateAfter(triggeredDate)
        val updatedReminders = task.reminders.toMutableList()
        if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
            updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
            val updatedTask = task.copy(reminders = updatedReminders)
            tasks[index] = updatedTask
            saveToDiskAsync(context.applicationContext)
            AlarmScheduler.scheduleTaskAlarms(context.applicationContext, updatedTask, soundUriString, isEnglish)
        }
    }

    fun cleanupPreviousDayCompleted(context: Context, soundUriString: String? = null) {
        val today = LocalDate.now()
        val weekStart = getStartOfCurrentWeek(context, today)
        var changed = false
        val iterator = tasks.listIterator()

        while (iterator.hasNext()) {
            val task = iterator.next()
            val rule = task.repeatRule

            if (rule != null && rule.isInfinite) {
                val validCompletedDates = task.completedDates.filterNot { it.isBefore(weekStart) }.toSet()
                val keptReminders = task.reminders
                    .filter { !it.date.isBefore(weekStart) }
                    .toMutableList()

                val nextUpcoming = if (rule.matchesDate(today)) today else rule.nextDateAfter(today.minusDays(1))
                if (keptReminders.none { it.date == nextUpcoming && it.time == rule.time }) {
                    keptReminders.add(ReminderSlot(date = nextUpcoming, time = rule.time))
                }

                val wasCompletedBeforeWeek = task.isCompleted &&
                    (task.completedDate == null || task.completedDate.isBefore(weekStart))

                if (wasCompletedBeforeWeek ||
                    keptReminders.size != task.reminders.size ||
                    validCompletedDates.size != task.completedDates.size
                ) {
                    val refreshed = task.copy(
                        reminders = keptReminders,
                        isCompleted = if (wasCompletedBeforeWeek) false else task.isCompleted,
                        completedDate = if (wasCompletedBeforeWeek) null else task.completedDate,
                        completedDates = validCompletedDates
                    )
                    iterator.set(refreshed)
                    AlarmScheduler.scheduleTaskAlarms(context.applicationContext, refreshed, soundUriString)
                    changed = true
                }
                continue
            }

            val remainingReminders = task.reminders.filterNot { slot ->
                slot.isDone && slot.date.isBefore(weekStart)
            }

            val effectiveCompletedDate = task.completedDate
                ?: task.reminders.maxOfOrNull { it.date }

            if (task.isCompleted && effectiveCompletedDate != null && effectiveCompletedDate.isBefore(weekStart)) {
                val futureReminders = remainingReminders.filter { !it.date.isBefore(weekStart) }
                if (futureReminders.isEmpty()) {
                    iterator.remove()
                } else {
                    iterator.set(
                        task.copy(
                            reminders = futureReminders,
                            isCompleted = false,
                            completedDate = null
                        )
                    )
                }
                changed = true
            } else if (remainingReminders.size != task.reminders.size) {
                if (remainingReminders.isEmpty()) {
                    iterator.remove()
                } else {
                    iterator.set(task.copy(reminders = remainingReminders))
                }
                changed = true
            }
        }

        if (changed) {
            saveToDiskAsync(context.applicationContext)
        }
    }

    private fun saveToDiskAsync(context: Context) {
        val snapshot = tasks.toList()
        ioScope.launch {
            val jsonArray = JSONArray()
            for (task in snapshot) {
                val taskObj = JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("isCompleted", task.isCompleted)
                    put("isImportant", task.isImportant)
                    put("isAlarm", task.isAlarm)
                    put("completedDate", task.completedDate?.toString() ?: "")
                    val completedDatesArr = JSONArray()
                    for (d in task.completedDates) {
                        completedDatesArr.put(d.toString())
                    }
                    put("completedDates", completedDatesArr)
                    val remindersArr = JSONArray()
                    for (slot in task.reminders) {
                        remindersArr.put(
                            JSONObject().apply {
                                put("id", slot.id)
                                put("date", slot.date.toString())
                                put("time", slot.time.toString())
                                put("isDone", slot.isDone)
                            }
                        )
                    }
                    put("reminders", remindersArr)
                    task.repeatRule?.let { rule ->
                        put(
                            "repeatRule",
                            JSONObject().apply {
                                put("frequency", rule.frequency.name)
                                put("baseDate", rule.baseDate.toString())
                                put("time", rule.time.toString())
                                put("isInfinite", rule.isInfinite)
                            }
                        )
                    }
                }
                jsonArray.put(taskObj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TASKS, jsonArray.toString())
                .apply()
        }
    }

    private fun loadFromDisk(context: Context) {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TASKS, null) ?: return
        try {
            val jsonArray = JSONArray(raw)
            val loaded = mutableListOf<Task>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val remindersArr = obj.getJSONArray("reminders")
                val slots = mutableListOf<ReminderSlot>()
                for (j in 0 until remindersArr.length()) {
                    val sObj = remindersArr.getJSONObject(j)
                    slots.add(
                        ReminderSlot(
                            id = sObj.getInt("id"),
                            date = LocalDate.parse(sObj.getString("date")),
                            time = LocalTime.parse(sObj.getString("time")),
                            isDone = sObj.optBoolean("isDone", false)
                        )
                    )
                }
                val completedDateStr = obj.optString("completedDate", "")
                val completedDatesSet = mutableSetOf<LocalDate>()
                val completedDatesArr = obj.optJSONArray("completedDates")
                if (completedDatesArr != null) {
                    for (k in 0 until completedDatesArr.length()) {
                        completedDatesSet.add(LocalDate.parse(completedDatesArr.getString(k)))
                    }
                }
                val ruleObj = obj.optJSONObject("repeatRule")
                val repeatRule = if (ruleObj != null) {
                    RepeatRule(
                        frequency = RepeatFrequency.valueOf(ruleObj.getString("frequency")),
                        baseDate = LocalDate.parse(ruleObj.getString("baseDate")),
                        time = LocalTime.parse(ruleObj.getString("time")),
                        isInfinite = ruleObj.optBoolean("isInfinite", true)
                    )
                } else {
                    null
                }
                loaded.add(
                    Task(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        reminders = slots,
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isImportant = obj.optBoolean("isImportant", false),
                        isAlarm = obj.optBoolean("isAlarm", false),
                        completedDate = if (completedDateStr.isNotEmpty()) LocalDate.parse(completedDateStr) else null,
                        completedDates = completedDatesSet,
                        repeatRule = repeatRule
                    )
                )
            }
            tasks.clear()
            tasks.addAll(loaded)
        } catch (_: Exception) {
        }
    }
}
3. AppStrings.kt (con cadenas de color dinámico, tipo alarma y sonido de alarma)
Kotlin
package com.javsta.taskering.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

data class AppStrings(
    val isEnglish: Boolean,
    val locale: Locale,
    // Navegación
    val navTasks: String,
    val navCalendar: String,
    val navSettings: String,
    // Pantalla Tareas
    val todayLabel: String,
    val tasksOfPrefix: String,
    val futureLabel: String,
    val addTaskDesc: String,
    val goToTodayDesc: String,
    val completeDesc: String,
    val importantTaskDesc: String,
    // Diálogos de tarea y repetición
    val newTaskTitle: String,
    val editTaskTitle: String,
    val taskNameLabel: String,
    val reminderTypeLabel: String,
    val reminderTypeNotification: String,
    val reminderTypeAlarm: String,
    val nextButton: String,
    val backButton: String,
    val cancelButton: String,
    val acceptButton: String,
    val saveButton: String,
    val applyButton: String,
    val repeatReminderButton: String,
    val addReminderButton: String,
    val addAnotherButton: String,
    val confirmedReminders: (Int) -> String,
    val andMoreReminders: (Int) -> String,
    val removeDesc: String,
    val repeatDialogTitle: String,
    val frequencyLabel: String,
    val repeatDaily: String,
    val repeatWeekly: String,
    val repeatMonthly: String,
    val repeatYearly: String,
    val repeatWeekdays: String,
    val repeatUntilDateOption: String,
    val selectEndDateButton: String,
    val repeatModeLabel: String,
    val repeatByCountOption: String,
    val repeatInfiniteOption: String,
    val repeatInfiniteBadge: String,
    val eventCountLabel: String,
    // Pantalla Calendario
    val weekHeadersMonday: List<String>,
    val weekHeadersSunday: List<String>,
    val eventsTodayTitle: String,
    val allowCalendarPermission: String,
    val noEventsRegistered: String,
    val allDayLabel: String,
    // Pantalla Configuración
    val settingsTitle: String,
    val appearanceTitle: String,
    val themeAuto: String,
    val themeDark: String,
    val themeLight: String,
    val firstDayOfWeekTitle: String,
    val sundayLabel: String,
    val mondayLabel: String,
    val themesColorTitle: String,
    val dynamicColorLabel: String,
    val selectedThemeDesc: String,
    val notificationsTitle: String,
    val defaultNotificationSound: String,
    val notificationSoundButton: (String) -> String,
    val notificationPickerTitle: String,
    val alarmSoundTitle: String,
    val defaultAlarmSound: String,
    val alarmSoundPickerTitle: String,
    val snoozeTitle: String,
    val snoozeDialogTitle: String,
    val snoozeButton: (String) -> String,
    val snoozeDefaultOption: String,
    val snoozeMinutesLabel: String,
    val snoozeShowSheetOption: String,
    val snoozeDefaultSummary: (Int) -> String,
    val snooze10Min: String,
    val snooze30Min: String,
    val snooze1Hour: String,
    val snooze3Hours: String,
    val languageTitle: String,
    val languageDefault: String,
    val languageSpanish: String,
    val languageEnglish: String,
    val calendarsTitle: String,
    val selectCalendarsButton: String,
    val calendarPermissionHint: String,
    // Alarmas y notificaciones
    val defaultReminderTitle: String,
    val alarmChannelName: String,
    val alarmChannelDesc: String,
    val completeAction: String,
    val editAction: String,
    val snoozeAction: String,
    val closeAction: String,
    // Errores de validación
    val pastDateError: String,
    val pastTimeError: String,
    val configureTimeFirstError: String
)

val SpanishStrings = AppStrings(
    isEnglish = false,
    locale = Locale("es", "ES"),
    navTasks = "Tareas",
    navCalendar = "Calendario",
    navSettings = "Configuración",
    todayLabel = "Hoy",
    tasksOfPrefix = "Tareas del",
    futureLabel = "Futuro",
    addTaskDesc = "Agregar tarea",
    goToTodayDesc = "Ir a hoy",
    completeDesc = "Completar",
    importantTaskDesc = "Tarea importante",
    newTaskTitle = "Nueva tarea",
    editTaskTitle = "Editar tarea",
    taskNameLabel = "Nombre de la tarea",
    reminderTypeLabel = "Tipo de recordatorio",
    reminderTypeNotification = "Tipo notificación",
    reminderTypeAlarm = "Tipo alarma",
    nextButton = "Siguiente",
    backButton = "Atrás",
    cancelButton = "Cancelar",
    acceptButton = "Aceptar",
    saveButton = "Guardar",
    applyButton = "Aplicar",
    repeatReminderButton = "Repetir recordatorio",
    addReminderButton = "Añadir",
    addAnotherButton = "Añadir otro",
    confirmedReminders = { count -> "Recordatorios confirmados ($count):" },
    andMoreReminders = { count -> "... y $count más" },
    removeDesc = "Quitar",
    repeatDialogTitle = "Repetir recordatorio",
    frequencyLabel = "Frecuencia:",
    repeatDaily = "Por día",
    repeatWeekly = "Por semana",
    repeatMonthly = "Por mes",
    repeatYearly = "Por año",
    repeatWeekdays = "Días laborables",
    repeatUntilDateOption = "Hasta una fecha",
    selectEndDateButton = "Seleccionar fecha",
    repeatModeLabel = "Duración:",
    repeatByCountOption = "Por número de eventos",
    repeatInfiniteOption = "Repetir infinitamente",
    repeatInfiniteBadge = "Infinito",
    eventCountLabel = "Número de eventos",
    weekHeadersMonday = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM"),
    weekHeadersSunday = listOf("DOM", "LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB"),
    eventsTodayTitle = "Eventos de hoy",
    allowCalendarPermission = "Permitir lectura de calendario",
    noEventsRegistered = "No hay eventos registrados.",
    allDayLabel = "Todo el día",
    settingsTitle = "Configuración",
    appearanceTitle = "Apariencia",
    themeAuto = "Automático",
    themeDark = "Oscuro",
    themeLight = "Claro",
    firstDayOfWeekTitle = "Primer día de la semana",
    sundayLabel = "Domingo",
    mondayLabel = "Lunes",
    themesColorTitle = "Temas",
    dynamicColorLabel = "Color dinámico",
    selectedThemeDesc = "Tema seleccionado",
    notificationsTitle = "Sonido de notificación",
    defaultNotificationSound = "Notificación por defecto",
    notificationSoundButton = { name -> "Sonido de notificación: $name" },
    notificationPickerTitle = "Sonido de notificación",
    alarmSoundTitle = "Sonido de alarma",
    defaultAlarmSound = "Alarma por defecto",
    alarmSoundPickerTitle = "Sonido de alarma",
    snoozeTitle = "Posponer recordatorio",
    snoozeDialogTitle = "Posponer recordatorio",
    snoozeButton = { label -> "Posponer: $label" },
    snoozeDefaultOption = "Predeterminado",
    snoozeMinutesLabel = "Minutos para posponer",
    snoozeShowSheetOption = "Mostrar pestaña de opciones",
    snoozeDefaultSummary = { min -> "Predeterminado ($min min)" },
    snooze10Min = "10 minutos",
    snooze30Min = "30 minutos",
    snooze1Hour = "1 hora",
    snooze3Hours = "3 horas",
    languageTitle = "Idioma",
    languageDefault = "Por defecto",
    languageSpanish = "Español",
    languageEnglish = "Inglés",
    calendarsTitle = "Calendarios",
    selectCalendarsButton = "Seleccionar calendarios",
    calendarPermissionHint = "Concede el permiso de calendario en la pestaña Calendario para ver tus cuentas aquí.",
    defaultReminderTitle = "Recordatorio",
    alarmChannelName = "Alarmas de Taskering",
    alarmChannelDesc = "Notificaciones de recordatorios programados",
    completeAction = "Completar",
    editAction = "Editar",
    snoozeAction = "Posponer",
    closeAction = "Cerrar",
    pastDateError = "No pueden configurarse fechas pasadas",
    pastTimeError = "No pueden configurarse horas pasadas",
    configureTimeFirstError = "Configure una hora"
)

val EnglishStrings = AppStrings(
    isEnglish = true,
    locale = Locale.US,
    navTasks = "Tasks",
    navCalendar = "Calendar",
    navSettings = "Settings",
    todayLabel = "Today",
    tasksOfPrefix = "Tasks for",
    futureLabel = "Upcoming",
    addTaskDesc = "Add task",
    goToTodayDesc = "Go to today",
    completeDesc = "Complete",
    importantTaskDesc = "Important task",
    newTaskTitle = "New task",
    editTaskTitle = "Edit task",
    taskNameLabel = "Task name",
    reminderTypeLabel = "Reminder type",
    reminderTypeNotification = "Notification type",
    reminderTypeAlarm = "Alarm type",
    nextButton = "Next",
    backButton = "Back",
    cancelButton = "Cancel",
    acceptButton = "Accept",
    saveButton = "Save",
    applyButton = "Apply",
    repeatReminderButton = "Repeat reminder",
    addReminderButton = "Add",
    addAnotherButton = "Add another",
    confirmedReminders = { count -> "Confirmed reminders ($count):" },
    andMoreReminders = { count -> "... and $count more" },
    removeDesc = "Remove",
    repeatDialogTitle = "Repeat reminder",
    frequencyLabel = "Frequency:",
    repeatDaily = "Daily",
    repeatWeekly = "Weekly",
    repeatMonthly = "Monthly",
    repeatYearly = "Yearly",
    repeatWeekdays = "Weekdays (Mon–Fri)",
    repeatUntilDateOption = "Until a date",
    selectEndDateButton = "Select date",
    repeatModeLabel = "Duration:",
    repeatByCountOption = "By number of events",
    repeatInfiniteOption = "Repeat infinitely",
    repeatInfiniteBadge = "Infinite",
    eventCountLabel = "Number of events",
    weekHeadersMonday = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
    weekHeadersSunday = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"),
    eventsTodayTitle = "Events today",
    allowCalendarPermission = "Allow calendar access",
    noEventsRegistered = "No events scheduled.",
    allDayLabel = "All day",
    settingsTitle = "Settings",
    appearanceTitle = "Appearance",
    themeAuto = "Automatic",
    themeDark = "Dark",
    themeLight = "Light",
    firstDayOfWeekTitle = "First day of the week",
    sundayLabel = "Sunday",
    mondayLabel = "Monday",
    themesColorTitle = "Themes",
    dynamicColorLabel = "Dynamic color",
    selectedThemeDesc = "Selected theme",
    notificationsTitle = "Notification sound",
    defaultNotificationSound = "Default notification",
    notificationSoundButton = { name -> "Notification sound: $name" },
    notificationPickerTitle = "Notification sound",
    alarmSoundTitle = "Alarm sound",
    defaultAlarmSound = "Default alarm",
    alarmSoundPickerTitle = "Alarm sound",
    snoozeTitle = "Snooze reminder",
    snoozeDialogTitle = "Snooze reminder",
    snoozeButton = { label -> "Snooze: $label" },
    snoozeDefaultOption = "Default",
    snoozeMinutesLabel = "Minutes to snooze",
    snoozeShowSheetOption = "Show options sheet",
    snoozeDefaultSummary = { min -> "Default ($min min)" },
    snooze10Min = "10 minutes",
    snooze30Min = "30 minutes",
    snooze1Hour = "1 hour",
    snooze3Hours = "3 hours",
    languageTitle = "Language",
    languageDefault = "Default",
    languageSpanish = "Spanish",
    languageEnglish = "English",
    calendarsTitle = "Calendars",
    selectCalendarsButton = "Select calendars",
    calendarPermissionHint = "Grant calendar permission in the Calendar tab to see your accounts here.",
    defaultReminderTitle = "Reminder",
    alarmChannelName = "Taskering Alarms",
    alarmChannelDesc = "Scheduled reminder notifications",
    completeAction = "Complete",
    editAction = "Edit",
    snoozeAction = "Snooze",
    closeAction = "Close",
    pastDateError = "Past dates cannot be set",
    pastTimeError = "Past times cannot be set",
    configureTimeFirstError = "Please set a time first"
)

val LocalStrings = staticCompositionLocalOf { SpanishStrings }
4. AppNavigation.kt (con useDynamicColor y selectedAlarmSoundUri)
Kotlin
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
private const val KEY_ALARM_SOUND_URI = "alarm_sound_uri"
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
    var selectedAlarmSoundUri by remember {
        mutableStateOf(prefs.getString(KEY_ALARM_SOUND_URI, null))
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
                    selectedAlarmSoundUri = selectedAlarmSoundUri,
                    onAlarmSoundSelected = { uri ->
                        selectedAlarmSoundUri = uri
                        prefs.edit().putString(KEY_ALARM_SOUND_URI, uri).apply()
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
5. SettingsScreen.kt (con interruptor de color dinámico y selector de sonido de alarma)
Kotlin
package com.javsta.taskering.ui.screen3_config

import android.app.Activity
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
    accentColors: List<Color>,
    selectedAccentIndex: Int,
    onAccentSelected: (Int) -> Unit,
    selectedSoundUri: String?,
    onSoundSelected: (String?) -> Unit,
    selectedAlarmSoundUri: String?,
    onAlarmSoundSelected: (String?) -> Unit,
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
    var showCalendarsDialog by remember { mutableStateOf(false) }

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

    val defaultAlarmUri = remember {
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    var alarmSoundName by remember(strings) { mutableStateOf(strings.defaultAlarmSound) }
    LaunchedEffect(selectedAlarmSoundUri, strings) {
        alarmSoundName = withContext(Dispatchers.IO) {
            val activeUri = if (!selectedAlarmSoundUri.isNullOrEmpty()) Uri.parse(selectedAlarmSoundUri) else defaultAlarmUri
            if (activeUri != null) {
                RingtoneManager.getRingtone(context, activeUri)?.getTitle(context) ?: strings.defaultAlarmSound
            } else {
                strings.defaultAlarmSound
            }
        }
    }

    val alarmRingtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            onAlarmSoundSelected(uri?.toString())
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

        Spacer(modifier = Modifier.height(12.dp))

        // Sonido de alarma
        Text(strings.alarmSoundTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val currentUri = if (!selectedAlarmSoundUri.isNullOrEmpty()) Uri.parse(selectedAlarmSoundUri) else defaultAlarmUri
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, strings.alarmSoundPickerTitle)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultAlarmUri)
                }
                alarmRingtoneLauncher.launch(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(alarmSoundName)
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
}
6. TasksScreen_5.kt (con selector "Tipo notificación" / "Tipo alarma" en el paso 1)
Kotlin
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
            onDismiss = { showAddDialog = false },
            onConfirm = { title, slots, repeatRule, isAlarm ->
                val newTask = Task(title = title, reminders = slots, repeatRule = repeatRule, isAlarm = isAlarm)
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
            onDismiss = { editingTask = null },
            onConfirm = { title, slots, repeatRule, isAlarm ->
                AlarmScheduler.cancelTaskAlarms(context, taskToEdit)

                val currentDay = LocalDate.now()
                val nowTime = LocalTime.now()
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

                val updated = taskToEdit.copy(
                    title = title,
                    reminders = slots,
                    repeatRule = repeatRule,
                    isAlarm = isAlarm,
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
    onCompleteToggle: () -> Unit,
    onImportantToggle: () -> Unit,
    onEditRequest: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pageBgColor = MaterialTheme.colorScheme.background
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
            task.completedDates.contains(displayDate)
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
                                    "${entry.date} %02d:%02d".format(entry.time.hour, entry.time.minute)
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
    onDismiss: () -> Unit,
    onConfirm: (String, List<ReminderSlot>, RepeatRule?, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var step by remember { mutableIntStateOf(initialStep) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var isAlarm by remember { mutableStateOf(initialTask?.isAlarm ?: false) }
    var repeatRule by remember { mutableStateOf(initialTask?.repeatRule) }
    var editingSlotId by remember { mutableStateOf<Int?>(null) }
    val reminderList = remember {
        mutableStateListOf<ReminderSlot>().apply {
            if (initialTask != null) addAll(initialTask.reminders)
        }
    }

    val initialMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    var initialHour by remember { mutableIntStateOf(0) }
    var initialMinute by remember { mutableIntStateOf(0) }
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
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text(strings.taskNameLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.reminderTypeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isAlarm = false }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = !isAlarm,
                                onClick = { isAlarm = false }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.reminderTypeNotification)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isAlarm = true }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = isAlarm,
                                onClick = { isAlarm = true }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.reminderTypeAlarm)
                        }
                    }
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
                                            append("$nextDate • %02d:%02d".format(infiniteRule.time.hour, infiniteRule.time.minute))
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
                                        text = "${slot.date} • %02d:%02d".format(slot.time.hour, slot.time.minute),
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
                            val finalSlots = reminderList.toMutableList()
                            if (finalSlots.isEmpty()) {
                                val millis = datePickerState.selectedDateMillis
                                if (millis != null) {
                                    val currentD = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                    val currentT = LocalTime.of(timePickerState.hour, timePickerState.minute)
                                    finalSlots.add(ReminderSlot(date = currentD, time = currentT))
                                }
                            }
                            if (title.isNotBlank() && finalSlots.isNotEmpty()) {
                                onConfirm(title, finalSlots, repeatRule, isAlarm)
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
            onApplyRepeat = { frequency, mode, eventCount, endDate ->
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)

                when (mode) {
                    RepeatEndMode.INFINITE -> {
                        if (reminderList.none { it.date == currentBaseDate && it.time == time }) {
                            reminderList.add(ReminderSlot(date = currentBaseDate, time = time))
                        }
                        repeatRule = RepeatRule(
                            frequency = frequency,
                            baseDate = currentBaseDate,
                            time = time,
                            isInfinite = true
                        )
                    }
                    RepeatEndMode.COUNT -> {
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = ArrayList<ReminderSlot>(eventCount)
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        repeat(eventCount) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
                        }
                        reminderList.addAll(newSlots)
                    }
                    RepeatEndMode.UNTIL_DATE -> {
                        val safeEndDate = if (endDate != null && !endDate.isBefore(currentBaseDate)) endDate else currentBaseDate
                        val existingKeys = reminderList.mapTo(HashSet()) { it.date to it.time }
                        val newSlots = mutableListOf<ReminderSlot>()
                        val tempRule = RepeatRule(frequency, currentBaseDate, time, false)
                        var candidate = if (frequency == RepeatFrequency.WEEKDAYS &&
                            (currentBaseDate.dayOfWeek == DayOfWeek.SATURDAY || currentBaseDate.dayOfWeek == DayOfWeek.SUNDAY)
                        ) {
                            tempRule.nextDateAfter(currentBaseDate)
                        } else {
                            currentBaseDate
                        }
                        while (!candidate.isAfter(safeEndDate) && newSlots.size < 365) {
                            if (existingKeys.add(candidate to time)) {
                                newSlots.add(ReminderSlot(date = candidate, time = time))
                            }
                            candidate = tempRule.nextDateAfter(candidate)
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
    onApplyRepeat: (RepeatFrequency, RepeatEndMode, Int, LocalDate?) -> Unit
) {
    val strings = LocalStrings.current
    var selectedFrequency by remember { mutableStateOf(RepeatFrequency.DAILY) }
    var endMode by remember { mutableStateOf(RepeatEndMode.COUNT) }
    var countText by remember { mutableStateOf("5") }
    var endDate by remember(baseDate) { mutableStateOf(baseDate.plusWeeks(1)) }
    var showEndDateCalendar by remember { mutableStateOf(false) }

    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("dd MMM yyyy", strings.locale)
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
                    onApplyRepeat(selectedFrequency, endMode, count, if (endMode == RepeatEndMode.UNTIL_DATE) endDate else null)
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
   
Task.kt
+ 4
Siguiente paso
Cuando quieras que conectemos el disparo real de la ventana flotante transparente (AlarmActivity.kt) con el sonido de alarma, compárteme tus archivos AlarmScheduler.kt, AlarmReceiver.kt, AlarmActionReceiver.kt y AndroidManifest.xml.

Aquí tienes los archivos de alarma

¡Excelente! Con estos archivos ya tenemos todo para que el recordatorio tipo alarma funcione de extremo a extremo.

Aquí tienes los archivos completos y listos para copiar y pegar:

AlarmActivity.kt (nuevo archivo: ventana flotante transparente, tamaño un poco menor al ancho de pantalla y alto un poco menor al ancho, sonido de alarma en bucle, y botones Completar, Editar y Posponer).

AlarmScheduler.kt (actualizado para pasar IS_ALARM).

AlarmReceiver.kt (actualizado para abrir AlarmActivity cuando isAlarm == true, y mandar notificación normal cuando isAlarm == false).

AlarmActionReceiver.kt (actualizado para conservar isAlarm al posponer).

SnoozeActivity.kt (actualizado para conservar isAlarm al posponer desde la pestaña inferior).

Fragmento para registrar AlarmActivity en tu AndroidManifest.xml.

1. Nuevo archivo: AlarmActivity.kt (en com.javsta.taskering.alarm)
Kotlin
package com.javsta.taskering.alarm

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javsta.taskering.MainActivity
import com.javsta.taskering.domain.TaskRepository
import java.time.LocalDate

class AlarmActivity : ComponentActivity() {
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Permite mostrar la ventana sobre la pantalla de bloqueo y encenderla
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val taskId = intent.getLongExtra("TASK_ID", -1L)
        val alarmId = intent.getIntExtra("ALARM_ID", -1)
        val title = intent.getStringExtra("TASK_TITLE") ?: "Taskering"
        val soundUri = intent.getStringExtra("SOUND_URI")
        val isEnglish = intent.getBooleanExtra("IS_ENGLISH", false)

        val prefs = getSharedPreferences(AlarmActionReceiver.PREFS_NAME, Context.MODE_PRIVATE)
        val alarmSoundUriStr = prefs.getString("alarm_sound_uri", null)
        val showSnoozeSheet = prefs.getBoolean(
            AlarmActionReceiver.KEY_SNOOZE_SHOW_SHEET,
            AlarmActionReceiver.DEFAULT_SNOOZE_SHOW_SHEET
        )
        val snoozeMinutes = prefs.getInt(
            AlarmActionReceiver.KEY_SNOOZE_MINUTES,
            AlarmActionReceiver.DEFAULT_SNOOZE_MINUTES
        )

        startAlarmSound(alarmSoundUriStr)

        val completeText = if (isEnglish) "Complete" else "Completar"
        val editText = if (isEnglish) "Edit" else "Editar"
        val snoozeText = if (isEnglish) "Snooze" else "Posponer"

        setContent {
            val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colorScheme) {
                AlarmPopupContent(
                    title = title,
                    completeText = completeText,
                    editText = editText,
                    snoozeText = snoozeText,
                    onComplete = {
                        stopAlarmSound()
                        if (taskId != -1L && alarmId != -1) {
                            if (TaskRepository.tasks.isEmpty()) {
                                TaskRepository.init(applicationContext)
                            }
                            val existingTask = TaskRepository.tasks.firstOrNull { it.id == taskId }
                            if (existingTask?.repeatRule?.isInfinite == true) {
                                val updated = TaskRepository.completeTaskForDate(
                                    context = applicationContext,
                                    taskId = taskId,
                                    date = LocalDate.now()
                                )
                                if (updated != null) {
                                    AlarmScheduler.cancelTaskAlarms(applicationContext, existingTask)
                                    AlarmScheduler.scheduleTaskAlarms(
                                        context = applicationContext,
                                        task = updated,
                                        soundUriString = soundUri,
                                        isEnglish = isEnglish
                                    )
                                }
                            } else {
                                TaskRepository.completeReminderSlot(applicationContext, taskId, alarmId, soundUri)
                                val task = TaskRepository.tasks.firstOrNull { it.id == taskId }
                                if (task != null && !task.isCompleted) {
                                    val hasOtherPending = task.reminders.any { !it.isDone && it.id != alarmId }
                                    if (!hasOtherPending) {
                                        TaskRepository.toggleTaskComplete(applicationContext, taskId)
                                        AlarmScheduler.cancelTaskAlarms(applicationContext, task)
                                    }
                                }
                            }
                            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            nm.cancel(alarmId)
                        }
                        finish()
                    },
                    onEdit = {
                        stopAlarmSound()
                        val editIntent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra("OPEN_EDIT_TASK_ID", taskId)
                            putExtra("NOTIFICATION_ALARM_ID", alarmId)
                        }
                        startActivity(editIntent)
                        finish()
                    },
                    onSnooze = {
                        stopAlarmSound()
                        if (showSnoozeSheet) {
                            val snoozeSheetIntent = Intent(this, SnoozeActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra("TASK_ID", taskId)
                                putExtra("ALARM_ID", alarmId)
                                putExtra("TASK_TITLE", title)
                                putExtra("SOUND_URI", soundUri)
                                putExtra("IS_ENGLISH", isEnglish)
                                putExtra("IS_ALARM", true)
                            }
                            startActivity(snoozeSheetIntent)
                        } else {
                            AlarmActionReceiver.scheduleSnooze(
                                context = applicationContext,
                                taskId = taskId,
                                alarmId = alarmId,
                                title = title,
                                soundUri = soundUri,
                                isEnglish = isEnglish,
                                snoozeMinutes = snoozeMinutes,
                                isAlarm = true
                            )
                        }
                        finish()
                    }
                )
            }
        }
    }

    private fun startAlarmSound(alarmSoundUriStr: String?) {
        val uri: Uri? = if (!alarmSoundUriStr.isNullOrEmpty()) {
            Uri.parse(alarmSoundUriStr)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        if (uri == null) return

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmActivity, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
        }
    }

    private fun stopAlarmSound() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    override fun onDestroy() {
        stopAlarmSound()
        super.onDestroy()
    }
}

@Composable
private fun AlarmPopupContent(
    title: String,
    completeText: String,
    editText: String,
    snoozeText: String,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onSnooze: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val popupWidth = configuration.screenWidthDp.dp * 0.88f
    val popupHeight = popupWidth * 0.86f

    // Contorno/fondo exterior completamente transparente
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .width(popupWidth)
                .height(popupHeight),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onComplete,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(completeText)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEdit,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(editText)
                        }
                        FilledTonalButton(
                            onClick = onSnooze,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(snoozeText)
                        }
                    }
                }
            }
        }
    }
}
2. AlarmScheduler.kt (completo)
Kotlin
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
                putExtra("IS_ALARM", task.isAlarm)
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
        task.reminders.forEach { slot ->
            val intent = Intent(context, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                slot.id,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
```[cite: 16]

---

### 3. `AlarmReceiver.kt` (completo)

```kotlin
package com.javsta.taskering.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.javsta.taskering.MainActivity
import com.javsta.taskering.R
import com.javsta.taskering.domain.TaskRepository
import java.time.LocalDate

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isEnglish = intent.getBooleanExtra("IS_ENGLISH", false)
        val isAlarm = intent.getBooleanExtra("IS_ALARM", false)
        val defaultTitle = if (isEnglish) "Taskering Reminder" else "Recordatorio de Taskering"
        val channelName = if (isEnglish) "Taskering Alarms" else "Alarmas de Taskering"
        val channelDesc = if (isEnglish) "Scheduled reminder notifications" else "Notificaciones de recordatorios programados"
        val completeText = if (isEnglish) "Complete" else "Completar"
        val editText = if (isEnglish) "Edit" else "Editar"
        val snoozeText = if (isEnglish) "Snooze" else "Posponer"

        val taskId = intent.getLongExtra("TASK_ID", -1L)
        val title = intent.getStringExtra("TASK_TITLE") ?: defaultTitle
        val alarmId = intent.getIntExtra("ALARM_ID", 1001)
        val soundUri = intent.getStringExtra("SOUND_URI")

        if (taskId != -1L) {
            TaskRepository.scheduleNextInfiniteOccurrence(
                context = context,
                taskId = taskId,
                triggeredDate = LocalDate.now(),
                soundUriString = soundUri,
                isEnglish = isEnglish
            )
        }

        // Si es Tipo Alarma, abrimos la ventana flotante con contorno transparente y sonido de alarma
        if (isAlarm) {
            val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("TASK_ID", taskId)
                putExtra("TASK_TITLE", title)
                putExtra("ALARM_ID", alarmId)
                putExtra("SOUND_URI", soundUri)
                putExtra("IS_ENGLISH", isEnglish)
            }
            context.startActivity(alarmIntent)
            return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            alarmId + 200000,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Botón 1: Completar
        val completeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = AlarmActionReceiver.ACTION_COMPLETE
            putExtra("TASK_ID", taskId)
            putExtra("ALARM_ID", alarmId)
            putExtra("SOUND_URI", soundUri)
            putExtra("IS_ENGLISH", isEnglish)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 50000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Botón 2: Editar
        val editIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("OPEN_EDIT_TASK_ID", taskId)
            putExtra("NOTIFICATION_ALARM_ID", alarmId)
        }
        val editPendingIntent = PendingIntent.getActivity(
            context,
            alarmId + 150000,
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Botón 3: Posponer (según configuración: directo o con pestaña inferior)
        val prefs = context.getSharedPreferences(AlarmActionReceiver.PREFS_NAME, Context.MODE_PRIVATE)
        val showSnoozeSheet = prefs.getBoolean(
            AlarmActionReceiver.KEY_SNOOZE_SHOW_SHEET,
            AlarmActionReceiver.DEFAULT_SNOOZE_SHOW_SHEET
        )

        val snoozePendingIntent = if (showSnoozeSheet) {
            val snoozeSheetIntent = Intent(context, SnoozeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("TASK_ID", taskId)
                putExtra("ALARM_ID", alarmId)
                putExtra("TASK_TITLE", title)
                putExtra("SOUND_URI", soundUri)
                putExtra("IS_ENGLISH", isEnglish)
                putExtra("IS_ALARM", false)
            }
            PendingIntent.getActivity(
                context,
                alarmId + 100000,
                snoozeSheetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            val snoozeDirectIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                action = AlarmActionReceiver.ACTION_SNOOZE
                putExtra("TASK_ID", taskId)
                putExtra("ALARM_ID", alarmId)
                putExtra("TASK_TITLE", title)
                putExtra("SOUND_URI", soundUri)
                putExtra("IS_ENGLISH", isEnglish)
                putExtra("IS_ALARM", false)
            }
            PendingIntent.getBroadcast(
                context,
                alarmId + 100000,
                snoozeDirectIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val effectiveUri = if (!soundUri.isNullOrEmpty()) {
            Uri.parse(soundUri)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val channelId = if (soundUri.isNullOrEmpty()) {
            "taskering_alarms_v2"
        } else {
            "taskering_alarms_${soundUri.hashCode()}"
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (notificationManager.getNotificationChannel(channelId) == null) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = channelDesc
                setSound(effectiveUri, audioAttributes)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_taskering)
            .setContentTitle("Taskering")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openAppPendingIntent)
            .addAction(android.R.drawable.ic_menu_send, completeText, completePendingIntent)
            .addAction(android.R.drawable.ic_menu_edit, editText, editPendingIntent)
            .addAction(android.R.drawable.ic_popup_reminder, snoozeText, snoozePendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(alarmId, notification)
    }
}
```[cite: 18]

---

### 4. `AlarmActionReceiver.kt` (completo)

```kotlin
package com.javsta.taskering.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.javsta.taskering.domain.TaskRepository
import java.time.LocalDate

class AlarmActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_COMPLETE = "com.javsta.taskering.ACTION_COMPLETE"
        const val ACTION_SNOOZE = "com.javsta.taskering.ACTION_SNOOZE"
        const val PREFS_NAME = "taskering_prefs"
        const val KEY_SNOOZE_MINUTES = "snooze_minutes"
        const val KEY_SNOOZE_SHOW_SHEET = "snooze_show_sheet"
        const val DEFAULT_SNOOZE_MINUTES = 10
        const val DEFAULT_SNOOZE_SHOW_SHEET = false

        fun scheduleSnooze(
            context: Context,
            taskId: Long,
            alarmId: Int,
            title: String?,
            soundUri: String?,
            isEnglish: Boolean,
            snoozeMinutes: Int,
            isAlarm: Boolean = false
        ) {
            val safeMinutes = snoozeMinutes.coerceAtLeast(1)
            val triggerMillis = System.currentTimeMillis() + safeMinutes * 60_000L
            val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("TASK_ID", taskId)
                putExtra("TASK_TITLE", title)
                putExtra("ALARM_ID", alarmId)
                putExtra("SOUND_URI", soundUri)
                putExtra("IS_ENGLISH", isEnglish)
                putExtra("IS_ALARM", isAlarm)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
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

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("TASK_ID", -1L)
        val alarmId = intent.getIntExtra("ALARM_ID", -1)
        val title = intent.getStringExtra("TASK_TITLE")
        val soundUri = intent.getStringExtra("SOUND_URI")
        val isEnglish = intent.getBooleanExtra("IS_ENGLISH", false)
        val isAlarm = intent.getBooleanExtra("IS_ALARM", false)

        when (intent.action) {
            ACTION_COMPLETE, null -> {
                if (taskId != -1L && alarmId != -1) {
                    if (TaskRepository.tasks.isEmpty()) {
                        TaskRepository.init(context.applicationContext)
                    }

                    val existingTask = TaskRepository.tasks.firstOrNull { it.id == taskId }
                    if (existingTask?.repeatRule?.isInfinite == true) {
                        val updated = TaskRepository.completeTaskForDate(
                            context = context,
                            taskId = taskId,
                            date = LocalDate.now()
                        )
                        if (updated != null) {
                            AlarmScheduler.cancelTaskAlarms(context, existingTask)
                            AlarmScheduler.scheduleTaskAlarms(
                                context = context,
                                task = updated,
                                soundUriString = soundUri,
                                isEnglish = isEnglish
                            )
                        }
                    } else {
                        TaskRepository.completeReminderSlot(context, taskId, alarmId, soundUri)

                        val task = TaskRepository.tasks.firstOrNull { it.id == taskId }
                        if (task != null && !task.isCompleted) {
                            val hasOtherPending = task.reminders.any { !it.isDone && it.id != alarmId }
                            if (!hasOtherPending) {
                                TaskRepository.toggleTaskComplete(context, taskId)
                                AlarmScheduler.cancelTaskAlarms(context, task)
                            }
                        }
                    }
                }
            }
            ACTION_SNOOZE -> {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val snoozeMinutes = prefs.getInt(KEY_SNOOZE_MINUTES, DEFAULT_SNOOZE_MINUTES)
                scheduleSnooze(context, taskId, alarmId, title, soundUri, isEnglish, snoozeMinutes, isAlarm)
            }
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (alarmId != -1) {
            notificationManager.cancel(alarmId)
        }
    }
}
```[cite: 19]

---

### 5. `SnoozeActivity.kt` (completo)

```kotlin
package com.javsta.taskering.alarm

import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class SnoozeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val taskId = intent.getLongExtra("TASK_ID", -1L)
        val alarmId = intent.getIntExtra("ALARM_ID", -1)
        val title = intent.getStringExtra("TASK_TITLE")
        val soundUri = intent.getStringExtra("SOUND_URI")
        val isEnglish = intent.getBooleanExtra("IS_ENGLISH", false)
        val isAlarm = intent.getBooleanExtra("IS_ALARM", false)

        val prefs = getSharedPreferences(AlarmActionReceiver.PREFS_NAME, Context.MODE_PRIVATE)
        val defaultSnoozeMinutes = prefs.getInt(
            AlarmActionReceiver.KEY_SNOOZE_MINUTES,
            AlarmActionReceiver.DEFAULT_SNOOZE_MINUTES
        )

        val options = if (isEnglish) {
            listOf(
                10 to "10 minutes",
                30 to "30 minutes",
                60 to "1 hour",
                180 to "3 hours",
                1440 to "1 day"
            )
        } else {
            listOf(
                10 to "10 minutos",
                30 to "30 minutos",
                60 to "1 hora",
                180 to "3 horas",
                1440 to "1 día"
            )
        }

        val initialSelected = if (options.any { it.first == defaultSnoozeMinutes }) {
            defaultSnoozeMinutes
        } else {
            10
        }

        val sheetTitle = if (isEnglish) "Snooze reminder" else "Posponer recordatorio"
        val cancelLabel = if (isEnglish) "Cancel" else "Cancelar"
        val acceptLabel = if (isEnglish) "Accept" else "Aceptar"

        setContent {
            val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            var selectedMinutes by remember { mutableIntStateOf(initialSelected) }

            MaterialTheme(colorScheme = colorScheme) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finish() }
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                                    .align(Alignment.CenterHorizontally)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = sheetTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (!title.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            options.forEach { (minutes, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedMinutes = minutes }
                                        .padding(vertical = 6.dp, horizontal = 4.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedMinutes == minutes,
                                        onClick = { selectedMinutes = minutes }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { finish() }) {
                                    Text(cancelLabel)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (alarmId != -1) {
                                            AlarmActionReceiver.scheduleSnooze(
                                                context = applicationContext,
                                                taskId = taskId,
                                                alarmId = alarmId,
                                                title = title,
                                                soundUri = soundUri,
                                                isEnglish = isEnglish,
                                                snoozeMinutes = selectedMinutes,
                                                isAlarm = isAlarm
                                            )
                                            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                            nm.cancel(alarmId)
                                        }
                                        finish()
                                    }
                                ) {
                                    Text(acceptLabel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
