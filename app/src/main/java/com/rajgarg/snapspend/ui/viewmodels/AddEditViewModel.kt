package com.rajgarg.snapspend.ui.viewmodels

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseSource
import com.rajgarg.snapspend.data.ocr.ReceiptTextRecognizer
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.data.sound.Sound
import com.rajgarg.snapspend.data.sound.SoundEffects
import com.rajgarg.snapspend.domain.ReceiptParser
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

enum class ScanResult { Filled, FilledGuess, NoAmount, Failed }

/** One-time vibration request from the ViewModel; the screen performs it. */
enum class Feedback { Success, Error }

const val NOTE_MAX_LENGTH = 200

// Keys under which the form is kept in SavedStateHandle (survives process death).
private const val KEY_AMOUNT = "form_amount"
private const val KEY_CATEGORY = "form_category"
private const val KEY_DATE = "form_date"
private const val KEY_NOTE = "form_note"
private const val KEY_SCAN = "form_from_scan"
private val FORM_KEYS = listOf(KEY_AMOUNT, KEY_CATEGORY, KEY_DATE, KEY_NOTE)

data class AddEditUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isScanning: Boolean = false,
    val scanResult: ScanResult? = null,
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
    private val repository: ExpenseRepository,
    private val recognizer: ReceiptTextRecognizer,
    private val parser: ReceiptParser,
    private val soundEffects: SoundEffects,
    // Hilt provides the real one. The default only keeps older unit tests compiling.
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(key: AddEdit): AddEditViewModel
    }

    // True when the process was killed and Android gave us back what the user had typed.
    private val hasRestoredForm = FORM_KEYS.any { savedStateHandle.contains(it) }

    private val _uiState = MutableStateFlow(
        AddEditUiState(
            isEdit = key.expenseId != null,
            isLoading = key.expenseId != null,
            amountText = savedStateHandle.get<String>(KEY_AMOUNT) ?: "",
            selectedCategoryId = savedStateHandle.get<Long>(KEY_CATEGORY),
            dateMillis = savedStateHandle.get<Long>(KEY_DATE) ?: todayUtcMillis(),
            note = savedStateHandle.get<String>(KEY_NOTE) ?: ""
        )
    )
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    // One-time event: tells the screen to close itself (after save, or if the expense is missing).
    private val _closeEvents = Channel<Unit>(Channel.BUFFERED)
    val closeEvents = _closeEvents.receiveAsFlow()

    // One-time event: tells the screen to vibrate. Not part of the state, so it never replays on rotation.
    private val _feedbackEvents = Channel<Feedback>(Channel.BUFFERED)
    val feedbackEvents = _feedbackEvents.receiveAsFlow()

    private var existing: Expense? = null

    // True once a scan has filled the amount; such an expense is saved with source = SCAN.
    private var filledFromScan = savedStateHandle.get<Boolean>(KEY_SCAN) ?: false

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
        if (hasRestoredForm) {
            // The user's unsaved edits were restored; the database copy must not overwrite them.
            _uiState.update { it.copy(isLoading = false) }
            return
        }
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
        savedStateHandle[KEY_AMOUNT] = filtered
        _uiState.update {
            it.copy(
                amountText = filtered,
                amountError = null,
                scanResult = null,
                saveFailed = false
            )
        }
    }

    fun onCategorySelected(id: Long) {
        savedStateHandle[KEY_CATEGORY] = id
        _uiState.update { it.copy(selectedCategoryId = id, categoryError = false) }
    }

    fun onDateSelected(millis: Long) {
        savedStateHandle[KEY_DATE] = millis
        _uiState.update { it.copy(dateMillis = millis, dateError = false) }
    }

    fun onNoteChange(text: String) {
        val limited = text.take(NOTE_MAX_LENGTH)
        savedStateHandle[KEY_NOTE] = limited
        _uiState.update { it.copy(note = limited) }
    }

    /** Called with the image the user picked. Fills the amount field; never saves by itself. */
    fun onReceiptSelected(uri: Uri) {
        if (_uiState.value.isScanning) return
        _uiState.update { it.copy(isScanning = true, scanResult = null) }
        viewModelScope.launch {
            try {
                val text = recognizer.recognize(uri)
                val parsed = parser.parseTotal(text)
                if (parsed == null) {
                    _feedbackEvents.trySend(Feedback.Error)
                    _uiState.update {
                        it.copy(isScanning = false, scanResult = ScanResult.NoAmount)
                    }
                } else {
                    filledFromScan = true
                    savedStateHandle[KEY_SCAN] = true
                    val amountText = minorToPlainText(parsed.amountMinor)
                    savedStateHandle[KEY_AMOUNT] = amountText
                    // Sound and vibration only for a confident total, not for a guess.
                    if (!parsed.isGuess) {
                        soundEffects.play(Sound.SCAN_DONE)
                        _feedbackEvents.trySend(Feedback.Success)
                    }
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            amountText = amountText,
                            amountError = null,
                            scanResult = if (parsed.isGuess) {
                                ScanResult.FilledGuess
                            } else {
                                ScanResult.Filled
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _feedbackEvents.trySend(Feedback.Error)
                _uiState.update { it.copy(isScanning = false, scanResult = ScanResult.Failed) }
            }
        }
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
            _feedbackEvents.trySend(Feedback.Error)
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
        val base = existing
        val source = if (filledFromScan) ExpenseSource.SCAN else base?.source ?: ExpenseSource.MANUAL
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val expense = Expense(
                id = base?.id ?: 0L,
                amountMinor = minor,
                currency = base?.currency ?: "INR",
                categoryId = categoryId,
                note = state.note.trim(),
                date = state.dateMillis,
                createdAt = base?.createdAt ?: now,
                source = source
            )
            try {
                repository.saveExpense(expense)
                soundEffects.play(Sound.SAVED)
                _feedbackEvents.trySend(Feedback.Success)
                _closeEvents.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _feedbackEvents.trySend(Feedback.Error)
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }
}