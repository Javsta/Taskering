package com.javsta.taskering.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.javsta.taskering.domain.TaskRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val appContext = context.applicationContext
            TaskRepository.init(appContext)
            TaskRepository.cleanupPreviousDayCompleted(appContext)

            TaskRepository.tasks
                .filter { !it.isCompleted }
                .forEach { task ->
                    AlarmScheduler.scheduleTaskAlarms(
                        context = appContext,
                        task = task,
                        soundUriString = null,
                        isEnglish = false
                    )
                }
        }
    }
}
