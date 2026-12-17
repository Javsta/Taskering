package com.javsta.taskering.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.javsta.taskering.domain.TaskRepository

class AlarmActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_COMPLETE = "com.javsta.taskering.ACTION_COMPLETE"
        const val ACTION_DISMISS = "com.javsta.taskering.ACTION_DISMISS"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("TASK_ID", -1L)
        val alarmId = intent.getIntExtra("ALARM_ID", -1)

        if (intent.action == ACTION_COMPLETE || intent.action == null) {
            if (taskId != -1L && alarmId != -1) {
                TaskRepository.completeReminderSlot(context, taskId, alarmId)
            }
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (alarmId != -1) {
            notificationManager.cancel(alarmId)
        }
    }
}
