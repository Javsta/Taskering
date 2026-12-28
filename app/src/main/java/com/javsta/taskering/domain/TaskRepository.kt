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

    fun completeTaskForDate(
        context: Context,
        taskId: Long,
        date: LocalDate = LocalDate.now()
    ): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null

        val task = tasks[idx]
        val rule = task.repeatRule

        val updated = if (rule?.isInfinite == true) {
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))
            }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date && !(slot.time == rule.time && rule.matchesDate(slot.date))) {
                    slot.copy(isDone = true)
                } else {
                    slot
                }
            }
            val hasPendingNormalToday = dayNormalSlots.any { !it.isDone }
            val updatedCompletedDates = if (!hasPendingNormalToday && rule.matchesDate(date)) {
                task.completedDates + date
            } else {
                task.completedDates
            }
            task.copy(
                isCompleted = false,
                reminders = updatedReminders,
                completedDates = updatedCompletedDates
            )
        } else {
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = true) else slot
            }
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

    fun toggleTaskCompleteForDate(
        context: Context,
        taskId: Long,
        date: LocalDate = LocalDate.now()
    ): Task? {
        init(context)
        val idx = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return null

        val task = tasks[idx]
        val rule = task.repeatRule

        val updated = if (rule?.isInfinite == true) {
            val isInfiniteToday = rule.matchesDate(date)
            val isInfiniteDone = task.completedDates.contains(date)
            val dayNormalSlots = task.reminders.filter { slot ->
                slot.date == date && !(slot.time == rule.time && isInfiniteToday)
            }
            val hasPendingNormal = dayNormalSlots.any { !it.isDone }

            if (hasPendingNormal) {
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && !(slot.time == rule.time && isInfiniteToday)) {
                        slot.copy(isDone = true)
                    } else {
                        slot
                    }
                }
                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders
                )
            } else {
                val markInfiniteDone = !isInfiniteDone
                val updatedReminders = task.reminders.map { slot ->
                    if (slot.date == date && slot.time == rule.time && isInfiniteToday) {
                        slot.copy(isDone = markInfiniteDone)
                    } else {
                        slot
                    }
                }.toMutableList()

                val updatedCompletedDates = if (markInfiniteDone) {
                    val nextDate = rule.nextDateAfter(date)
                    if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                        updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
                    }
                    task.completedDates + date
                } else {
                    task.completedDates - date
                }

                task.copy(
                    isCompleted = false,
                    reminders = updatedReminders,
                    completedDates = updatedCompletedDates
                )
            }
        } else {
            val daySlots = task.reminders.filter { it.date == date }
            if (daySlots.isEmpty()) return toggleTaskComplete(context, taskId)

            val markAsDone = !daySlots.all { it.isDone }
            val updatedReminders = task.reminders.map { slot ->
                if (slot.date == date) slot.copy(isDone = markAsDone) else slot
            }
            val updatedCompletedDates = if (markAsDone) {
                task.completedDates + date
            } else {
                task.completedDates - date
            }
            val allDone = updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }

            task.copy(
                reminders = updatedReminders,
                isCompleted = allDone,
                completedDate = if (allDone) date else null,
                completedDates = updatedCompletedDates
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

        val rule = task.repeatRule
        val isInfinite = rule?.isInfinite == true
        val isTargetTheInfiniteSlot = isInfinite &&
            rule != null &&
            targetSlot.time == rule.time &&
            rule.matchesDate(targetSlot.date)

        val updatedReminders = task.reminders.map { slot ->
            if (slot.id == reminderId) slot.copy(isDone = true) else slot
        }.toMutableList()

        val updatedCompletedDates = if (isTargetTheInfiniteSlot) {
            val nextDate = rule!!.nextDateAfter(targetSlot.date)
            if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
                updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
            }
            task.completedDates + targetSlot.date
        } else {
            task.completedDates
        }

        val allDone = !isInfinite && updatedReminders.isNotEmpty() && updatedReminders.all { it.isDone }
        val updatedTask = task.copy(
            reminders = updatedReminders,
            isCompleted = allDone,
            completedDate = if (allDone) LocalDate.now() else task.completedDate,
            completedDates = updatedCompletedDates
        )
        tasks[index] = updatedTask
        saveToDiskAsync(context.applicationContext)

        if (isInfinite) {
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
        val rule = task.repeatRule ?: return
        if (!rule.isInfinite) return

        val nextDate = rule.nextDateAfter(triggeredDate)
        val updatedReminders = task.reminders.toMutableList()
        if (updatedReminders.none { it.date == nextDate && it.time == rule.time }) {
            updatedReminders.add(ReminderSlot(date = nextDate, time = rule.time))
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
            val rule = task.repeatRule

            if (rule != null && rule.isInfinite) {
                val validCompletedDates = task.completedDates.filterNot { it.isBefore(weekStart) }.toSet()
                val keptReminders = task.reminders
                    .filter { !it.date.isBefore(weekStart) }
                    .toMutableList()

                val nextUpcoming = if (rule.matchesDate(today)) today else rule.nextDateAfter(today.minusDays(1))
                if (keptReminders.none { it.date == nextUpcoming && it.time == rule.time }) {
                    keptReminders.add(ReminderSlot(date = nextUpcoming, time = rule.time))
                }

                val wasCompletedBeforeWeek = task.isCompleted &&
                    (task.completedDate == null || task.completedDate.isBefore(weekStart))

                if (wasCompletedBeforeWeek ||
                    keptReminders.size != task.reminders.size ||
                    validCompletedDates.size != task.completedDates.size
                ) {
                    val refreshed = task.copy(
                        reminders = keptReminders,
                        isCompleted = if (wasCompletedBeforeWeek) false else task.isCompleted,
                        completedDate = if (wasCompletedBeforeWeek) null else task.completedDate,
                        completedDates = validCompletedDates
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
                    put("isCompleted", task.isCompleted)
                    put("isImportant", task.isImportant)
                    put("completedDate", task.completedDate?.toString() ?: "")
                    val completedDatesArr = JSONArray()
                    for (d in task.completedDates) {
                        completedDatesArr.put(d.toString())
                    }
                    put("completedDates", completedDatesArr)
                    val remindersArr = JSONArray()
                    for (slot in task.reminders) {
                        remindersArr.put(
                            JSONObject().apply {
                                put("id", slot.id)
                                put("date", slot.date.toString())
                                put("time", slot.time.toString())
                                put("isDone", slot.isDone)
                            }
                        )
                    }
                    put("reminders", remindersArr)
                    task.repeatRule?.let { rule ->
                        put(
                            "repeatRule",
                            JSONObject().apply {
                                put("frequency", rule.frequency.name)
                                put("baseDate", rule.baseDate.toString())
                                put("time", rule.time.toString())
                                put("isInfinite", rule.isInfinite)
                            }
                        )
                    }
                }
                jsonArray.put(taskObj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TASKS, jsonArray.toString())
                .commit()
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
                val ruleObj = obj.optJSONObject("repeatRule")
                val repeatRule = if (ruleObj != null) {
                    RepeatRule(
                        frequency = RepeatFrequency.valueOf(ruleObj.getString("frequency")),
                        baseDate = LocalDate.parse(ruleObj.getString("baseDate")),
                        time = LocalTime.parse(ruleObj.getString("time")),
                        isInfinite = ruleObj.optBoolean("isInfinite", true)
                    )
                } else {
                    null
                }
                loaded.add(
                    Task(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        reminders = slots,
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isImportant = obj.optBoolean("isImportant", false),
                        completedDate = if (completedDateStr.isNotEmpty()) LocalDate.parse(completedDateStr) else null,
                        completedDates = completedDatesSet,
                        repeatRule = repeatRule
                    )
                )
            }
            tasks.clear()
            tasks.addAll(loaded)
        } catch (_: Exception) {
        }
    }
}
