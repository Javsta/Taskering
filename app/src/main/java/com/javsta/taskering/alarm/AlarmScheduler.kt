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
