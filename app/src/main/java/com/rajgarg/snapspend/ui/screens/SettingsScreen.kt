package com.rajgarg.snapspend.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.ui.viewmodels.SettingsUiState
import kotlin.math.roundToInt

private const val GITHUB_URL = "https://github.com/RajGarg1435/snapspend"

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onReminderToggled: (Boolean) -> Unit,
    onReminderDayChanged: (Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onSoundToggled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showBlockedHint by rememberSaveable { mutableStateOf(false) }

    // Android 13+: the system shows the permission dialog; we only turn the reminder on if allowed.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        showBlockedHint = !granted
        if (granted) onReminderToggled(true)
    }

    val handleToggle: (Boolean) -> Unit = { enable ->
        showBlockedHint = false
        val needsPermission = enable &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onReminderToggled(enable)
        }
    }

    val openNotificationSettings: () -> Unit = {
        val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        context.startActivity(intent)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
            is SettingsUiState.Success -> {
                ReminderSettings(
                    state = uiState,
                    showBlockedHint = showBlockedHint,
                    onReminderToggled = handleToggle,
                    onReminderDayChanged = onReminderDayChanged,
                    onOpenNotificationSettings = openNotificationSettings,
                    onSendTestNotification = onSendTestNotification
                )
                HorizontalDivider()
                SoundSettings(
                    enabled = uiState.soundEnabled,
                    onToggled = onSoundToggled
                )
            }
        }

        HorizontalDivider()
        AboutSection()
    }
}

@Composable
private fun ReminderSettings(
    state: SettingsUiState.Success,
    showBlockedHint: Boolean,
    onReminderToggled: (Boolean) -> Unit,
    onReminderDayChanged: (Int) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSendTestNotification: () -> Unit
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

    if (showBlockedHint) {
        Column {
            Text(
                text = stringResource(R.string.settings_notifications_blocked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            TextButton(onClick = onOpenNotificationSettings) {
                Text(text = stringResource(R.string.settings_open_notification_settings))
            }
        }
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
            steps = 26, // 28 positions: day 1 to day 28
            enabled = state.reminderEnabled
        )
    }

    Text(
        text = stringResource(R.string.settings_reminder_time_note),
        style = MaterialTheme.typography.bodySmall
    )

    // Temporary (Day 13: remove). Runs the real worker once, right now.
    TextButton(
        onClick = onSendTestNotification,
        enabled = state.reminderEnabled
    ) {
        Text(text = stringResource(R.string.settings_send_test))
    }
}

@Composable
private fun AboutSection() {
    // UI-only state: survives rotation, needs no ViewModel.
    var expanded by rememberSaveable { mutableStateOf(false) }
    val arrowAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "aboutArrow"
    )
    val context = LocalContext.current
    val versionName = remember { context.appVersionName() }
    val uriHandler = LocalUriHandler.current
    val expandedText = stringResource(R.string.state_expanded)
    val collapsedText = stringResource(R.string.state_collapsed)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = if (expanded) expandedText else collapsedText }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_about_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null, // the row's state is announced via semantics
                modifier = Modifier.rotate(arrowAngle)
            )
        }

        // Default enter/exit = fade + expand/shrink vertically (the "slide" effect).
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_about_version, versionName),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.settings_about_developer),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(R.string.settings_about_description),
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { uriHandler.openUri(GITHUB_URL) }) {
                    Text(text = stringResource(R.string.settings_about_github))
                }
            }
        }
    }
}

private fun Context.appVersionName(): String {
    val info = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
    return info?.versionName ?: "1.0"
}