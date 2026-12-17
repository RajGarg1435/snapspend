package com.rajgarg.snapspend.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<Category>)

    @Query("SELECT COUNT(*) FROM category")
    suspend fun count(): Int

    @Query("SELECT * FROM category ORDER BY id")
    fun observeAll(): Flow<List<Category>>
}

@Dao
interface ExpenseDao {
    @Transaction
    @Query("SELECT * FROM expense ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExpenseWithCategory>>

    @Transaction
    @Query(
        "SELECT * FROM expense WHERE date >= :startMillis AND date < :endMillis " +
                "ORDER BY date DESC, createdAt DESC"
    )
    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<ExpenseWithCategory>>

    @Query("SELECT * FROM expense WHERE id = :id")
    suspend fun getById(id: Long): Expense?

    @Insert
    suspend fun insert(expense: Expense): Long

    @Update
    suspend fun update(expense: Expense)

    @Query("DELETE FROM expense WHERE id = :id")
    suspend fun deleteById(id: Long)
}