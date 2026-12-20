package com.rajgarg.snapspend.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rajgarg.snapspend.data.reminder.ReminderScheduler
import com.rajgarg.snapspend.data.settings.SettingsRepository
import com.rajgarg.snapspend.data.sound.Sound
import com.rajgarg.snapspend.data.sound.SoundEffects
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Success(
        val reminderEnabled: Boolean,
        val reminderDay: Int,
        val soundEnabled: Boolean
    ) : SettingsUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val soundEffects: SoundEffects
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = repository.settings
        .map<_, SettingsUiState> { settings ->
            SettingsUiState.Success(
                reminderEnabled = settings.reminderEnabled,
                reminderDay = settings.reminderDay,
                soundEnabled = settings.soundEnabled
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState.Loading
        )

    fun onReminderToggled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setReminderEnabled(enabled)
            if (enabled) {
                reminderScheduler.schedule(repository.settings.first().reminderDay)
            } else {
                reminderScheduler.cancel()
            }
        }
    }

    fun onReminderDayChanged(day: Int) {
        viewModelScope.launch {
            repository.setReminderDay(day)
            if (repository.settings.first().reminderEnabled) {
                reminderScheduler.schedule(day)
            }
        }
    }

    fun onSoundToggled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
        // Preview: lets the user hear what they just turned on.
        if (enabled) soundEffects.playNow(Sound.SAVED)
    }

    // Temporary: used to test the notification without waiting a month. Removed on Day 13.
    fun onSendTestNotification() {
        reminderScheduler.sendTestNow()
    }
}