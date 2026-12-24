package com.rajgarg.snapspend

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.ui.screens.AddEditScreen
import com.rajgarg.snapspend.ui.viewmodels.AddEditUiState
import com.rajgarg.snapspend.ui.viewmodels.AmountError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddEditScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val food = Category(id = 1, name = "Food", colour = 0xFF4CAF50)
    private val travel = Category(id = 2, name = "Travel", colour = 0xFF2196F3)

    private fun baseState() = AddEditUiState(
        categories = listOf(food, travel),
        selectedCategoryId = food.id
    )

    private fun showScreen(
        uiState: AddEditUiState = baseState(),
        onAmountChange: (String) -> Unit = {},
        onCategorySelected: (Long) -> Unit = {},
        onSaveClick: () -> Unit = {}
    ) {
        composeRule.setContent {
            MaterialTheme {
                AddEditScreen(
                    uiState = uiState,
                    onAmountChange = onAmountChange,
                    onCategorySelected = onCategorySelected,
                    onDateSelected = {},
                    onNoteChange = {},
                    onReceiptSelected = {},
                    onSaveClick = onSaveClick
                )
            }
        }
    }

    @Test
    fun newExpense_showsAddTitle() {
        showScreen()

        composeRule.onNodeWithText(context.getString(R.string.title_add_expense)).assertIsDisplayed()
    }

    @Test
    fun editMode_showsEditTitle() {
        showScreen(uiState = baseState().copy(isEdit = true))

        composeRule.onNodeWithText(context.getString(R.string.title_edit_expense)).assertIsDisplayed()
    }

    @Test
    fun loading_hidesTheForm() {
        showScreen(uiState = baseState().copy(isLoading = true))

        composeRule.onNodeWithText(context.getString(R.string.title_add_expense)).assertDoesNotExist()
    }

    @Test
    fun typingInAmountField_callsOnAmountChange() {
        var received = ""
        showScreen(onAmountChange = { received = it })

        composeRule
            .onNode(hasText(context.getString(R.string.label_amount)) and hasSetTextAction())
            .performTextInput("250")

        assertEquals("250", received)
    }

    @Test
    fun amountError_isShownToTheUser() {
        showScreen(uiState = baseState().copy(amountError = AmountError.Empty))

        composeRule.onNodeWithText(context.getString(R.string.error_amount_empty)).assertIsDisplayed()
    }

    @Test
    fun tappingCategoryChip_callsOnCategorySelected() {
        var selected = -1L
        showScreen(onCategorySelected = { selected = it })

        composeRule.onNodeWithText("Travel").performClick()

        assertEquals(travel.id, selected)
    }

    @Test
    fun clickingSave_callsOnSaveClick() {
        var clicks = 0
        showScreen(onSaveClick = { clicks++ })

        composeRule.onNodeWithText(context.getString(R.string.action_save)).performScrollTo().performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun saveButton_isDisabledWhileSaving() {
        showScreen(uiState = baseState().copy(isSaving = true))

        composeRule.onNodeWithText(context.getString(R.string.action_save)).performScrollTo().assertIsNotEnabled()
    }
}