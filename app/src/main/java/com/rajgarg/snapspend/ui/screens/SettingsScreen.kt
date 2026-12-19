package com.rajgarg.snapspend.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.ui.viewmodels.SettingsUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onReminderToggled: (Boolean) -> Unit,
    onReminderDayChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.screen_settings),
            style = MaterialTheme.typography.headlineSmall
        )

        when (uiState) {
            SettingsUiState.Loading -> Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            is SettingsUiState.Success -> ReminderSettings(
                state = uiState,
                onReminderToggled = onReminderToggled,
                onReminderDayChanged = onReminderDayChanged
            )
        }
    }
}

@Composable
private fun ReminderSettings(
    state: SettingsUiState.Success,
    onReminderToggled: (Boolean) -> Unit,
    onReminderDayChanged: (Int) -> Unit
) {
    // The whole row is the touch target for the switch (48dp+ and one TalkBack element).
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = state.reminderEnabled,
                role = Role.Switch,
                onValueChange = onReminderToggled
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_reminder_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.settings_reminder_description),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = state.reminderEnabled, onCheckedChange = null)
    }

    // The slider moves freely while dragging; the value is saved once, when the finger lifts.
    var sliderValue by remember(state.reminderDay) {
        mutableFloatStateOf(state.reminderDay.toFloat())
    }
    Column {
        Text(
            text = stringResource(R.string.settings_reminder_day, sliderValue.roundToInt()),
            style = MaterialTheme.typography.bodyLarge
        )
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { onReminderDayChanged(sliderValue.roundToInt()) },
            valueRange = 1f..28f,
            steps = 26, // 28 positions: day 1 .. day 28
            enabled = state.reminderEnabled
        )
    }

    Text(
        text = stringResource(R.string.settings_reminder_time_note),
        style = MaterialTheme.typography.bodySmall
    )
}