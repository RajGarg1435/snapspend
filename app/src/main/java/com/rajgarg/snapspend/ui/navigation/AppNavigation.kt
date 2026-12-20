package com.rajgarg.snapspend.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.ui.screens.AddEditScreen
import com.rajgarg.snapspend.ui.screens.HomeScreen
import com.rajgarg.snapspend.ui.screens.SettingsScreen
import com.rajgarg.snapspend.ui.screens.StatsScreen
import com.rajgarg.snapspend.ui.viewmodels.AddEditViewModel
import com.rajgarg.snapspend.ui.viewmodels.Feedback
import com.rajgarg.snapspend.ui.viewmodels.HomeViewModel
import com.rajgarg.snapspend.ui.viewmodels.SettingsViewModel
import com.rajgarg.snapspend.ui.viewmodels.StatsViewModel

private data class TabItem(
    val key: NavKey,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector
)

private val tabs = listOf(
    TabItem(Home, R.string.screen_home, Icons.Filled.Home),
    TabItem(Stats, R.string.screen_stats, Icons.Filled.DateRange),
    TabItem(Settings, R.string.screen_settings, Icons.Filled.Settings)
)

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Home)
    val currentKey = backStack.lastOrNull()
    val showBottomBar = tabs.any { it.key == currentKey }

    fun openTab(key: NavKey) {
        backStack.clear()
        backStack.add(Home)
        if (key != Home) backStack.add(key)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentKey == tab.key,
                            onClick = { openTab(tab.key) },
                            icon = { Icon(imageVector = tab.icon, contentDescription = null) },
                            label = { Text(text = stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentKey == Home) {
                FloatingActionButton(onClick = { backStack.add(AddEdit()) }) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.action_add_expense)
                    )
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider<NavKey> {
                entry<Home> {
                    val viewModel: HomeViewModel = hiltViewModel()
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    HomeScreen(
                        uiState = uiState,
                        onPreviousMonth = viewModel::onPreviousMonth,
                        onNextMonth = viewModel::onNextMonth,
                        onExpenseClick = { id -> backStack.add(AddEdit(expenseId = id)) },
                        onDeleteClick = viewModel::deleteExpense,
                        onAddClick = { backStack.add(AddEdit()) },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
                entry<AddEdit> { key ->
                    val viewModel = hiltViewModel<AddEditViewModel, AddEditViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key) }
                    )
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    val haptic = LocalHapticFeedback.current
                    LaunchedEffect(viewModel) {
                        viewModel.closeEvents.collect { backStack.removeLastOrNull() }
                    }
                    LaunchedEffect(viewModel) {
                        viewModel.feedbackEvents.collect { feedback ->
                            haptic.performHapticFeedback(
                                when (feedback) {
                                    Feedback.Success -> HapticFeedbackType.Confirm
                                    Feedback.Error -> HapticFeedbackType.Reject
                                }
                            )
                        }
                    }
                    AddEditScreen(
                        uiState = uiState,
                        onAmountChange = viewModel::onAmountChange,
                        onCategorySelected = viewModel::onCategorySelected,
                        onDateSelected = viewModel::onDateSelected,
                        onNoteChange = viewModel::onNoteChange,
                        onReceiptSelected = viewModel::onReceiptSelected,
                        onSaveClick = viewModel::onSaveClick,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
                entry<Stats> {
                    val viewModel: StatsViewModel = hiltViewModel()
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    StatsScreen(
                        uiState = uiState,
                        onRangeSelected = viewModel::onRangeSelected,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
                entry<Settings> {
                    val viewModel: SettingsViewModel = hiltViewModel()
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    SettingsScreen(
                        uiState = uiState,
                        onReminderToggled = viewModel::onReminderToggled,
                        onReminderDayChanged = viewModel::onReminderDayChanged,
                        onSendTestNotification = viewModel::onSendTestNotification,
                        onSoundToggled = viewModel::onSoundToggled,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        )
    }
}