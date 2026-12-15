package com.javsta.taskering.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class Task(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val date: LocalDate,
    val time: LocalTime,
    val isCompleted: Boolean = false
)
