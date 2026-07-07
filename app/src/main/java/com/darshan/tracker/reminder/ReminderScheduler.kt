package com.darshan.tracker.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

object ReminderScheduler {

    private const val WORK_NAME = "streak_reminder"

    /** Called on app start; keeps an existing schedule if one is already registered. */
    fun ensureScheduled(context: Context, hour: Int, minute: Int) {
        enqueue(context, hour, minute, ExistingPeriodicWorkPolicy.KEEP)
    }

    /** Called when the user changes the reminder time; replaces the schedule. */
    fun reschedule(context: Context, hour: Int, minute: Int) {
        enqueue(context, hour, minute, ExistingPeriodicWorkPolicy.UPDATE)
    }

    private fun enqueue(
        context: Context,
        hour: Int,
        minute: Int,
        policy: ExistingPeriodicWorkPolicy
    ) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(LocalTime.of(hour, minute))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val initialDelay = Duration.between(now, next)

        val request = PeriodicWorkRequestBuilder<StreakReminderWorker>(Duration.ofDays(1))
            .setInitialDelay(initialDelay)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, policy, request)
    }
}
