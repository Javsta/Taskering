package com.javsta.taskering.ui.screen3_config

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javsta.taskering.ui.screen2_cal.DeviceCalendarInfo
import com.javsta.taskering.ui.screen2_cal.fetchAvailableCalendars
import com.javsta.taskering.ui.theme.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    selectedTheme: Int,
    onThemeSelected: (Int) -> Unit,
    selectedLanguage: Int,
    onLanguageSelected: (Int) -> Unit,
    accentColors: List<Color>,
    selectedAccentIndex: Int,
    onAccentSelected: (Int) -> Unit,
    selectedSoundUri: String?,
    onSoundSelected: (String?) -> Unit,
    selectedCalendarIds: MutableList<Long>,
    initializedCalendars: Boolean,
    onInitCalendars: (List<Long>) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    var calendarsExpanded by remember { mutableStateOf(false) }
    var languageExpanded by remember { mutableStateOf(false) }

    val themeSegments = remember(strings) {
        listOf(
            Pair(strings.themeAuto, 0),
            Pair(strings.themeDark, 2),
            Pair(strings.themeLight, 1)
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
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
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

        // Sección Temas: 8 cuadros organizados en columnas de 4
        Text(strings.themesColorTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            accentColors.chunked(4).forEachIndexed { rowIndex, rowColors ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowColors.forEachIndexed { colIndex, color ->
                        val globalIndex = rowIndex * 4 + colIndex
                        val isSelected = selectedAccentIndex == globalIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.4f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onAccentSelected(globalIndex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = strings.selectedThemeDesc,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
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
            Text(strings.notificationSoundButton(soundName))
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Apartado Idioma
        Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { languageExpanded = !languageExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(languageOptions.getOrElse(selectedLanguage) { strings.languageDefault })
                Icon(
                    imageVector = if (languageExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }
        }

        AnimatedVisibility(visible = languageExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                languageOptions.forEachIndexed { index, label ->
                    val isSelected = selectedLanguage == index
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLanguageSelected(index)
                                languageExpanded = false
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                onLanguageSelected(index)
                                languageExpanded = false
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Apartado Calendarios
        Text(strings.calendarsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { calendarsExpanded = !calendarsExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.selectCalendarsButton)
                Icon(
                    imageVector = if (calendarsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }
        }

        AnimatedVisibility(visible = calendarsExpanded) {
            if (availableCalendars.isEmpty()) {
                Text(
                    text = strings.calendarPermissionHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    availableCalendars.forEach { cal ->
                        val isChecked = selectedCalendarIds.contains(cal.id)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) selectedCalendarIds.remove(cal.id)
                                    else selectedCalendarIds.add(cal.id)
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) selectedCalendarIds.add(cal.id)
                                    else selectedCalendarIds.remove(cal.id)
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
        }
    }
}
