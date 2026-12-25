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
