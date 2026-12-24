package com.rajgarg.snapspend

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.CategoryDao
import com.rajgarg.snapspend.data.db.SnapSpendDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryDaoTest {

    private lateinit var db: SnapSpendDatabase
    private lateinit var dao: CategoryDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // In-memory: a real SQLite database that lives only in RAM and vanishes after the test.
        db = Room.inMemoryDatabaseBuilder(context, SnapSpendDatabase::class.java).build()
        dao = db.categoryDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun emptyDatabase_countIsZero() = runTest {
        assertEquals(0, dao.count())
    }

    @Test
    fun insertAll_keepsInsertOrder_andAssignsIncreasingIds() = runTest {
        dao.insertAll(
            listOf(
                Category(name = "Food", colour = 1L),
                Category(name = "Travel", colour = 2L),
                Category(name = "Other", colour = 3L)
            )
        )

        val categories = dao.observeAll().first()

        assertEquals(3, dao.count())
        assertEquals(listOf("Food", "Travel", "Other"), categories.map { it.name })
        assertTrue(categories[0].id < categories[1].id && categories[1].id < categories[2].id)
    }
}