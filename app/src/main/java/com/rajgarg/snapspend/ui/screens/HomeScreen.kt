package com.rajgarg.snapspend.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import com.rajgarg.snapspend.ui.components.formatDate
import com.rajgarg.snapspend.ui.components.formatMoney
import com.rajgarg.snapspend.ui.components.formatMonth
import com.rajgarg.snapspend.ui.viewmodels.HomeContent
import com.rajgarg.snapspend.ui.viewmodels.HomeUiState

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onExpenseClick: (Long) -> Unit,
    onDeleteClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Id of the expense waiting for delete confirmation (null = no dialog).
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val haptic = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxSize()) {
        MonthHeader(
            uiState = uiState,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth
        )

        val contentModifier = Modifier
            .weight(1f)
            .fillMaxWidth()

        when (val content = uiState.content) {
            HomeContent.Loading -> CenteredContent(contentModifier) {
                CircularProgressIndicator()
            }
            HomeContent.Empty -> EmptyState(
                // The next-month arrow is disabled only on the current month.
                isCurrentMonth = !uiState.canGoNext,
                onAddClick = onAddClick,
                modifier = contentModifier
            )
            HomeContent.Error -> CenteredContent(contentModifier) {
                Text(text = stringResource(R.string.home_error))
            }
            is HomeContent.Success -> LazyColumn(
                modifier = contentModifier,
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                items(items = content.expenses, key = { it.expense.id }) { item ->
                    ExpenseRow(
                        item = item,
                        onClick = onExpenseClick,
                        onDeleteClick = { id -> pendingDeleteId = id }
                    )
                }
            }
        }
    }

    val pendingId = pendingDeleteId
    if (pendingId != null) {
        val item = (uiState.content as? HomeContent.Success)
            ?.expenses
            ?.firstOrNull { it.expense.id == pendingId }
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(text = stringResource(R.string.dialog_delete_title)) },
            text = {
                Text(
                    text = if (item != null) {
                        stringResource(
                            R.string.dialog_delete_message_item,
                            item.category.name,
                            formatMoney(item.expense.amountMinor, item.expense.currency)
                        )
                    } else {
                        stringResource(R.string.dialog_delete_message)
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDeleteClick(pendingId)
                    pendingDeleteId = null
                }) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun MonthHeader(
    uiState: HomeUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_previous_month)
                )
            }
            Text(
                text = formatMonth(uiState.month),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(onClick = onNextMonth, enabled = uiState.canGoNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.action_next_month)
                )
            }
        }
        Text(
            text = stringResource(
                R.string.home_month_total,
                formatMoney(uiState.totalMinor, "INR")
            ),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun CenteredContent(modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        content()
    }
}

/**
 * Friendly empty state. The "add" button is shown only for the current month,
 * because adding an expense to a past, empty month is much less common.
 */
@Composable
private fun EmptyState(
    isCurrentMonth: Boolean,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_notification),
            contentDescription = null, // decorative
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.home_empty_month),
            style = MaterialTheme.typography.titleMedium
        )
        if (isCurrentMonth) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.home_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onAddClick) {
                Text(text = stringResource(R.string.action_add_expense))
            }
        }
    }
}

@Composable
private fun ExpenseRow(
    item: ExpenseWithCategory,
    onClick: (Long) -> Unit,
    onDeleteClick: (Long) -> Unit
) {
    val date = formatDate(item.expense.date)
    val subtitle = if (item.expense.note.isBlank()) date else "$date · ${item.expense.note}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(item.expense.id) }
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
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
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