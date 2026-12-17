package com.rajgarg.snapspend.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseSource
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.ui.components.MAX_AMOUNT_MINOR
import com.rajgarg.snapspend.ui.components.minorToPlainText
import com.rajgarg.snapspend.ui.components.parseAmountMinor
import com.rajgarg.snapspend.ui.components.todayUtcMillis
import com.rajgarg.snapspend.ui.navigation.AddEdit
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

enum class AmountError { Empty, Invalid, NotPositive, TooLarge }

data class AddEditUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val amountText: String = "",
    val amountError: AmountError? = null,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val categoryError: Boolean = false,
    val dateMillis: Long = todayUtcMillis(),
    val dateError: Boolean = false,
    val note: String = "",
    val saveFailed: Boolean = false
)

@HiltViewModel(assistedFactory = AddEditViewModel.Factory::class)
class AddEditViewModel @AssistedInject constructor(
    @Assisted private val key: AddEdit,
    private val repository: ExpenseRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(key: AddEdit): AddEditViewModel
    }

    private val _uiState = MutableStateFlow(
        AddEditUiState(isEdit = key.expenseId != null, isLoading = key.expenseId != null)
    )
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    // One-time event: tells the screen to close itself (after save, or if the expense is missing).
    private val _closeEvents = Channel<Unit>(Channel.BUFFERED)
    val closeEvents = _closeEvents.receiveAsFlow()

    private var existing: Expense? = null

    init {
        viewModelScope.launch {
            repository.observeCategories().collect { categories ->
                _uiState.update { state ->
                    state.copy(
                        categories = categories,
                        selectedCategoryId = state.selectedCategoryId ?: categories.firstOrNull()?.id
                    )
                }
            }
        }
        val id = key.expenseId
        if (id != null) {
            viewModelScope.launch { loadExpense(id) }
        }
    }

    private suspend fun loadExpense(id: Long) {
        val expense = repository.getExpense(id)
        if (expense == null) {
            _closeEvents.send(Unit)
            return
        }
        existing = expense
        _uiState.update {
            it.copy(
                isLoading = false,
                amountText = minorToPlainText(expense.amountMinor),
                selectedCategoryId = expense.categoryId,
                dateMillis = expense.date,
                note = expense.note
            )
        }
    }

    fun onAmountChange(text: String) {
        val filtered = text.filter { it.isDigit() || it == '.' || it == ',' }.take(15)
        _uiState.update { it.copy(amountText = filtered, amountError = null, saveFailed = false) }
    }

    fun onCategorySelected(id: Long) {
        _uiState.update { it.copy(selectedCategoryId = id, categoryError = false) }
    }

    fun onDateSelected(millis: Long) {
        _uiState.update { it.copy(dateMillis = millis, dateError = false) }
    }

    fun onNoteChange(text: String) {
        _uiState.update { it.copy(note = text.take(200)) }
    }

    fun onSaveClick() {
        val state = _uiState.value
        if (state.isSaving) return

        val minor = parseAmountMinor(state.amountText)
        val categoryId = state.selectedCategoryId
        val dateInFuture = state.dateMillis > todayUtcMillis()
        val amountError = when {
            state.amountText.isBlank() -> AmountError.Empty
            minor == null -> AmountError.Invalid
            minor <= 0L -> AmountError.NotPositive
            minor > MAX_AMOUNT_MINOR -> AmountError.TooLarge
            else -> null
        }
        if (amountError != null || minor == null || categoryId == null || dateInFuture) {
            _uiState.update {
                it.copy(
                    amountError = amountError,
                    categoryError = categoryId == null,
                    dateError = dateInFuture
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val base = existing
            val expense = Expense(
                id = base?.id ?: 0L,
                amountMinor = minor,
                currency = base?.currency ?: "INR",
                categoryId = categoryId,
                note = state.note.trim(),
                date = state.dateMillis,
                createdAt = base?.createdAt ?: now,
                source = base?.source ?: ExpenseSource.MANUAL
            )
            try {
                repository.saveExpense(expense)
                _closeEvents.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }
}