package com.javsta.taskering.ui.screen3_config

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javsta.taskering.ui.screen2_cal.fetchAvailableCalendars

@Composable
fun SettingsScreen(
    selectedTheme: Int, // 0 = Automático, 1 = Claro, 2 = Oscuro
    onThemeSelected: (Int) -> Unit,
    selectedSoundUri: String?,
    onSoundSelected: (String?) -> Unit,
    selectedCalendarIds: MutableList<Long>,
    initializedCalendars: Boolean,
    onInitCalendars: (List<Long>) -> Unit
) {
    val context = LocalContext.current
    var themeMenuExpanded by remember { mutableStateOf(false) }
    val themeOptions = listOf("Automático", "Claro", "Oscuro")

    val availableCalendars = remember { fetchAvailableCalendars(context) }
    LaunchedEffect(availableCalendars) {
        if (!initializedCalendars && availableCalendars.isNotEmpty()) {
            onInitCalendars(availableCalendars.map { it.id })
        }
    }

    val soundName = remember(selectedSoundUri) {
        if (selectedSoundUri != null) {
            RingtoneManager.getRingtone(context, Uri.parse(selectedSoundUri))?.getTitle(context) ?: "Personalizado"
        } else {
            "Predeterminado del sistema"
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

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Configuración", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(20.dp))

        // Selector de tema en un botón desplegable
        Text("Apariencia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        Box {
            OutlinedButton(
                onClick = { themeMenuExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tema: ${themeOptions[selectedTheme]}")
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            }
            DropdownMenu(
                expanded = themeMenuExpanded,
                onDismissRequest = { themeMenuExpanded = false }
            ) {
                themeOptions.forEachIndexed { index, label ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onThemeSelected(index)
                            themeMenuExpanded = false
                        }
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Sonido de notificación
        Text("Notificaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Sonido de Taskering")
                }
                ringtoneLauncher.launch(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sonido de notificación: $soundName")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Selección de calendarios visibles en Pantalla 2
        Text("Calendarios visibles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        if (availableCalendars.isEmpty()) {
            Text(
                text = "Concede el permiso de calendario en la pestaña Calendario para ver tus cuentas aquí.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(availableCalendars) { cal ->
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
