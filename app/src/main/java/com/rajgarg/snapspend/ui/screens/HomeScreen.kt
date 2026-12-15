package com.rajgarg.snapspend.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rajgarg.snapspend.R

@Composable
fun HomeScreen(
    onAddClick: () -> Unit,
    onStatsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = stringResource(R.string.screen_home))
        Button(onClick = onAddClick) {
            Text(text = stringResource(R.string.action_add_expense))
        }
        Button(onClick = onStatsClick) {
            Text(text = stringResource(R.string.screen_stats))
        }
        Button(onClick = onSettingsClick) {
            Text(text = stringResource(R.string.screen_settings))
        }
    }
}