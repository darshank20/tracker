package com.darshan.tracker.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.darshan.tracker.TrackerApp
import com.darshan.tracker.gamification.Stats
import java.time.LocalDate

/**
 * Runs once a day around the user-chosen reminder time. Sends a notification when the
 * user hasn't completed anything today and either a streak is at risk or tasks are pending.
 */
class StreakReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as TrackerApp
        val settings = app.settings.reminderSettingsOnce()
        if (!settings.enabled) return Result.success()

        val dao = app.database.dao()
        val today = LocalDate.now().toEpochDay()
        val doneToday = dao.completionCountForDay(today)
        if (doneToday > 0) return Result.success() // already active today, nothing at risk

        val completionDays = dao.completionDaysOnce()
        val streak = Stats.currentStreak(completionDays, today)
        val pendingCount = dao.pendingTaskCountOnce()

        when {
            streak > 0 -> NotificationHelper.showStreakReminder(
                applicationContext,
                "🔥 Your $streak-day streak is at risk!",
                "Complete at least one task before midnight to keep your streak alive."
            )
            pendingCount > 0 -> NotificationHelper.showStreakReminder(
                applicationContext,
                "⬜ Your checklist is waiting",
                "You have $pendingCount task(s) on your checklist today. A small step still counts!"
            )
        }
        return Result.success()
    }
}
