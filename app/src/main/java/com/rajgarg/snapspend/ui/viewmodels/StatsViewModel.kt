package com.rajgarg.snapspend.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.ui.components.currentYearMonth
import com.rajgarg.snapspend.ui.components.endMillisUtc
import com.rajgarg.snapspend.ui.components.startMillisUtc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import javax.inject.Inject

enum class StatsRange(val months: Int) {
    One(1),
    Three(3),
    Six(6),
    Twelve(12)
}

data class MonthTotal(val month: YearMonth, val totalMinor: Long)

data class CategoryTotal(
    val name: String,
    val colour: Long,
    val totalMinor: Long,
    val share: Float // 0f..1f of the period total
)

sealed interface StatsContent {
    data object Loading : StatsContent
    data object Empty : StatsContent
    data class Success(
        val periodTotalMinor: Long,
        val averagePerMonthMinor: Long,
        val months: List<MonthTotal>,
        val categories: List<CategoryTotal>
    ) : StatsContent
    data object Error : StatsContent
}

data class StatsUiState(
    val range: StatsRange,
    val content: StatsContent
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val repository: ExpenseRepository
) : ViewModel() {

    private val selectedRange = MutableStateFlow(StatsRange.One)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<StatsUiState> = selectedRange
        .flatMapLatest { range ->
            val months = monthsEndingNow(range.months)
            repository
                .observeExpensesBetween(months.first().startMillisUtc(), months.last().endMillisUtc())
                .map { expenses -> StatsUiState(range, aggregateStats(expenses, months)) }
                .flowOn(Dispatchers.Default) // do the grouping work off the main thread
                .catch { emit(StatsUiState(range, StatsContent.Error)) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StatsUiState(selectedRange.value, StatsContent.Loading)
        )

    fun onRangeSelected(range: StatsRange) {
        selectedRange.value = range
    }
}

/** Oldest first, newest (this month) last. */
internal fun monthsEndingNow(count: Int): List<YearMonth> {
    val now = currentYearMonth()
    return (count - 1 downTo 0).map { now.minusMonths(it.toLong()) }
}

/** Pure function (no Android, no database) so it can be unit tested later. */
internal fun aggregateStats(
    expenses: List<ExpenseWithCategory>,
    months: List<YearMonth>
): StatsContent {
    if (expenses.isEmpty()) return StatsContent.Empty

    val totalByMonth: Map<YearMonth, Long> = expenses
        .groupBy { YearMonth.from(Instant.ofEpochMilli(it.expense.date).atZone(ZoneOffset.UTC)) }
        .mapValues { (_, list) -> list.sumOf { it.expense.amountMinor } }

    val monthTotals = months.map { MonthTotal(it, totalByMonth[it] ?: 0L) }
    val periodTotal = monthTotals.sumOf { it.totalMinor }

    val categories = expenses
        .groupBy { it.category.id }
        .map { (_, list) ->
            val category = list.first().category
            val total = list.sumOf { it.expense.amountMinor }
            CategoryTotal(
                name = category.name,
                colour = category.colour,
                totalMinor = total,
                share = if (periodTotal > 0L) total.toFloat() / periodTotal else 0f
            )
        }
        .sortedByDescending { it.totalMinor }

    return StatsContent.Success(
        periodTotalMinor = periodTotal,
        averagePerMonthMinor = periodTotal / months.size,
        months = monthTotals,
        categories = categories
    )
}