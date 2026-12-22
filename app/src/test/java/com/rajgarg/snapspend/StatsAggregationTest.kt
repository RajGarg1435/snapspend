package com.rajgarg.snapspend

import com.rajgarg.snapspend.data.db.Category
import com.rajgarg.snapspend.data.db.Expense
import com.rajgarg.snapspend.data.db.ExpenseSource
import com.rajgarg.snapspend.data.db.ExpenseWithCategory
import com.rajgarg.snapspend.ui.components.currentYearMonth
import com.rajgarg.snapspend.ui.viewmodels.StatsContent
import com.rajgarg.snapspend.ui.viewmodels.aggregateStats
import com.rajgarg.snapspend.ui.viewmodels.monthsEndingNow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class StatsAggregationTest {

    private val food = Category(id = 1, name = "Food", colour = 0xFF4CAF50)
    private val travel = Category(id = 2, name = "Travel", colour = 0xFF2196F3)

    private val oct = YearMonth.of(2026, 10)
    private val nov = YearMonth.of(2026, 11)
    private val dec = YearMonth.of(2026, 12)
    private val threeMonths = listOf(oct, nov, dec)

    private fun utcMillis(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun expense(category: Category, amountMinor: Long, year: Int, month: Int, day: Int) =
        ExpenseWithCategory(
            expense = Expense(
                id = 0,
                amountMinor = amountMinor,
                currency = "INR",
                categoryId = category.id,
                note = "",
                date = utcMillis(year, month, day),
                createdAt = 0,
                source = ExpenseSource.MANUAL
            ),
            category = category
        )

    // ---- aggregateStats ----

    @Test
    fun noExpenses_returnsEmpty() {
        assertEquals(StatsContent.Empty, aggregateStats(emptyList(), threeMonths))
    }

    @Test
    fun totals_areSummedPerMonth_andMissingMonthIsZero() {
        val expenses = listOf(
            expense(food, 10_000, 2026, 10, 5),
            expense(food, 5_000, 2026, 10, 20),
            expense(travel, 20_000, 2026, 12, 1)
        )

        val result = aggregateStats(expenses, threeMonths) as StatsContent.Success

        assertEquals(listOf(oct, nov, dec), result.months.map { it.month })
        assertEquals(listOf(15_000L, 0L, 20_000L), result.months.map { it.totalMinor })
        assertEquals(35_000L, result.periodTotalMinor)
    }

    @Test
    fun average_isPeriodTotalDividedByNumberOfMonths() {
        val expenses = listOf(
            expense(food, 30_000, 2026, 10, 5),
            expense(food, 30_000, 2026, 11, 5),
            expense(food, 30_000, 2026, 12, 5)
        )

        val result = aggregateStats(expenses, threeMonths) as StatsContent.Success

        assertEquals(90_000L, result.periodTotalMinor)
        assertEquals(30_000L, result.averagePerMonthMinor)
    }

    @Test
    fun categories_areSortedByTotalDescending_withCorrectShare() {
        val expenses = listOf(
            expense(travel, 40_000, 2026, 11, 3),
            expense(food, 30_000, 2026, 11, 4),
            expense(food, 30_000, 2026, 12, 4)
        )

        val result = aggregateStats(expenses, threeMonths) as StatsContent.Success

        assertEquals(listOf("Food", "Travel"), result.categories.map { it.name })
        assertEquals(60_000L, result.categories[0].totalMinor)
        assertEquals(0.6f, result.categories[0].share, 0.0001f)
        assertEquals(0.4f, result.categories[1].share, 0.0001f)
    }

    @Test
    fun categoryShares_addUpToOne() {
        val expenses = listOf(
            expense(food, 33_333, 2026, 12, 1),
            expense(travel, 66_667, 2026, 12, 2)
        )

        val result = aggregateStats(expenses, threeMonths) as StatsContent.Success

        assertEquals(1f, result.categories.sumOf { it.share.toDouble() }.toFloat(), 0.001f)
    }

    @Test
    fun singleMonthRange_averageEqualsTotal() {
        val expenses = listOf(expense(food, 12_345, 2026, 12, 9))

        val result = aggregateStats(expenses, listOf(dec)) as StatsContent.Success

        assertEquals(12_345L, result.averagePerMonthMinor)
    }

    // ---- monthsEndingNow ----

    @Test
    fun monthsEndingNow_hasRequestedCount_andEndsThisMonth() {
        val months = monthsEndingNow(6)

        assertEquals(6, months.size)
        assertEquals(currentYearMonth(), months.last())
    }

    @Test
    fun monthsEndingNow_isOldestFirst_andConsecutive() {
        val months = monthsEndingNow(12)

        for (i in 1 until months.size) {
            assertEquals(months[i - 1].plusMonths(1), months[i])
        }
        assertTrue(months.first() < months.last())
    }

    @Test
    fun monthsEndingNow_one_isJustThisMonth() {
        assertEquals(listOf(currentYearMonth()), monthsEndingNow(1))
    }
}