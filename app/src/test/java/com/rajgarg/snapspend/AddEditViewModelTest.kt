package com.rajgarg.snapspend

import app.cash.turbine.test
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseSource
import com.rajgarg.snapspend.data.ocr.ReceiptTextRecognizer
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.data.sound.Sound
import com.rajgarg.snapspend.data.sound.SoundEffects
import com.rajgarg.snapspend.domain.ReceiptParser
import com.rajgarg.snapspend.ui.components.todayUtcMillis
import com.rajgarg.snapspend.ui.navigation.AddEdit
import com.rajgarg.snapspend.ui.viewmodels.AddEditViewModel
import com.rajgarg.snapspend.ui.viewmodels.AmountError
import com.rajgarg.snapspend.ui.viewmodels.Feedback
import com.rajgarg.snapspend.ui.viewmodels.NOTE_MAX_LENGTH
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddEditViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<ExpenseRepository>(relaxed = true)
    private val recognizer = mockk<ReceiptTextRecognizer>(relaxed = true)
    private val parser = mockk<ReceiptParser>(relaxed = true)
    private val soundEffects = mockk<SoundEffects>(relaxed = true)

    private val food = Category(id = 1, name = "Food", colour = 0xFF4CAF50)
    private val travel = Category(id = 2, name = "Travel", colour = 0xFF2196F3)

    private val oneDayMillis = 24 * 60 * 60 * 1000L

    private fun createViewModel(expenseId: Long? = null): AddEditViewModel {
        every { repository.observeCategories() } returns flowOf(listOf(food, travel))
        return AddEditViewModel(
            AddEdit(expenseId = expenseId),
            repository,
            recognizer,
            parser,
            soundEffects
        )
    }

    private fun savedExpense(
        id: Long = 7L,
        amountMinor: Long = 25_050L,
        source: ExpenseSource = ExpenseSource.SCAN
    ) = Expense(
        id = id,
        amountMinor = amountMinor,
        currency = "INR",
        categoryId = travel.id,
        note = "Taxi",
        date = 1_000L,
        createdAt = 5_000L,
        source = source
    )

    // ---- initial state and input rules ----

    @Test
    fun newExpense_startsWithFirstCategorySelected() {
        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isEdit)
        assertFalse(state.isLoading)
        assertEquals(2, state.categories.size)
        assertEquals(food.id, state.selectedCategoryId)
    }

    @Test
    fun amountInput_keepsOnlyDigitsDotAndComma() {
        val viewModel = createViewModel()

        viewModel.onAmountChange("12ab,3.5x")

        assertEquals("12,3.5", viewModel.uiState.value.amountText)
    }

    @Test
    fun amountInput_isLimitedTo15Characters() {
        val viewModel = createViewModel()

        viewModel.onAmountChange("1".repeat(30))

        assertEquals(15, viewModel.uiState.value.amountText.length)
    }

    @Test
    fun note_isLimitedToMaxLength() {
        val viewModel = createViewModel()

        viewModel.onNoteChange("a".repeat(NOTE_MAX_LENGTH + 50))

        assertEquals(NOTE_MAX_LENGTH, viewModel.uiState.value.note.length)
    }

    // ---- validation ----

    @Test
    fun save_emptyAmount_showsEmptyError_andDoesNotSave() {
        val viewModel = createViewModel()

        viewModel.onSaveClick()

        assertEquals(AmountError.Empty, viewModel.uiState.value.amountError)
        coVerify(exactly = 0) { repository.saveExpense(any()) }
    }

    @Test
    fun save_invalidAmount_showsInvalidError() {
        val viewModel = createViewModel()
        viewModel.onAmountChange("1.2.3")

        viewModel.onSaveClick()

        assertEquals(AmountError.Invalid, viewModel.uiState.value.amountError)
        coVerify(exactly = 0) { repository.saveExpense(any()) }
    }

    @Test
    fun save_zeroAmount_showsNotPositiveError() {
        val viewModel = createViewModel()
        viewModel.onAmountChange("0")

        viewModel.onSaveClick()

        assertEquals(AmountError.NotPositive, viewModel.uiState.value.amountError)
        coVerify(exactly = 0) { repository.saveExpense(any()) }
    }

    @Test
    fun save_amountAboveLimit_showsTooLargeError() {
        val viewModel = createViewModel()
        viewModel.onAmountChange("1000000.01")

        viewModel.onSaveClick()

        assertEquals(AmountError.TooLarge, viewModel.uiState.value.amountError)
        coVerify(exactly = 0) { repository.saveExpense(any()) }
    }

    @Test
    fun save_amountExactlyAtLimit_isAccepted() {
        coEvery { repository.saveExpense(any()) } just Runs
        val viewModel = createViewModel()
        viewModel.onAmountChange("1000000")

        viewModel.onSaveClick()

        assertNull(viewModel.uiState.value.amountError)
        coVerify(exactly = 1) { repository.saveExpense(any()) }
    }

    @Test
    fun save_futureDate_showsDateError_andDoesNotSave() {
        val viewModel = createViewModel()
        viewModel.onAmountChange("100")
        viewModel.onDateSelected(todayUtcMillis() + 2 * oneDayMillis)

        viewModel.onSaveClick()

        assertTrue(viewModel.uiState.value.dateError)
        coVerify(exactly = 0) { repository.saveExpense(any()) }
    }

    @Test
    fun typingAfterError_clearsAmountError() {
        val viewModel = createViewModel()
        viewModel.onSaveClick()
        assertEquals(AmountError.Empty, viewModel.uiState.value.amountError)

        viewModel.onAmountChange("5")

        assertNull(viewModel.uiState.value.amountError)
    }

    @Test
    fun invalidSave_sendsErrorFeedback() = runTest {
        val viewModel = createViewModel()

        viewModel.feedbackEvents.test {
            viewModel.onSaveClick()
            assertEquals(Feedback.Error, awaitItem())
        }
    }

    // ---- successful save ----

    @Test
    fun save_newExpense_savesCorrectValues() {
        val captured = slot<Expense>()
        coEvery { repository.saveExpense(capture(captured)) } just Runs
        val viewModel = createViewModel()
        viewModel.onAmountChange("250.50")
        viewModel.onCategorySelected(travel.id)
        viewModel.onNoteChange("  Taxi  ")

        viewModel.onSaveClick()

        val saved = captured.captured
        assertEquals(0L, saved.id)
        assertEquals(25_050L, saved.amountMinor)
        assertEquals("INR", saved.currency)
        assertEquals(travel.id, saved.categoryId)
        assertEquals("Taxi", saved.note)
        assertEquals(ExpenseSource.MANUAL, saved.source)
    }

    @Test
    fun save_success_playsSavedSound() {
        coEvery { repository.saveExpense(any()) } just Runs
        val viewModel = createViewModel()
        viewModel.onAmountChange("100")

        viewModel.onSaveClick()

        verify(exactly = 1) { soundEffects.play(Sound.SAVED) }
    }

    @Test
    fun save_success_sendsSuccessFeedback() = runTest {
        coEvery { repository.saveExpense(any()) } just Runs
        val viewModel = createViewModel()
        viewModel.onAmountChange("100")

        viewModel.feedbackEvents.test {
            viewModel.onSaveClick()
            assertEquals(Feedback.Success, awaitItem())
        }
    }

    @Test
    fun save_success_closesTheScreen() = runTest {
        coEvery { repository.saveExpense(any()) } just Runs
        val viewModel = createViewModel()
        viewModel.onAmountChange("100")

        viewModel.closeEvents.test {
            viewModel.onSaveClick()
            assertEquals(Unit, awaitItem())
        }
    }

    @Test
    fun save_failure_showsSaveFailed_andStaysOnScreen() = runTest {
        coEvery { repository.saveExpense(any()) } throws RuntimeException("disk full")
        val viewModel = createViewModel()
        viewModel.onAmountChange("100")

        viewModel.feedbackEvents.test {
            viewModel.onSaveClick()

            assertEquals(Feedback.Error, awaitItem())
            assertTrue(viewModel.uiState.value.saveFailed)
            assertFalse(viewModel.uiState.value.isSaving)
        }
    }

    // ---- edit mode ----

    @Test
    fun editMode_loadsExistingExpenseIntoForm() {
        coEvery { repository.getExpense(7L) } returns savedExpense()

        val viewModel = createViewModel(expenseId = 7L)

        val state = viewModel.uiState.value
        assertTrue(state.isEdit)
        assertFalse(state.isLoading)
        assertEquals("250.50", state.amountText)
        assertEquals(travel.id, state.selectedCategoryId)
        assertEquals("Taxi", state.note)
        assertEquals(1_000L, state.dateMillis)
    }

    @Test
    fun editMode_save_keepsIdCreatedAtAndSource() {
        coEvery { repository.getExpense(7L) } returns savedExpense()
        val captured = slot<Expense>()
        coEvery { repository.saveExpense(capture(captured)) } just Runs
        val viewModel = createViewModel(expenseId = 7L)
        viewModel.onAmountChange("300")

        viewModel.onSaveClick()

        val saved = captured.captured
        assertEquals(7L, saved.id)
        assertEquals(30_000L, saved.amountMinor)
        assertEquals(5_000L, saved.createdAt)
        assertEquals(ExpenseSource.SCAN, saved.source)
    }

    @Test
    fun editMode_missingExpense_closesTheScreen() = runTest {
        coEvery { repository.getExpense(99L) } returns null
        val viewModel = createViewModel(expenseId = 99L)

        viewModel.closeEvents.test {
            assertEquals(Unit, awaitItem())
        }
    }
}