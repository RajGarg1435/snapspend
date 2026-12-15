package com.rajgarg.snapspend.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Category::class, Expense::class],
    version = 1,
    exportSchema = true
)
abstract class SnapSpendDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
}