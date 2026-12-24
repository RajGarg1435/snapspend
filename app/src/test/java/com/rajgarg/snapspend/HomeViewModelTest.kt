package com.rajgarg.snapspend

import app.cash.turbine.test
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseSource
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.data.sound.Sound
import com.rajgarg.snapspend.data.sound.SoundEffects
import com.rajgarg.snapspend.ui.components.currentYearMonth
import com.rajgarg.snapspend.ui.viewmodels.HomeContent
import com.rajgarg.snapspend.ui.viewmodels.HomeViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<ExpenseRepository>(relaxed = true)
    private val soundEffects = mockk<SoundEffects>(relaxed = true)

    private val food = Category(id = 1, name = "Food", colour = 0xFF4CAF50)

    private fun item(amountMinor: Long, id: Long) = ExpenseWithCategory(
        expense = Expense(
            id = id,
            amountMinor = amountMinor,
            currency = "INR",
            categoryId = food.id,
            note = "",
            date = 0L,
            createdAt = 0L,
            source = ExpenseSource.MANUAL
        ),
        category = food
    )

    private fun createViewModel(expenses: Flow<List<ExpenseWithCategory>>): HomeViewModel {
        every { repository.observeExpensesBetween(any(), any()) } returns expenses
        return HomeViewModel(repository, soundEffects)
    }

    @Test
    fun noExpenses_showsEmpty_withZeroTotal_andCannotGoNext() = runTest {
        val viewModel = createViewModel(flowOf(emptyList()))

        viewModel.uiState.test {
            val state = awaitUntil { it.content !is HomeContent.Loading }
            assertEquals(HomeContent.Empty, state.content)
            assertEquals(0L, state.totalMinor)
            assertEquals(currentYearMonth(), state.month)
            assertFalse(state.canGoNext)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun withExpenses_showsSuccess_andSumsTotal() = runTest {
        val viewModel = createViewModel(flowOf(listOf(item(10_000, 1), item(5_050, 2))))

        viewModel.uiState.test {
            val state = awaitUntil { it.content !is HomeContent.Loading }
            assertTrue(state.content is HomeContent.Success)
            assertEquals(2, (state.content as HomeContent.Success).expenses.size)
            assertEquals(15_050L, state.totalMinor)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun repositoryError_showsErrorContent() = runTest {
        val viewModel = createViewModel(flow { throw RuntimeException("db broke") })

        viewModel.uiState.test {
            val state = awaitUntil { it.content !is HomeContent.Loading }
            assertEquals(HomeContent.Error, state.content)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun previousMonth_movesBack_andEnablesNext() = runTest {
        val viewModel = createViewModel(flowOf(emptyList()))

        viewModel.uiState.test {
            awaitUntil { it.content !is HomeContent.Loading }

            viewModel.onPreviousMonth()

            val state = awaitUntil { it.month == currentYearMonth().minusMonths(1) }
            assertTrue(state.canGoNext)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun nextMonth_onCurrentMonth_doesNothing() = runTest {
        val viewModel = createViewModel(flowOf(emptyList()))

        viewModel.uiState.test {
            awaitUntil { it.content !is HomeContent.Loading }

            viewModel.onNextMonth()

            assertEquals(currentYearMonth(), viewModel.uiState.value.month)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun previousThenNext_returnsToCurrentMonth() = runTest {
        val viewModel = createViewModel(flowOf(emptyList()))

        viewModel.uiState.test {
            awaitUntil { it.content !is HomeContent.Loading }

            viewModel.onPreviousMonth()
            awaitUntil { it.month == currentYearMonth().minusMonths(1) }
            viewModel.onNextMonth()

            val state = awaitUntil { it.month == currentYearMonth() }
            assertFalse(state.canGoNext)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun init_seedsDefaultCategories() {
        createViewModel(flowOf(emptyList()))

        coVerify(exactly = 1) { repository.ensureDefaultCategories() }
    }

    @Test
    fun deleteExpense_callsRepository_andPlaysDeleteSound() {
        coEvery { repository.deleteExpense(5L) } just Runs
        val viewModel = createViewModel(flowOf(emptyList()))

        viewModel.deleteExpense(5L)

        coVerify(exactly = 1) { repository.deleteExpense(5L) }
        io.mockk.verify(exactly = 1) { soundEffects.play(Sound.DELETED) }
    }
}