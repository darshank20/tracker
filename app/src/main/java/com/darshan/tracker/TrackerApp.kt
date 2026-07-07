package com.darshan.tracker

import android.app.Application
import com.darshan.tracker.data.AppDatabase
import com.darshan.tracker.data.SettingsRepository
import com.darshan.tracker.reminder.NotificationHelper
import com.darshan.tracker.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TrackerApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.build(this) }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        appScope.launch {
            val reminder = settings.reminderSettingsOnce()
            ReminderScheduler.ensureScheduled(this@TrackerApp, reminder.hour, reminder.minute)
        }
    }
}
