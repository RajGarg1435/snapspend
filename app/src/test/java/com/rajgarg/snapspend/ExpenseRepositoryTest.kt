package com.rajgarg.snapspend

import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.CategoryDao
import com.rajgarg.snapspend.data.db.ExpenseDao
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseRepositoryTest {

    private val expenseDao = mockk<ExpenseDao>(relaxed = true)
    private val categoryDao = mockk<CategoryDao>(relaxed = true)
    private val repository = ExpenseRepository(expenseDao, categoryDao)

    private val oldDefaults = listOf(
        "Food", "Travel", "Shopping", "Bills", "Health",
        "Entertainment", "Lent to friend", "Other"
    )

    private fun categories(names: List<String>) =
        names.mapIndexed { index, name -> Category(id = index + 1L, name = name, colour = 0L) }

    @Test
    fun emptyDatabase_insertsAllDefaults_includingStationery() = runTest {
        every { categoryDao.observeAll() } returns flowOf(emptyList())
        val inserted = slot<List<Category>>()

        repository.ensureDefaultCategories()

        coVerify(exactly = 1) { categoryDao.insertAll(capture(inserted)) }
        assertEquals(9, inserted.captured.size)
        assertTrue(inserted.captured.any { it.name == "Stationery" })
    }

    @Test
    fun olderInstall_getsOnlyTheMissingCategory() = runTest {
        every { categoryDao.observeAll() } returns flowOf(categories(oldDefaults))
        val inserted = slot<List<Category>>()

        repository.ensureDefaultCategories()

        coVerify(exactly = 1) { categoryDao.insertAll(capture(inserted)) }
        assertEquals(listOf("Stationery"), inserted.captured.map { it.name })
    }

    @Test
    fun allDefaultsPresent_insertsNothing() = runTest {
        every { categoryDao.observeAll() } returns flowOf(categories(oldDefaults + "Stationery"))

        repository.ensureDefaultCategories()

        coVerify(exactly = 0) { categoryDao.insertAll(any()) }
    }
}