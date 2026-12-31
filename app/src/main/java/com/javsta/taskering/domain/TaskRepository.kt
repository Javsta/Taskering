package com.javsta.taskering.domain

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.javsta.taskering.alarm.AlarmScheduler
import com.javsta.taskering.domain.model.ReminderSlot
import com.javsta.taskering.domain.model.RepeatFrequency
import com.javsta.taskering.domain.model.RepeatRule
import com.javsta.taskering.domain.model.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

object TaskRepository {
    private const val PREFS_NAME = "taskering_storage"
    private const val KEY_TASKS = "saved_tasks_json"

    private const val UI_PREFS_NAME = "taskering_ui_prefs"
    const val KEY_FIRST_DAY_OF_WEEK = "first_day_of_week" // 0 = Domingo (default), 1 = Lunes

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    val tasks = mutableStateListOf<Task>()
    private var isLoaded = false

    fun getStartOfCurrentWeek(context: Context, today: LocalDate = LocalDate.now()): LocalDate {
        val uiPrefs = context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
        val firstDayPref = uiPrefs.getInt(KEY_FIRST_DAY_OF_WEEK, 0)
        val firstDayOfWeek = if (firstDayPref == 1) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        return today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }

    fun init(context: Context) {
        if (!isLoaded) {
            loadFromDisk(context.applicationContext)
            isLoaded = true
        }
        cleanupPreviousDayCompleted(context.applicationContext)
    }

    fun addTask(context: Context, task: Task) {
        init(context)
        tasks.add(task)
        saveToDiskAsync(context.applicationContext)
    }

