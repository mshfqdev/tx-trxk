package com.antigravity.budget.domain

import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.Receipt
import com.antigravity.budget.model.SpendCategory
import com.antigravity.budget.model.SpendGroup
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class SpendingAggregatorTest {

    private val zone = ZoneId.of("UTC")
    private val nov2026 = YearMonth.of(2026, 11)

    private fun epoch(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    }

    private val sampleReceipts = listOf(
        Receipt(
            id = 1,
            merchantName = "FreshMart",
            purchasedAtEpochMs = epoch(2026, 11, 2),
            items = listOf(
                LineItem(name = "Salmon", category = SpendCategory.FRESH_GROCERIES, amountCents = 2000),
                LineItem(name = "Spinach", category = SpendCategory.VEGETABLES, amountCents = 500)
            )
        ),
        Receipt(
            id = 2,
            merchantName = "Bistro",
            purchasedAtEpochMs = epoch(2026, 11, 10),
            items = listOf(
                LineItem(name = "Ramen", category = SpendCategory.EATING_OUT, amountCents = 1500)
            )
        ),
        Receipt(
            id = 3,
            merchantName = "October Store",
            purchasedAtEpochMs = epoch(2026, 10, 15),
            items = listOf(
                LineItem(name = "Rice", category = SpendCategory.DRY_PANTRY, amountCents = 1200)
            )
        )
    )

    @Test
    fun computesAllFiveSummaryFiltersAccurately() {
        val byCategory = SpendingAggregator.summarizeByCategory(sampleReceipts, nov2026, SpendGroup.ALL, zone)
        assertEquals(3, byCategory.size)
        assertEquals(SpendCategory.FRESH_GROCERIES, byCategory[0].category)
        assertEquals(2000L, byCategory[0].totalCents)

        val byDay = SpendingAggregator.summarizeByDay(sampleReceipts, nov2026, SpendGroup.ALL, zone)
        assertEquals(2, byDay.size)

        val byWeek = SpendingAggregator.summarizeByWeek(sampleReceipts, nov2026, SpendGroup.ALL, zone)
        assertEquals(2500L, byWeek[0].totalCents) // Week 1: Nov 2
        assertEquals(1500L, byWeek[1].totalCents) // Week 2: Nov 10

        val byReceipt = SpendingAggregator.summarizeByReceipt(sampleReceipts, nov2026, SpendGroup.GROCERIES, zone)
        assertEquals(1, byReceipt.size)
        assertEquals(2500L, byReceipt[0].filteredTotalCents)

        val byMonth = SpendingAggregator.summarizeByMonth(sampleReceipts, nov2026, 2, SpendGroup.ALL, zone)
        assertEquals(2, byMonth.size)
        assertEquals(1200L, byMonth[0].totalCents) // Oct 2026
        assertEquals(4000L, byMonth[1].totalCents) // Nov 2026
    }
}
