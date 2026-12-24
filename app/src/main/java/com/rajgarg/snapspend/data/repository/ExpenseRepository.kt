package com.rajgarg.snapspend.data.repository

import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.CategoryDao
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseDao
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ExpenseRepository @Inject constructor(
    private val expenseDao: ExpenseDao,
    private val categoryDao: CategoryDao
) {
    fun observeExpenses(): Flow<List<ExpenseWithCategory>> = expenseDao.observeAll()

    /** Expenses with startMillis <= date < endMillis (one month, for example). */
    fun observeExpensesBetween(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<ExpenseWithCategory>> = expenseDao.observeBetween(startMillis, endMillis)

    fun observeCategories(): Flow<List<Category>> = categoryDao.observeAll()

    suspend fun getExpense(id: Long): Expense? = expenseDao.getById(id)

    suspend fun saveExpense(expense: Expense) {
        if (expense.id == 0L) {
            expenseDao.insert(expense)
        } else {
            expenseDao.update(expense)
        }
    }

    suspend fun deleteExpense(id: Long) = expenseDao.deleteById(id)

    /**
     * Adds every default category that is not in the database yet (matched by name).
     * Works for a fresh install and for an older install that is missing a newly added category.
     */
    suspend fun ensureDefaultCategories() {
        val existingNames = categoryDao.observeAll().first().map { it.name }.toSet()
        val missing = defaultCategories.filter { it.name !in existingNames }
        if (missing.isNotEmpty()) {
            categoryDao.insertAll(missing)
        }
    }

    private val defaultCategories = listOf(
        Category(name = "Food", colour = 0xFFE57373),
        Category(name = "Travel", colour = 0xFF64B5F6),
        Category(name = "Shopping", colour = 0xFFBA68C8),
        Category(name = "Bills", colour = 0xFFFFB74D),
        Category(name = "Health", colour = 0xFF81C784),
        Category(name = "Entertainment", colour = 0xFF4DD0E1),
        Category(name = "Lent to friend", colour = 0xFFA1887F),
        Category(name = "Stationery", colour = 0xFFF06292),
        Category(name = "Other", colour = 0xFF90A4AE)
    )
}