package com.javsta.taskering.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.javsta.taskering.MainActivity
import com.javsta.taskering.R
import com.javsta.taskering.domain.TaskRepository
import java.time.LocalDate

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isEnglish = intent.getBooleanExtra("IS_ENGLISH", false)
        val defaultTitle = if (isEnglish) "Taskering Reminder" else "Recordatorio de Taskering"
        val channelName = if (isEnglish) "Taskering Alarms" else "Alarmas de Taskering"
        val channelDesc = if (isEnglish) "Scheduled reminder notifications" else "Notificaciones de recordatorios programados"
        val completeText = if (isEnglish) "Complete" else "Completar"
        val dismissText = if (isEnglish) "Dismiss" else "Descartar"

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

        // Intent para abrir la aplicación al tocar la notificación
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

        val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("TASK_ID", taskId)
            putExtra("ALARM_ID", alarmId)
            putExtra("TASK_TITLE", title)
            putExtra("SOUND_URI", soundUri)
            putExtra("IS_ENGLISH", isEnglish)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarmId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Acción: Completar
        val completeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = AlarmActionReceiver.ACTION_COMPLETE
            putExtra("TASK_ID", taskId)
            putExtra("ALARM_ID", alarmId)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 50000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Acción: Descartar (solo cierra la notificación)
        val dismissIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = AlarmActionReceiver.ACTION_DISMISS
            putExtra("ALARM_ID", alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 100000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = "taskering_alarms_v2"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val effectiveUri = if (!soundUri.isNullOrEmpty()) {
            Uri.parse(soundUri)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = channelDesc
                setSound(effectiveUri, null)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_taskering)
            .setContentTitle("Taskering")
            .setContentText(title)
            .setSound(effectiveUri)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openAppPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(android.R.drawable.ic_menu_send, completeText, completePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, dismissText, dismissPendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(alarmId, notification)

        try {
            context.startActivity(fullScreenIntent)
        } catch (_: Exception) {
        }
    }
}
