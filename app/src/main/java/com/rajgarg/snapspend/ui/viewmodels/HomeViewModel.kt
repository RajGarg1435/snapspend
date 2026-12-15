package com.rajgarg.snapspend.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Success(val expenses: List<ExpenseWithCategory>) : HomeUiState
    data object Error : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ExpenseRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = repository.observeExpenses()
        .map<List<ExpenseWithCategory>, HomeUiState> { list ->
            if (list.isEmpty()) HomeUiState.Empty else HomeUiState.Success(list)
        }
        .catch { emit(HomeUiState.Error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading
        )

    init {
        viewModelScope.launch { repository.seedCategoriesIfEmpty() }
    }

    fun addSampleExpense() {
        viewModelScope.launch { repository.addSampleExpense() }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch { repository.deleteExpense(id) }
    }
}