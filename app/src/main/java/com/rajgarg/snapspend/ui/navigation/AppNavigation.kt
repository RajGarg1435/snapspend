package com.rajgarg.snapspend.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.rajgarg.snapspend.ui.screens.AddEditScreen
import com.rajgarg.snapspend.ui.screens.HomeScreen
import com.rajgarg.snapspend.ui.screens.SettingsScreen
import com.rajgarg.snapspend.ui.screens.StatsScreen

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Home)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider<NavKey> {
            entry<Home> {
                HomeScreen(
                    onAddClick = { backStack.add(AddEdit) },
                    onStatsClick = { backStack.add(Stats) },
                    onSettingsClick = { backStack.add(Settings) },
                    modifier = modifier
                )
            }
            entry<AddEdit> {
                AddEditScreen(modifier = modifier)
            }
            entry<Stats> {
                StatsScreen(modifier = modifier)
            }
            entry<Settings> {
                SettingsScreen(modifier = modifier)
            }
        }
    )
}