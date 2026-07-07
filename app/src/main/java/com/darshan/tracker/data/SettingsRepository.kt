package com.darshan.tracker.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class ReminderSettings(
    val enabled: Boolean = true,
    val hour: Int = 20,
    val minute: Int = 0
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val SHARE_COUNT = intPreferencesKey("share_count")
    }

    val reminderSettings: Flow<ReminderSettings> = context.dataStore.data.map { prefs ->
        ReminderSettings(
            enabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            hour = prefs[Keys.REMINDER_HOUR] ?: 20,
            minute = prefs[Keys.REMINDER_MINUTE] ?: 0
        )
    }

    val shareCount: Flow<Int> = context.dataStore.data.map { it[Keys.SHARE_COUNT] ?: 0 }

    suspend fun reminderSettingsOnce(): ReminderSettings = reminderSettings.first()

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun incrementShareCount(): Int {
        var newValue = 0
        context.dataStore.edit {
            newValue = (it[Keys.SHARE_COUNT] ?: 0) + 1
            it[Keys.SHARE_COUNT] = newValue
        }
        return newValue
    }
}
