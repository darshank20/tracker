package com.darshan.tracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.darshan.tracker.TrackerApp
import com.darshan.tracker.data.BadgeAward
import com.darshan.tracker.data.Category
import com.darshan.tracker.data.Completion
import com.darshan.tracker.data.ReminderSettings
import com.darshan.tracker.data.Task
import com.darshan.tracker.gamification.BadgeStats
import com.darshan.tracker.gamification.Badges
import com.darshan.tracker.gamification.DayLogic
import com.darshan.tracker.gamification.Stats
import com.darshan.tracker.reminder.ReminderScheduler
import com.darshan.tracker.share.ShareCodec
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ChecklistItem(
    val task: Task,
    val doneToday: Boolean
)

data class UiState(
    val items: List<ChecklistItem> = emptyList(),
    val filter: Category? = null,
    val selectedDay: Long = LocalDate.now().toEpochDay(),
    val todayDay: Long = LocalDate.now().toEpochDay(),
    /** epochDay -> status, for every day from first task creation through today. */
    val dayStatuses: Map<Long, DayLogic.DayStatus> = emptyMap(),
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val xp: Int = 0,
    val level: Int = 1,
    val levelProgress: Float = 0f,
    val totalCompletions: Int = 0,
    /** badgeId -> awardedAt epoch millis */
    val earnedBadges: Map<String, Long> = emptyMap()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val trackerApp = app as TrackerApp
    private val dao = trackerApp.database.dao()
    private val settings = trackerApp.settings

    private val todayFlow = MutableStateFlow(LocalDate.now().toEpochDay())
    private val selectedDayFlow = MutableStateFlow(LocalDate.now().toEpochDay())
    val filter = MutableStateFlow<Category?>(null)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events

    private data class Core(
        val tasks: List<Task>,
        val completions: List<Completion>,
        val awards: List<BadgeAward>
    )

    private val core = combine(
        dao.activeTasks(),
        dao.allCompletions(),
        dao.badgeAwards()
    ) { tasks, completions, awards -> Core(tasks, completions, awards) }

    val uiState: StateFlow<UiState> = combine(
        core,
        filter,
        selectedDayFlow,
        todayFlow
    ) { core, filter, selectedDay, today ->
        buildState(core, filter, selectedDay, today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    val reminderState: StateFlow<ReminderSettings> = settings.reminderSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings())

    private fun buildState(
        core: Core,
        filter: Category?,
        selectedDay: Long,
        today: Long
    ): UiState {
        val infoById = core.tasks.associate { task ->
            task.id to DayLogic.TaskInfo(task.id, epochDay(task.createdAt), task.isRecurring)
        }
        val oneTimeIds = core.tasks.filter { !it.isRecurring }.map { it.id }.toSet()
        val oneTimeDoneDay: Map<Long, Long> = core.completions
            .filter { it.taskId in oneTimeIds }
            .groupBy { it.taskId }
            .mapValues { (_, list) -> list.minOf { it.day } }
        val completionsByDay: Map<Long, Set<Long>> = core.completions
            .groupBy({ it.day }, { it.taskId })
            .mapValues { it.value.toSet() }

        val filteredTasks = core.tasks.filter { filter == null || it.category == filter }
        val filteredInfos = filteredTasks.mapNotNull { infoById[it.id] }

        val doneOnSelected = completionsByDay[selectedDay] ?: emptySet()
        val items = filteredTasks
            .filter { DayLogic.assignedOn(infoById.getValue(it.id), selectedDay, oneTimeDoneDay) }
            .map { ChecklistItem(it, it.id in doneOnSelected) }

        val firstDay = filteredInfos.minOfOrNull { it.creationDay } ?: today
        val dayStatuses = DayLogic.statuses(
            tasks = filteredInfos,
            completionsByDay = completionsByDay,
            oneTimeDoneDay = oneTimeDoneDay,
            fromDay = firstDay,
            toDay = today
        )

        val completionDays = completionsByDay.keys
        val xp = Stats.xp(core.completions.size)
        return UiState(
            items = items,
            filter = filter,
            selectedDay = selectedDay,
            todayDay = today,
            dayStatuses = dayStatuses,
            streak = Stats.currentStreak(completionDays, today),
            bestStreak = Stats.bestStreak(completionDays),
            xp = xp,
            level = Stats.level(xp),
            levelProgress = Stats.levelProgress(xp),
            totalCompletions = core.completions.size,
            earnedBadges = core.awards.associate { it.badgeId to it.awardedAt }
        )
    }

    private fun epochDay(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

    /** Re-evaluate "today" (call from onResume so the checklist rolls over at midnight). */
    fun refreshDay() {
        todayFlow.value = LocalDate.now().toEpochDay()
    }

    fun selectDay(day: Long) {
        selectedDayFlow.value = day
    }

    // --- Task CRUD ---

    fun addTask(title: String, notes: String, category: Category, isRecurring: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.insertTask(
                Task(title = title.trim(), notes = notes.trim(), category = category, isRecurring = isRecurring)
            )
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch { dao.updateTask(task) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch { dao.deleteTask(task.id) }
    }

    fun toggle(item: ChecklistItem) {
        viewModelScope.launch {
            val day = selectedDayFlow.value
            if (day > todayFlow.value) {
                _events.emit("Future tasks can't be checked off yet ⏳")
                return@launch
            }
            if (item.doneToday) {
                dao.deleteCompletion(item.task.id, day)
            } else {
                dao.insertCompletion(Completion(taskId = item.task.id, day = day))
                evaluateBadges(day)
            }
        }
    }

    // --- Sharing ---

    fun buildShareText(): String {
        val state = uiState.value
        val name = when (state.filter) {
            Category.HEALTH -> "My Health checklist"
            Category.WORK -> "My Work checklist"
            null -> "My Health & Work checklist"
        }
        return ShareCodec.export(state.items.map { it.task }, name)
    }

    fun onShared() {
        viewModelScope.launch {
            settings.incrementShareCount()
            evaluateBadges(todayFlow.value)
        }
    }

    fun importFromText(text: String) {
        viewModelScope.launch {
            val imported = ShareCodec.tryImport(text)
            if (imported == null) {
                _events.emit("No Tracker checklist code found in that text")
                return@launch
            }
            dao.insertTasks(
                imported.map {
                    Task(
                        title = it.title,
                        notes = it.notes,
                        category = it.category,
                        isRecurring = it.isRecurring
                    )
                }
            )
            _events.emit("Imported ${imported.size} task(s) ✅")
        }
    }

    // --- Reminders ---

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setReminderEnabled(enabled) }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settings.setReminderTime(hour, minute)
            ReminderScheduler.reschedule(getApplication(), hour, minute)
        }
    }

    // --- Gamification ---

    private suspend fun evaluateBadges(day: Long) {
        val today = todayFlow.value
        val completionDays = dao.completionDaysOnce()
        val total = dao.totalCompletionsOnce()
        val xp = Stats.xp(total)

        val activeTasks = dao.activeTasksOnce()
        val doneBefore = dao.completedTaskIdsBefore(day).toSet()
        val doneOnDay = dao.completedTaskIdsForDayOnce(day).toSet()
        val dayList = activeTasks.filter { it.isRecurring || it.id !in doneBefore }
        val perfectDay = dayList.isNotEmpty() && dayList.all { it.id in doneOnDay }

        val stats = BadgeStats(
            totalCompletions = total,
            currentStreak = Stats.currentStreak(completionDays, today),
            bestStreak = Stats.bestStreak(completionDays),
            healthCompletions = dao.completionCountByCategoryOnce(Category.HEALTH),
            workCompletions = dao.completionCountByCategoryOnce(Category.WORK),
            level = Stats.level(xp),
            shareCount = settings.shareCount.first(),
            perfectDayToday = perfectDay
        )
        val awarded = dao.awardedBadgeIdsOnce().toSet()
        for (badge in Badges.newlyEarned(stats, awarded)) {
            dao.insertBadgeAward(BadgeAward(badge.id))
            _events.emit("${badge.emoji} Badge earned: ${badge.name}!")
        }
    }
}
