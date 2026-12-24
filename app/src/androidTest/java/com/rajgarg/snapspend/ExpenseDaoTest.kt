package com.rajgarg.snapspend

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.CategoryDao
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseDao
import com.rajgarg.snapspend.data.db.ExpenseSource
import com.rajgarg.snapspend.data.db.SnapSpendDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpenseDaoTest {

    private lateinit var db: SnapSpendDatabase
    private lateinit var expenseDao: ExpenseDao
    private lateinit var categoryDao: CategoryDao

    private lateinit var food: Category
    private lateinit var travel: Category

    @Before
    fun setUp() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, SnapSpendDatabase::class.java).build()
        expenseDao = db.expenseDao()
        categoryDao = db.categoryDao()

        // An expense needs an existing category (foreign key), so create two first.
        categoryDao.insertAll(
            listOf(
                Category(name = "Food", colour = 1L),
                Category(name = "Travel", colour = 2L)
            )
        )
        val all = categoryDao.observeAll().first()
        food = all[0]
        travel = all[1]
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun expense(
        categoryId: Long = food.id,
        amountMinor: Long = 10_000L,
        date: Long = 1_000L,
        createdAt: Long = 1L,
        note: String = ""
    ) = Expense(
        amountMinor = amountMinor,
        categoryId = categoryId,
        note = note,
        date = date,
        createdAt = createdAt
    )

    @Test
    fun insert_returnsGeneratedId_andGetByIdReturnsSameData() = runTest {
        val original = expense(amountMinor = 25_050L, note = "Taxi", date = 1_000L, createdAt = 5_000L)
            .copy(source = ExpenseSource.SCAN)

        val id = expenseDao.insert(original)

        assertTrue(id > 0)
        assertEquals(original.copy(id = id), expenseDao.getById(id))
    }

    @Test
    fun getById_unknownId_returnsNull() = runTest {
        assertNull(expenseDao.getById(999L))
    }

    @Test
    fun update_changesStoredValues() = runTest {
        val id = expenseDao.insert(expense(amountMinor = 100L, note = "old"))

        expenseDao.update(expense(amountMinor = 900L, note = "new").copy(id = id))

        val stored = expenseDao.getById(id)
        assertEquals(900L, stored?.amountMinor)
        assertEquals("new", stored?.note)
    }

    @Test
    fun deleteById_removesOnlyThatExpense() = runTest {
        val keepId = expenseDao.insert(expense(amountMinor = 100L))
        val deleteId = expenseDao.insert(expense(amountMinor = 200L))

        expenseDao.deleteById(deleteId)

        assertNull(expenseDao.getById(deleteId))
        assertEquals(100L, expenseDao.getById(keepId)?.amountMinor)
    }

    @Test
    fun observeAll_includesTheCategory() = runTest {
        expenseDao.insert(expense(categoryId = travel.id))

        val item = expenseDao.observeAll().first().single()

        assertEquals("Travel", item.category.name)
    }

    @Test
    fun observeAll_sortsNewestDateFirst_thenNewestCreatedFirst() = runTest {
        val a = expenseDao.insert(expense(date = 100L, createdAt = 1L))
        val b = expenseDao.insert(expense(date = 200L, createdAt = 1L))
        val c = expenseDao.insert(expense(date = 200L, createdAt = 2L))

        val ids = expenseDao.observeAll().first().map { it.expense.id }

        assertEquals(listOf(c, b, a), ids)
    }

    @Test
    fun observeBetween_includesStart_excludesEnd() = runTest {
        expenseDao.insert(expense(date = 99L))   // before the range
        val atStart = expenseDao.insert(expense(date = 100L))
        val inside = expenseDao.insert(expense(date = 150L))
        expenseDao.insert(expense(date = 200L))  // end is exclusive

        val ids = expenseDao.observeBetween(100L, 200L).first().map { it.expense.id }

        assertEquals(listOf(inside, atStart), ids)
    }

    @Test
    fun insert_unknownCategory_failsWithForeignKeyError() = runTest {
        val result = runCatching { expenseDao.insert(expense(categoryId = 999L)) }

        assertTrue(result.exceptionOrNull() is SQLiteConstraintException)
    }

    @Test
    fun observeAll_emitsAgain_whenDataChanges() = runTest {
        expenseDao.observeAll().test {
            assertEquals(0, awaitItem().size)

            expenseDao.insert(expense())

            assertEquals(1, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }
}