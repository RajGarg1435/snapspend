package com.rajgarg.snapspend.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rajgarg.snapspend.data.reminder.ReminderScheduler
import com.rajgarg.snapspend.data.settings.SettingsRepository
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
        val reminderDay: Int
    ) : SettingsUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = repository.settings
        .map<_, SettingsUiState> { settings ->
            SettingsUiState.Success(
                reminderEnabled = settings.reminderEnabled,
                reminderDay = settings.reminderDay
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

    // Temporary: used to test the notification without waiting a month. Removed on Day 13.
    fun onSendTestNotification() {
        reminderScheduler.sendTestNow()
    }
}