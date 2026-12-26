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

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Si es Tipo Alarma, usamos un canal con sonido de alarma real + fullScreenIntent
        if (isAlarm) {
            val prefs = context.getSharedPreferences(AlarmActionReceiver.PREFS_NAME, Context.MODE_PRIVATE)
            val alarmSoundUriStr = prefs.getString("alarm_sound_uri", null)
            val effectiveAlarmUri = if (!alarmSoundUriStr.isNullOrEmpty()) {
                Uri.parse(alarmSoundUriStr)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }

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
            val fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                alarmId + 300000,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Un canal único por tono de alarma para que el sistema respete el sonido elegido
            val alarmChannelId = if (alarmSoundUriStr.isNullOrEmpty()) {
                "taskering_fullscreen_alarms_v2"
            } else {
                "taskering_fullscreen_alarms_${alarmSoundUriStr.hashCode()}"
            }

            if (notificationManager.getNotificationChannel(alarmChannelId) == null) {
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val alarmChannel = NotificationChannel(
                    alarmChannelId,
                    channelName,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = channelDesc
                    setSound(effectiveAlarmUri, audioAttributes)
                    enableVibration(true)
                    setBypassDnd(true)
                }
                notificationManager.createNotificationChannel(alarmChannel)
            }

            val alarmNotification = NotificationCompat.Builder(context, alarmChannelId)
                .setSmallIcon(R.drawable.ic_notification_taskering)
                .setContentTitle("Taskering")
                .setContentText(title)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setContentIntent(fullScreenPendingIntent)
                .setSound(effectiveAlarmUri)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(alarmId, alarmNotification)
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
