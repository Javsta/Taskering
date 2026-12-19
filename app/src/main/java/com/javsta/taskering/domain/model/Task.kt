package com.javsta.taskering.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class RepeatFrequency {
    DAILY, WEEKLY, MONTHLY, YEARLY
}

data class RepeatRule(
    val frequency: RepeatFrequency,
    val baseDate: LocalDate,
    val time: LocalTime,
    val isInfinite: Boolean = true
) {
    /**
     * Comprueba si una fecha exacta coincide con la regla de repetición:
     * - DAILY: todos los días desde baseDate
     * - WEEKLY: el mismo día de la semana
     * - MONTHLY: el mismo número de día del mes
     * - YEARLY: la misma fecha (día y mes) cada año
     */
    fun matchesDate(date: LocalDate): Boolean {
        if (date.isBefore(baseDate)) return false
        return when (frequency) {
            RepeatFrequency.DAILY -> true
            RepeatFrequency.WEEKLY -> date.dayOfWeek == baseDate.dayOfWeek
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    date.withDayOfMonth(1)
                )
                baseDate.plusMonths(months) == date
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    date.withDayOfYear(1)
                )
                baseDate.plusYears(years) == date
            }
        }
    }

    /**
     * Calcula la siguiente fecha estrictamente posterior a [afterDate] según la frecuencia.
     */
    fun nextDateAfter(afterDate: LocalDate): LocalDate {
        val ref = if (afterDate.isBefore(baseDate)) baseDate.minusDays(1) else afterDate
        return when (frequency) {
            RepeatFrequency.DAILY -> ref.plusDays(1)
            RepeatFrequency.WEEKLY -> {
                val weeks = ChronoUnit.WEEKS.between(baseDate, ref).coerceAtLeast(0)
                var candidate = baseDate.plusWeeks(weeks)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusWeeks(1)
                }
                candidate
            }
            RepeatFrequency.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    ref.withDayOfMonth(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusMonths(months)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusMonths(1)
                }
                candidate
            }
            RepeatFrequency.YEARLY -> {
                val years = ChronoUnit.YEARS.between(
                    baseDate.withDayOfYear(1),
                    ref.withDayOfYear(1)
                ).coerceAtLeast(0)
                var candidate = baseDate.plusYears(years)
                while (!candidate.isAfter(ref)) {
                    candidate = candidate.plusYears(1)
                }
                candidate
            }
        }
    }
}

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
    val completedDate: LocalDate? = null,
    val completedDates: Set<LocalDate> = emptySet(),
    val repeatRule: RepeatRule? = null
) {
    val primaryDate: LocalDate
        get() = reminders.minByOrNull { it.date.atTime(it.time) }?.date ?: LocalDate.now()
}
