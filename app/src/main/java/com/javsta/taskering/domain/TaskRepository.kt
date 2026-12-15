package com.javsta.taskering.domain

import androidx.compose.runtime.mutableStateListOf
import com.javsta.taskering.domain.model.Task

object TaskRepository {
    val tasks = mutableStateListOf<Task>()

    fun completeReminderSlot(taskId: Long, reminderId: Int) {
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index == -1) return

        val task = tasks[index]
        val targetSlot = task.reminders.find { it.id == reminderId } ?: return

        val updatedReminders = task.reminders.map { slot ->
            if (slot.id == reminderId) slot.copy(isDone = true) else slot
        }

        // Verificar si todos los recordatorios de ese mismo día ya fueron completados
        val allSameDayDone = updatedReminders
            .filter { it.date == targetSlot.date }
            .all { it.isDone }

        tasks[index] = task.copy(
            reminders = updatedReminders,
            isCompleted = if (allSameDayDone) true else task.isCompleted
        )
    }
}
