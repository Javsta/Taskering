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
