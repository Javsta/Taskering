package com.javsta.taskering.alarm

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.javsta.taskering.domain.TaskRepository

class AlarmActivity : ComponentActivity() {
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null

    private var taskIdState by mutableLongStateOf(-1L)
    private var alarmIdState by mutableIntStateOf(-1)
    private var titleState by mutableStateOf("Recordatorio")
    private var isEnglishState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        applyAlarmIntent(intent)

        setContent {
            val isEnglish = isEnglishState
            val completeLabel = if (isEnglish) "Complete" else "Completar"
            val closeLabel = if (isEnglish) "Close" else "Cerrar"

            MaterialTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1A237E))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "TASKERING",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF90CAF9)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = titleState,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(48.dp))

                        Button(
                            onClick = {
                                if (taskIdState != -1L && alarmIdState != -1) {
                                    TaskRepository.completeReminderSlot(
                                        applicationContext,
                                        taskIdState,
                                        alarmIdState
                                    )
                                }
                                dismissNotificationAndClose(alarmIdState)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(completeLabel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { dismissNotificationAndClose(alarmIdState) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(closeLabel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyAlarmIntent(intent)
    }

    private fun applyAlarmIntent(intent: Intent) {
        isEnglishState = intent.getBooleanExtra("IS_ENGLISH", false)
        taskIdState = intent.getLongExtra("TASK_ID", -1L)
        alarmIdState = intent.getIntExtra("ALARM_ID", -1)
        val defaultTitle = if (isEnglishState) "Reminder" else "Recordatorio"
        titleState = intent.getStringExtra("TASK_TITLE") ?: defaultTitle
        stopAlarmSound()
        startAlarmSound(intent.getStringExtra("SOUND_URI"))
    }

    private fun dismissNotificationAndClose(alarmId: Int) {
        stopAlarmSound()
        if (alarmId != -1) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(alarmId)
        }
        finish()
    }

    private fun startAlarmSound(soundUriStr: String?) {
        val uri: Uri = if (!soundUriStr.isNullOrEmpty()) {
            Uri.parse(soundUriStr)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            if (currentVol == 0) {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                audioManager.setStreamVolume(
                    AudioManager.STREAM_ALARM,
                    (maxVol * 0.7).toInt().coerceAtLeast(1),
                    0
                )
            }

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                setOnPreparedListener { it.start() }
                setOnErrorListener { _, _, _ ->
                    playFallbackRingtone(uri)
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            playFallbackRingtone(uri)
        }
    }

    private fun playFallbackRingtone(uri: Uri) {
        try {
            fallbackRingtone = RingtoneManager.getRingtone(applicationContext, uri)?.apply {
                play()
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
        try {
            fallbackRingtone?.stop()
        } catch (_: Exception) {
        } finally {
            fallbackRingtone = null
        }
    }

    override fun onDestroy() {
        stopAlarmSound()
        super.onDestroy()
    }
}
