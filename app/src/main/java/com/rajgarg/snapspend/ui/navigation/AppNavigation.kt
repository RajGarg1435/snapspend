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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.ui.screens.AddEditScreen
import com.rajgarg.snapspend.ui.screens.HomeScreen
import com.rajgarg.snapspend.ui.screens.SettingsScreen
import com.rajgarg.snapspend.ui.screens.StatsScreen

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
                FloatingActionButton(onClick = { backStack.add(AddEdit) }) {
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
            entryProvider = entryProvider<NavKey> {
                entry<Home> { HomeScreen(modifier = Modifier.padding(innerPadding)) }
                entry<AddEdit> { AddEditScreen(modifier = Modifier.padding(innerPadding)) }
                entry<Stats> { StatsScreen(modifier = Modifier.padding(innerPadding)) }
                entry<Settings> { SettingsScreen(modifier = Modifier.padding(innerPadding)) }
            }
        )
    }
}