package com.javsta.taskering.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class ReminderSlot(
    val id: Int = (System.nanoTime() % Int.MAX_VALUE).toInt(),
    val date: LocalDate,
    val time: LocalTime,
    val isDone: Boolean = false
)

data class Task(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val reminders: List<ReminderSlot>,
    val isCompleted: Boolean = false,
    val isImportant: Boolean = false,
    val completedDate: LocalDate? = null
) {
    val primaryDate: LocalDate
        get() = reminders.minByOrNull { it.date.atTime(it.time) }?.date ?: LocalDate.now()
}
