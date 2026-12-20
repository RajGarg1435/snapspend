package com.rajgarg.snapspend.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class AppSettings(
    val reminderEnabled: Boolean = false,
    val reminderDay: Int = 1, // day of the month, 1..28
    val soundEnabled: Boolean = true
)

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val settings: Flow<AppSettings> = dataStore.data
        // If the file cannot be read, fall back to defaults instead of crashing.
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                reminderEnabled = prefs[KEY_REMINDER_ENABLED] ?: false,
                reminderDay = (prefs[KEY_REMINDER_DAY] ?: DEFAULT_DAY).coerceIn(1, 28),
                soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true
            )
        }

    suspend fun setReminderEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderDay(day: Int) {
        dataStore.edit { it[KEY_REMINDER_DAY] = day.coerceIn(1, 28) }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_SOUND_ENABLED] = enabled }
    }

    private companion object {
        val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val KEY_REMINDER_DAY = intPreferencesKey("reminder_day")
        val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        const val DEFAULT_DAY = 1
    }
}