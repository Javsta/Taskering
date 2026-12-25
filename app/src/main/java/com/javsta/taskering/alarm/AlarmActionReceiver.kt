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
