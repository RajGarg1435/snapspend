package com.rajgarg.snapspend.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import com.rajgarg.snapspend.ui.components.formatMoney
import com.rajgarg.snapspend.ui.viewmodels.HomeUiState

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onAddSampleClick: () -> Unit,
    onDeleteClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Button(
            onClick = onAddSampleClick,
            modifier = Modifier.padding(16.dp)
        ) {
            Text(text = stringResource(R.string.action_add_sample))
        }
        when (uiState) {
            HomeUiState.Loading -> CenteredContent { CircularProgressIndicator() }
            HomeUiState.Empty -> CenteredContent { Text(text = stringResource(R.string.home_empty)) }
            HomeUiState.Error -> CenteredContent { Text(text = stringResource(R.string.home_error)) }
            is HomeUiState.Success -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(items = uiState.expenses, key = { it.expense.id }) { item ->
                    ExpenseRow(item = item, onDeleteClick = onDeleteClick)
                }
            }
        }
    }
}

@Composable
private fun CenteredContent(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
private fun ExpenseRow(
    item: ExpenseWithCategory,
    onDeleteClick: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(Color(item.category.colour), CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = item.category.name, style = MaterialTheme.typography.bodyLarge)
            if (item.expense.note.isNotBlank()) {
                Text(text = item.expense.note, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(
            text = formatMoney(item.expense.amountMinor, item.expense.currency),
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = { onDeleteClick(item.expense.id) }) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.action_delete_expense)
            )
        }
    }
}