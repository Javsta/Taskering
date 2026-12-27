package com.javsta.taskering.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.javsta.taskering.ui.screen2_cal.DeviceEvent
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.abs

object CalendarEventScheduler {
    private const val MAX_SCHEDULED_EVENTS = 40

    fun scheduleEvents(
        context: Context,
        events: List<DeviceEvent>,
        soundUriString: String?,
        isEnglish: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        val upcoming = events.mapNotNull { event ->
            val eventKey = "${event.id}_${event.startMillis}"
            if (CalendarEventAlarmReceiver.isCompleted(context, eventKey)) return@mapNotNull null

            val triggerMillis = if (event.isAllDay) {
                val eventDate = Instant.ofEpochMilli(event.startMillis)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate()
                eventDate.atTime(LocalTime.of(9, 0))
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
            } else {
                event.startMillis - 15 * 60_000L
            }

            if (triggerMillis <= nowMillis) return@mapNotNull null
            Triple(event, eventKey, triggerMillis)
        }
            .sortedBy { it.third }
            .take(MAX_SCHEDULED_EVENTS)

        for ((event, eventKey, triggerMillis) in upcoming) {
            // Rango de IDs separado para no colisionar con los recordatorios de tareas
            val alarmId = 700_000_000 + (abs(eventKey.hashCode()) % 100_000_000)
            val timeLabel = if (event.isAllDay) {
                if (isEnglish) "All day" else "Todo el día"
            } else {
                Instant.ofEpochMilli(event.startMillis)
                    .atZone(zoneId)
                    .toLocalTime()
                    .format(timeFormatter)
            }

            val intent = Intent(context, CalendarEventAlarmReceiver::class.java).apply {
                putExtra("EVENT_ALARM_ID", alarmId)
                putExtra("EVENT_KEY", eventKey)
                putExtra("EVENT_TITLE", event.title)
                putExtra("EVENT_TIME_LABEL", timeLabel)
                putExtra("SOUND_URI", soundUriString)
                putExtra("IS_ENGLISH", isEnglish)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId,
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
}
