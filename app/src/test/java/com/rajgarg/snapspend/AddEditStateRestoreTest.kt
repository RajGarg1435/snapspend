package com.rajgarg.snapspend

import androidx.lifecycle.SavedStateHandle
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseSource
import com.rajgarg.snapspend.data.ocr.ReceiptTextRecognizer
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.data.sound.SoundEffects
import com.rajgarg.snapspend.domain.ReceiptParser
import com.rajgarg.snapspend.ui.navigation.AddEdit
import com.rajgarg.snapspend.ui.viewmodels.AddEditViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

/** Simulates process death: a brand-new ViewModel is built from the same SavedStateHandle. */
class AddEditStateRestoreTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<ExpenseRepository>(relaxed = true).also {
        every { it.observeCategories() } returns flowOf(
            listOf(Category(1L, "Food", 0xFFE57373), Category(2L, "Travel", 0xFF64B5F6))
        )
    }
    private val recognizer = mockk<ReceiptTextRecognizer>(relaxed = true)
    private val parser = mockk<ReceiptParser>(relaxed = true)
    private val soundEffects = mockk<SoundEffects>(relaxed = true)

    private fun createViewModel(
        handle: SavedStateHandle,
        key: AddEdit = AddEdit()
    ) = AddEditViewModel(key, repository, recognizer, parser, soundEffects, handle)

    @Test
    fun newViewModel_restoresTypedFormFromSavedState() = runTest {
        val handle = SavedStateHandle()
        val first = createViewModel(handle)
        first.onAmountChange("250.50")
        first.onNoteChange("chai")
        first.onCategorySelected(2L)
        first.onDateSelected(1_700_000_000_000L)

        // "Process died": nothing survives except the handle.
        val second = createViewModel(handle)

        val state = second.uiState.value
        assertEquals("250.50", state.amountText)
        assertEquals("chai", state.note)
        assertEquals(2L, state.selectedCategoryId)
        assertEquals(1_700_000_000_000L, state.dateMillis)
    }

    @Test
    fun freshViewModel_startsWithEmptyForm() = runTest {
        val state = createViewModel(SavedStateHandle()).uiState.value

        assertEquals("", state.amountText)
        assertEquals("", state.note)
        assertFalse(state.isEdit)
    }

    @Test
    fun editMode_restoredEditsAreNotOverwrittenByDatabaseCopy() = runTest {
        coEvery { repository.getExpense(5L) } returns Expense(
            id = 5L,
            amountMinor = 25_000L,
            currency = "INR",
            categoryId = 1L,
            note = "old note",
            date = 1_700_000_000_000L,
            createdAt = 1_700_000_000_000L,
            source = ExpenseSource.MANUAL
        )
        val handle = SavedStateHandle()
        handle["form_amount"] = "999"
        handle["form_note"] = "edited before kill"

        val state = createViewModel(handle, AddEdit(expenseId = 5L)).uiState.value

        assertEquals("999", state.amountText)
        assertEquals("edited before kill", state.note)
        assertFalse(state.isLoading)
    }
}