    fun updateTask(context: Context, updatedTask: Task) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == updatedTask.id }
        if (idx != -1) {
            tasks[idx] = updatedTask
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun deleteTask(context: Context, taskId: Long) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            val task = tasks.removeAt(idx)
            AlarmScheduler.cancelTaskAlarms(context.applicationContext, task)
            saveToDiskAsync(context.applicationContext)
        }
    }

    fun toggleTaskComplete(context: Context, taskId: Long): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null
        val current = tasks[idx]
        val newCompleted = !current.isCompleted
        val updated = current.copy(
            isCompleted = newCompleted,
            completedDate = if (newCompleted) LocalDate.now() else null
        )
        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    /**
     * Completa TODOS los recordatorios (normales e infinitos) de la fecha indicada.
     * Usado por el gesto de deslizar de izquierda a derecha.
     */
    fun completeTaskForDate(
        context: Context,
        taskId: Long,
        date: LocalDate = LocalDate.now()
    ): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null

        val task = tasks[idx]
        val infiniteRules = task.allInfiniteRules
        val matchingRules = infiniteRules.filter { it.matchesDate(date) }

        val updatedReminders = task.reminders.map { slot ->
            if (slot.date == date) slot.copy(isDone = true) else slot
        }.toMutableList()

        val updated = if (infiniteRules.isNotEmpty()) {
            val newKeys = matchingRules.map { Task.occurrenceKey(date, it.time) }
            matchingRules.forEach { rule ->
                val nextDate = rule.nextDateAfter(date)
                if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                    updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
                }
            }
            task.copy(
                isCompleted = false,
                reminders = updatedReminders,
                completedDateTimes = task.completedDateTimes + newKeys,
                completedDates = if (matchingRules.isNotEmpty()) task.completedDates + date else task.completedDates
            )
        } else {
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else task.completedDate,
                completedDates = task.completedDates + date
            )
        }

        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    /**
     * Marca el siguiente recordatorio pendiente (por hora) para esa fecha.
     * Si todos ya están cumplidos, los desmarca todos para permitir revertir.
     */
    fun toggleTaskCompleteForDate(
        context: Context,
        taskId: Long,
        date: LocalDate = LocalDate.now()
    ): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null

        val task = tasks[idx]
        val infiniteRules = task.allInfiniteRules
        val matchingRules = infiniteRules.filter { it.matchesDate(date) }

        data class DayItem(
            val time: LocalTime,
            val isInfinite: Boolean,
            val rule: RepeatRule?,
            val isDone: Boolean
        )

        val dayItems = mutableListOf<DayItem>()
        matchingRules.forEach { rule ->
            dayItems.add(
                DayItem(
                    time = rule.time,
                    isInfinite = true,
                    rule = rule,
                    isDone = task.completedDateTimes.contains(Task.occurrenceKey(date, rule.time))
                )
            )
        }
        task.reminders.filter { it.date == date }.forEach { slot ->
            val duplicatesInfinite = matchingRules.any { it.time == slot.time }
            if (!duplicatesInfinite) {
                dayItems.add(
                    DayItem(
                        time = slot.time,
                        isInfinite = false,
                        rule = null,
                        isDone = slot.isDone
                    )
                )
            }
        }

        if (dayItems.isEmpty()) return toggleTaskComplete(context, taskId)

        val sortedItems = dayItems.sortedBy { it.time }
        val nextPending = sortedItems.firstOrNull { !it.isDone }

        val updated = if (nextPending != null) {
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date && slot.time == nextPending.time) {
                    slot.copy(isDone = true)
                } else {
                    slot
                }
            }.toMutableList()

            var updatedCompletedDateTimes = task.completedDateTimes
            var updatedCompletedDates = task.completedDates

            if (nextPending.isInfinite && nextPending.rule != null) {
                val key = Task.occurrenceKey(date, nextPending.time)
                updatedCompletedDateTimes = updatedCompletedDateTimes + key
                val nextDate = nextPending.rule.nextDateAfter(date)
                if (updatedReminders.none { it.date == nextDate && it.time == nextPending.time }) {
                    updatedReminders.add(ReminderSlot(date = nextDate, time = nextPending.time))
                }
            }

            val allDayNowDone = sortedItems.all { item ->
                if (item.time == nextPending.time && item.isInfinite == nextPending.isInfinite) true else item.isDone
            }
            if (allDayNowDone) {
                updatedCompletedDates = updatedCompletedDates + date
            }

            val allDoneOverall = infiniteRules.isEmpty() &&
                updatedReminders.isNotEmpty() &&
                updatedReminders.all { it.isDone }

            task.copy(
                reminders = updatedReminders,
                isCompleted = allDoneOverall,
                completedDate = if (allDoneOverall) date else null,
                completedDates = updatedCompletedDates,
                completedDateTimes = updatedCompletedDateTimes
            )
        } else {
            val infiniteKeysForDate = matchingRules.map { Task.occurrenceKey(date, it.time) }.toSet()
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = false) else slot
            }
            task.copy(
                reminders = updatedReminders,
                isCompleted = false,
                completedDate = null,
                completedDates = task.completedDates - date,
                completedDateTimes = task.completedDateTimes - infiniteKeysForDate
            )
        }

        tasks[idx] = updated
        saveToDiskAsync(context.applicationContext)
        return updated
    }

    fun toggleTaskImportant(context: Context, taskId: Long) {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            val current = tasks[idx]
            tasks[idx] = current.copy(isImportant = !current.isImportant)
            saveToDiskAsync(context.applicationContext)
        }
    }

    /**
     * Completa únicamente el slot específico que sonó (por su ID),
     * sin marcar ni afectar los demás recordatorios infinitos del mismo día.
     */
    fun completeReminderSlot(
        context: Context,
        taskId: Long,
        reminderId: Int,
        soundUriString: String? = null
    ) {
        init(context)
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index == -1) return

        val task = tasks[index]
        val targetSlot = task.reminders.find { it.id == reminderId } ?: return

        val infiniteRules = task.allInfiniteRules
        val matchingRule = infiniteRules.firstOrNull { rule ->
            targetSlot.time == rule.time && rule.matchesDate(targetSlot.date)
        }

        val updatedReminders = task.reminders.map { slot ->
            if (slot.id == reminderId) slot.copy(isDone = true) else slot
        }.toMutableList()

        var updatedCompletedDateTimes = task.completedDateTimes
        var updatedCompletedDates = task.completedDates

        if (matchingRule != null) {
            val key = Task.occurrenceKey(targetSlot.date, targetSlot.time)
            updatedCompletedDateTimes = updatedCompletedDateTimes + key
            val nextDate = matchingRule.nextDateAfter(targetSlot.date)
            if (updatedReminders.none { it.date == nextDate && it.time == matchingRule.time }) {
                updatedReminders.add(ReminderSlot(date = nextDate, time = matchingRule.time))
            }
            // Solo agregar a completedDates si ABSOLUTAMENTE TODAS las reglas de ese día ya están en completedDateTimes
            val allInfDoneForDate = infiniteRules
                .filter { it.matchesDate(targetSlot.date) }
                .all { updatedCompletedDateTimes.contains(Task.occurrenceKey(targetSlot.date, it.time)) }
            val allNormalDoneForDate = updatedReminders
                .filter { it.date == targetSlot.date }
                .all { it.isDone }
            if (allInfDoneForDate && allNormalDoneForDate) {
                updatedCompletedDates = updatedCompletedDates + targetSlot.date
            }
        }

        val allDone = infiniteRules.isEmpty() && updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
        val updatedTask = task.copy(
            reminders = updatedReminders,
            isCompleted = allDone,
            completedDate = if (allDone) LocalDate.now() else task.completedDate,
            completedDates = updatedCompletedDates,
            completedDateTimes = updatedCompletedDateTimes
        )
        tasks[index] = updatedTask
        saveToDiskAsync(context.applicationContext)

        if (infiniteRules.isNotEmpty()) {
            AlarmScheduler.scheduleTaskAlarms(context.applicationContext, updatedTask, soundUriString)
        } else if (allDone) {
            AlarmScheduler.cancelTaskAlarms(context.applicationContext, updatedTask)
        }
    }

    fun scheduleNextInfiniteOccurrence(
        context: Context,
        taskId: Long,
        triggeredDate: LocalDate,
        soundUriString: String?,
        isEnglish: Boolean
    ) {
        init(context)
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index == -1) return

        val task = tasks[index]
        val rules = task.allInfiniteRules
        if (rules.isEmpty()) return

        val updatedReminders = task.reminders.toMutableList()
        var addedAny = false
        for (rule in rules) {
            val nextDate = rule.nextDateAfter(triggeredDate)
            if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
                addedAny = true
            }
        }
        if (addedAny) {
            val updatedTask = task.copy(reminders = updatedReminders)
            tasks[index] = updatedTask
            saveToDiskAsync(context.applicationContext)
            AlarmScheduler.scheduleTaskAlarms(context.applicationContext, updatedTask, soundUriString, isEnglish)
        }
    }

    fun cleanupPreviousDayCompleted(context: Context, soundUriString: String? = null) {
        val today = LocalDate.now()
        val weekStart = getStartOfCurrentWeek(context, today)
        var changed = false
        val iterator = tasks.listIterator()

        while (iterator.hasNext()) {
            val task = iterator.next()
            val rules = task.allInfiniteRules

            if (rules.isNotEmpty()) {
                val validCompletedDates = task.completedDates.filterNot { it.isBefore(weekStart) }.toSet()
                val validCompletedDateTimes = task.completedDateTimes.filter { key ->
                    runCatching { !LocalDate.parse(key.substringBefore("T")).isBefore(weekStart) }.getOrDefault(true)
                }.toSet()

                val keptReminders = task.reminders
                    .filter { !it.date.isBefore(weekStart) }
                    .toMutableList()

                var addedUpcoming = false
                for (rule in rules) {
                    val nextUpcoming = if (rule.matchesDate(today)) today else rule.nextDateAfter(today.minusDays(1))
                    if (keptReminders.none { it.date == nextUpcoming && it.time == rule.time }) {
                        keptReminders.add(ReminderSlot(date = nextUpcoming, time = rule.time))
                        addedUpcoming = true
                    }
                }

                val wasCompletedBeforeWeek = task.isCompleted &&
                    (task.completedDate == null || task.completedDate.isBefore(weekStart))

                if (wasCompletedBeforeWeek ||
                    addedUpcoming ||
                    keptReminders.size != task.reminders.size ||
                    validCompletedDates.size != task.completedDates.size ||
                    validCompletedDateTimes.size != task.completedDateTimes.size
                ) {
                    val refreshed = task.copy(
                        reminders = keptReminders,
                        isCompleted = if (wasCompletedBeforeWeek) false else task.isCompleted,
                        completedDate = if (wasCompletedBeforeWeek) null else task.completedDate,
                        completedDates = validCompletedDates,
                        completedDateTimes = validCompletedDateTimes
                    )
                    iterator.set(refreshed)
                    AlarmScheduler.scheduleTaskAlarms(context.applicationContext, refreshed, soundUriString)
                    changed = true
                }
                continue
            }

            val remainingReminders = task.reminders.filterNot { slot ->
                slot.isDone && slot.date.isBefore(weekStart)
            }

            val effectiveCompletedDate = task.completedDate
                ?: task.reminders.maxOfOrNull { it.date }

            if (task.isCompleted && effectiveCompletedDate != null && effectiveCompletedDate.isBefore(weekStart)) {
                val futureReminders = remainingReminders.filter { !it.date.isBefore(weekStart) }
                if (futureReminders.isEmpty()) {
                    iterator.remove()
                } else {
                    iterator.set(
                        task.copy(
                            reminders = futureReminders,
                            isCompleted = false,
                            completedDate = null
                        )
                    )
                }
                changed = true
            } else if (remainingReminders.size != task.reminders.size) {
                if (remainingReminders.isEmpty()) {
                    iterator.remove()
                } else {
                    iterator.set(task.copy(reminders = remainingReminders))
                }
                changed = true
            }
        }

        if (changed) {
            saveToDiskAsync(context.applicationContext)
        }
    }

    private fun saveToDiskAsync(context: Context) {
        val snapshot = tasks.toList()
        ioScope.launch {
            val jsonArray = JSONArray()
            for (task in snapshot) {
                val taskObj = JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("notes", task.notes)
                    put("isCompleted", task.isCompleted)
                    put("isImportant", task.isImportant)
                    put("completedDate", task.completedDate?.toString() ?: "")
                    val completedDatesArr = JSONArray()
                    for (d in task.completedDates) {
                        completedDatesArr.put(d.toString())
                    }
                    put("completedDates", completedDatesArr)
                    val completedDateTimesArr = JSONArray()
                    for (dt in task.completedDateTimes) {
                        completedDateTimesArr.put(dt)
                    }
                    put("completedDateTimes", completedDateTimesArr)
                    val remindersArr = JSONArray()
                    for (slot in task.reminders) {
                        remindersArr.put(
                            JSONObject().apply {
                                put("id", slot.id)
                                put("date", slot.date.toString())
                                put("time", slot.time.toString())
                                put("isDone", slot.isDone)
                                put("notes", task.notes)
                            }
                        )
                    }
                    put("reminders", remindersArr)
                    val rulesList = task.allInfiniteRules
                    if (rulesList.isNotEmpty()) {
                        val rulesArr = JSONArray()
                        for (rule in rulesList) {
                            rulesArr.put(
                                JSONObject().apply {
                                    put("frequency", rule.frequency.name)
                                    put("baseDate", rule.baseDate.toString())
                                    put("time", rule.time.toString())
                                    put("isInfinite", rule.isInfinite)
                                }
                            )
                        }
                        put("repeatRules", rulesArr)
                        put("repeatRule", rulesArr.getJSONObject(0))
                    }
                }
                jsonArray.put(taskObj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TASKS, jsonArray.toString())
                .commit()

            com.javsta.taskering.widget.requestTasksWidgetUpdate(context)
        }
    }

    private fun loadFromDisk(context: Context) {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TASKS, null) ?: return
        try {
            val jsonArray = JSONArray(raw)
            val loaded = mutableListOf<Task>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val remindersArr = obj.getJSONArray("reminders")
                val slots = mutableListOf<ReminderSlot>()
                for (j in 0 until remindersArr.length()) {
                    val sObj = remindersArr.getJSONObject(j)
                    slots.add(
                        ReminderSlot(
                            id = sObj.getInt("id"),
                            date = LocalDate.parse(sObj.getString("date")),
                            time = LocalTime.parse(sObj.getString("time")),
                            isDone = sObj.optBoolean("isDone", false)
                        )
                    )
                }
                val completedDateStr = obj.optString("completedDate", "")
                val completedDatesSet = mutableSetOf<LocalDate>()
                val completedDatesArr = obj.optJSONArray("completedDates")
                if (completedDatesArr != null) {
                    for (k in 0 until completedDatesArr.length()) {
                        completedDatesSet.add(LocalDate.parse(completedDatesArr.getString(k)))
                    }
                }
                val completedDateTimesSet = mutableSetOf<String>()
                val completedDateTimesArr = obj.optJSONArray("completedDateTimes")
                if (completedDateTimesArr != null) {
                    for (k in 0 until completedDateTimesArr.length()) {
                        completedDateTimesSet.add(completedDateTimesArr.getString(k))
                    }
                }

                val repeatRulesList = mutableListOf<RepeatRule>()
                val rulesArr = obj.optJSONArray("repeatRules")
                if (rulesArr != null) {
                    for (r in 0 until rulesArr.length()) {
                        val ruleObj = rulesArr.getJSONObject(r)
                        repeatRulesList.add(
                            RepeatRule(
                                frequency = RepeatFrequency.valueOf(ruleObj.getString("frequency")),
                                baseDate = LocalDate.parse(ruleObj.getString("baseDate")),
                                time = LocalTime.parse(ruleObj.getString("time")),
                                isInfinite = ruleObj.optBoolean("isInfinite", true)
                            )
                        )
                    }
                } else {
                    val ruleObj = obj.optJSONObject("repeatRule")
                    if (ruleObj != null) {
                        repeatRulesList.add(
                            RepeatRule(
                                frequency = RepeatFrequency.valueOf(ruleObj.getString("frequency")),
                                baseDate = LocalDate.parse(ruleObj.getString("baseDate")),
                                time = LocalTime.parse(ruleObj.getString("time")),
                                isInfinite = ruleObj.optBoolean("isInfinite", true)
                            )
                        )
                    }
                }

                loaded.add(
                    Task(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        notes = obj.optString("notes", ""),
                        reminders = slots,
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isImportant = obj.optBoolean("isImportant", false),
                        completedDate = if (completedDateStr.isNotEmpty()) LocalDate.parse(completedDateStr) else null,
                        completedDates = completedDatesSet,
                        completedDateTimes = completedDateTimesSet,
                        repeatRule = repeatRulesList.firstOrNull(),
                        repeatRules = repeatRulesList,
                        notes = obj.optString("notes", "")
                    )
                )
            }
            tasks.clear()
            tasks.addAll(loaded)
        } catch (_: Exception) {
        }
    }
}
