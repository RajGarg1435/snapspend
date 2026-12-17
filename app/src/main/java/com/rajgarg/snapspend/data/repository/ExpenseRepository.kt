package com.rajgarg.snapspend.data.repository

import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.CategoryDao
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseDao
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import kotlinx.coroutines.flow.Flow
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

    suspend fun seedCategoriesIfEmpty() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(defaultCategories)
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
        Category(name = "Other", colour = 0xFF90A4AE)
    )
}