package com.darshan.tracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {

    // --- Tasks ---

    @Query("SELECT * FROM tasks WHERE isArchived = 0 ORDER BY category, createdAt")
    fun activeTasks(): Flow<List<Task>>

    @Insert
    suspend fun insertTask(task: Task): Long

    @Insert
    suspend fun insertTasks(tasks: List<Task>)

    @Update
    suspend fun updateTask(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("SELECT * FROM tasks WHERE isArchived = 0")
    suspend fun activeTasksOnce(): List<Task>

    /** Active tasks still actionable today: recurring ones, plus one-time tasks never completed. */
    @Query(
        "SELECT COUNT(*) FROM tasks t WHERE t.isArchived = 0 AND (t.isRecurring = 1 " +
            "OR NOT EXISTS (SELECT 1 FROM completions c WHERE c.taskId = t.id))"
    )
    suspend fun pendingTaskCountOnce(): Int

    // --- Completions ---

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: Completion)

    @Query("DELETE FROM completions WHERE taskId = :taskId AND day = :day")
    suspend fun deleteCompletion(taskId: Long, day: Long)

    @Query("SELECT * FROM completions WHERE day = :day")
    fun completionsForDay(day: Long): Flow<List<Completion>>

    @Query("SELECT COUNT(*) FROM completions WHERE day = :day")
    suspend fun completionCountForDay(day: Long): Int

    @Query("SELECT DISTINCT day FROM completions")
    fun completionDays(): Flow<List<Long>>

    @Query("SELECT DISTINCT day FROM completions")
    suspend fun completionDaysOnce(): List<Long>

    @Query("SELECT COUNT(*) FROM completions")
    fun totalCompletions(): Flow<Int>

    @Query("SELECT COUNT(*) FROM completions")
    suspend fun totalCompletionsOnce(): Int

    @Query("SELECT DISTINCT taskId FROM completions")
    fun completedTaskIds(): Flow<List<Long>>

    @Query("SELECT DISTINCT taskId FROM completions WHERE day < :day")
    suspend fun completedTaskIdsBefore(day: Long): List<Long>

    @Query("SELECT taskId FROM completions WHERE day = :day")
    suspend fun completedTaskIdsForDayOnce(day: Long): List<Long>

    @Query(
        "SELECT COUNT(*) FROM completions c " +
            "JOIN tasks t ON t.id = c.taskId WHERE t.category = :category"
    )
    suspend fun completionCountByCategoryOnce(category: Category): Int

    // --- Badges ---

    @Query("SELECT * FROM badge_awards")
    fun badgeAwards(): Flow<List<BadgeAward>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBadgeAward(award: BadgeAward)

    @Query("SELECT badgeId FROM badge_awards")
    suspend fun awardedBadgeIdsOnce(): List<String>
}
