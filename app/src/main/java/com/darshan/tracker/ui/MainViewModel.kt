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
import com.darshan.tracker.gamification.Stats
import com.darshan.tracker.reminder.ReminderScheduler
import com.darshan.tracker.share.ShareCodec
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ChecklistItem(
    val task: Task,
    val doneToday: Boolean
)

data class UiState(
    val items: List<ChecklistItem> = emptyList(),
    val filter: Category? = null,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val xp: Int = 0,
    val level: Int = 1,
    val levelProgress: Float = 0f,
    val totalCompletions: Int = 0,
    /** badgeId -> awardedAt epoch millis */
    val earnedBadges: Map<String, Long> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val trackerApp = app as TrackerApp
    private val dao = trackerApp.database.dao()
    private val settings = trackerApp.settings

    private val todayFlow = MutableStateFlow(LocalDate.now().toEpochDay())
    val filter = MutableStateFlow<Category?>(null)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events

    private data class Core(
        val tasks: List<Task>,
        val todayCompletions: List<Completion>,
        val completionDays: List<Long>,
        val totalCompletions: Int,
        val everCompletedIds: Set<Long>
    )

    private val core = combine(
        dao.activeTasks(),
        todayFlow.flatMapLatest { dao.completionsForDay(it) },
        dao.completionDays(),
        dao.totalCompletions(),
        dao.completedTaskIds()
    ) { tasks, todayCompletions, days, total, everIds ->
        Core(tasks, todayCompletions, days, total, everIds.toSet())
    }

    val uiState: StateFlow<UiState> = combine(
        core,
        dao.badgeAwards(),
        filter
    ) { core, awards, filter ->
        val today = todayFlow.value
        val doneTodayIds = core.todayCompletions.map { it.taskId }.toSet()
        val items = core.tasks
            .filter { filter == null || it.category == filter }
            .filter { task ->
                // Hide one-time tasks completed on an earlier day.
                task.isRecurring || task.id !in core.everCompletedIds || task.id in doneTodayIds
            }
            .map { ChecklistItem(it, it.id in doneTodayIds) }
        val xp = Stats.xp(core.totalCompletions)
        UiState(
            items = items,
            filter = filter,
            streak = Stats.currentStreak(core.completionDays, today),
            bestStreak = Stats.bestStreak(core.completionDays),
            xp = xp,
            level = Stats.level(xp),
            levelProgress = Stats.levelProgress(xp),
            totalCompletions = core.totalCompletions,
            earnedBadges = awards.associate { it.badgeId to it.awardedAt }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    val reminderState: StateFlow<ReminderSettings> = settings.reminderSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings())

    /** Re-evaluate "today" (call from onResume so the checklist rolls over at midnight). */
    fun refreshDay() {
        todayFlow.value = LocalDate.now().toEpochDay()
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
            val today = todayFlow.value
            if (item.doneToday) {
                dao.deleteCompletion(item.task.id, today)
            } else {
                dao.insertCompletion(Completion(taskId = item.task.id, day = today))
                evaluateBadges()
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
            evaluateBadges()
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

    private suspend fun evaluateBadges() {
        val today = todayFlow.value
        val completionDays = dao.completionDaysOnce()
        val total = dao.totalCompletionsOnce()
        val xp = Stats.xp(total)

        val activeTasks = dao.activeTasksOnce()
        val doneBefore = dao.completedTaskIdsBefore(today).toSet()
        val doneToday = dao.completedTaskIdsForDayOnce(today).toSet()
        val todayList = activeTasks.filter { it.isRecurring || it.id !in doneBefore }
        val perfectDay = todayList.isNotEmpty() && todayList.all { it.id in doneToday }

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
