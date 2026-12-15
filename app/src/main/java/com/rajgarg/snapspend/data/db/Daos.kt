package com.rajgarg.snapspend.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<Category>)

    @Query("SELECT COUNT(*) FROM category")
    suspend fun count(): Int

    @Query("SELECT * FROM category ORDER BY id LIMIT 1")
    suspend fun getFirst(): Category?
}

@Dao
interface ExpenseDao {
    @Transaction
    @Query("SELECT * FROM expense ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExpenseWithCategory>>

    @Insert
    suspend fun insert(expense: Expense): Long

    @Query("DELETE FROM expense WHERE id = :id")
    suspend fun deleteById(id: Long)
}