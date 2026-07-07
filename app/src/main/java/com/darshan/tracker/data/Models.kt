package com.darshan.tracker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Category(val label: String, val emoji: String) {
    HEALTH("Health", "💪"), // 💪
    WORK("Work", "💼")      // 💼
}

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val category: Category,
    /** Recurring tasks reappear on the checklist every day; one-time tasks disappear once done. */
    val isRecurring: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

/** One row per task per day it was checked off. `day` is LocalDate.toEpochDay(). */
@Entity(
    tableName = "completions",
    primaryKeys = ["taskId", "day"],
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("day"), Index("taskId")]
)
data class Completion(
    val taskId: Long,
    val day: Long,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "badge_awards")
data class BadgeAward(
    @PrimaryKey val badgeId: String,
    val awardedAt: Long = System.currentTimeMillis()
)
