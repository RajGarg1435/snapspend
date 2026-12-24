package com.rajgarg.snapspend.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.data.sound.Sound
import com.rajgarg.snapspend.data.sound.SoundEffects
import com.rajgarg.snapspend.ui.components.currentYearMonth
import com.rajgarg.snapspend.ui.components.endMillisUtc
import com.rajgarg.snapspend.ui.components.startMillisUtc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

sealed interface HomeContent {
    data object Loading : HomeContent
    data object Empty : HomeContent
    data class Success(val expenses: List<ExpenseWithCategory>) : HomeContent
    data object Error : HomeContent
}

data class HomeUiState(
    val month: YearMonth,
    val canGoNext: Boolean,
    val totalMinor: Long = 0L,
    val content: HomeContent
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ExpenseRepository,
    private val soundEffects: SoundEffects
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(currentYearMonth())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = selectedMonth
        .flatMapLatest { month ->
            val canGoNext = month < currentYearMonth()
            repository.observeExpensesBetween(month.startMillisUtc(), month.endMillisUtc())
                .map { list ->
                    HomeUiState(
                        month = month,
                        canGoNext = canGoNext,
                        totalMinor = list.sumOf { it.expense.amountMinor },
                        content = if (list.isEmpty()) {
                            HomeContent.Empty
                        } else {
                            HomeContent.Success(list)
                        }
                    )
                }
                .catch {
                    emit(HomeUiState(month = month, canGoNext = canGoNext, content = HomeContent.Error))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(
                month = selectedMonth.value,
                canGoNext = false,
                content = HomeContent.Loading
            )
        )

    init {
        viewModelScope.launch { repository.ensureDefaultCategories() }
    }

    fun onPreviousMonth() {
        selectedMonth.update { it.minusMonths(1) }
    }

    fun onNextMonth() {
        selectedMonth.update { if (it < currentYearMonth()) it.plusMonths(1) else it }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
            soundEffects.play(Sound.DELETED)
        }
    }
}