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

class CalendarEventAlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_COMPLETE_EVENT = "com.javsta.taskering.ACTION_COMPLETE_CALENDAR_EVENT"
        private const val PREFS_NAME = "taskering_calendar_prefs"
        private const val KEY_COMPLETED_EVENTS = "completed_calendar_events"

        fun markCompleted(context: Context, eventKey: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getStringSet(KEY_COMPLETED_EVENTS, emptySet())?.toMutableSet() ?: mutableSetOf()
            current.add(eventKey)
            prefs.edit().putStringSet(KEY_COMPLETED_EVENTS, current).apply()
        }

        fun isCompleted(context: Context, eventKey: String): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getStringSet(KEY_COMPLETED_EVENTS, emptySet())?.contains(eventKey) == true
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmId = intent.getIntExtra("EVENT_ALARM_ID", -1)
        val eventKey = intent.getStringExtra("EVENT_KEY") ?: ""

        // Si el usuario pulsó "Completar" en la notificación
        if (intent.action == ACTION_COMPLETE_EVENT) {
            if (eventKey.isNotEmpty()) {
                markCompleted(context, eventKey)
            }
            if (alarmId != -1) {
                notificationManager.cancel(alarmId)
            }
            return
        }

        // Si el evento ya fue marcado como completado, no volvemos a notificar
        if (eventKey.isNotEmpty() && isCompleted(context, eventKey)) return

        val title = intent.getStringExtra("EVENT_TITLE") ?: "Evento de calendario"
        val timeLabel = intent.getStringExtra("EVENT_TIME_LABEL") ?: ""
        val soundUri = intent.getStringExtra("SOUND_URI")
        val isEnglish = intent.getBooleanExtra("IS_ENGLISH", false)
        val completeText = if (isEnglish) "Complete" else "Completar"

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            alarmId + 400000,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, CalendarEventAlarmReceiver::class.java).apply {
            action = ACTION_COMPLETE_EVENT
            putExtra("EVENT_ALARM_ID", alarmId)
            putExtra("EVENT_KEY", eventKey)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 500000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val effectiveUri = if (!soundUri.isNullOrEmpty()) {
            Uri.parse(soundUri)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val channelId = if (soundUri.isNullOrEmpty()) {
            "taskering_calendar_events_v1"
        } else {
            "taskering_calendar_events_${soundUri.hashCode()}"
        }

        if (notificationManager.getNotificationChannel(channelId) == null) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                channelId,
                if (isEnglish) "Calendar Events" else "Eventos del calendario",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = if (isEnglish) "Calendar event reminders" else "Recordatorios de eventos del calendario"
                setSound(effectiveUri, audioAttributes)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_taskering)
            .setContentTitle(if (timeLabel.isNotEmpty()) "$title ($timeLabel)" else title)
            .setContentText(if (isEnglish) "Calendar event" else "Evento de calendario")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setContentIntent(openAppPendingIntent)
            .addAction(android.R.drawable.ic_menu_send, completeText, completePendingIntent)
            .setAutoCancel(true)
            .build()

        if (alarmId != -1) {
            notificationManager.notify(alarmId, notification)
        }
    }
}
