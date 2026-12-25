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
                    FilledTonalButton(
                        onClick = onSnooze,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(snoozeText)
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
                        Button(
                            onClick = onComplete,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(completeText)
                        }
                    }
                }
            }
        }
    }
}
