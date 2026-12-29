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
