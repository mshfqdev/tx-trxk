package com.antigravity.budget.domain

import com.antigravity.budget.model.ItemFilter
import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.Receipt
import com.antigravity.budget.model.SpendCategory
import com.antigravity.budget.model.SpendGroup
import com.antigravity.budget.model.TimeRangeFilter
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class CategorySummary(
    val category: SpendCategory,
    val totalCents: Long,
    val itemCount: Int,
    val shareRatio: Float
)

data class DaySummary(
    val date: LocalDate,
    val label: String,
    val totalCents: Long,
    val receiptCount: Int
)

data class WeekSummary(
    val weekIndex: Int,
    val label: String,
    val dateRangeLabel: String,
    val totalCents: Long,
    val receiptCount: Int
)

data class ReceiptSummary(
    val receipt: Receipt,
    val filteredTotalCents: Long,
    val filteredItemCount: Int,
    val categories: List<SpendCategory>
)

data class MonthSummary(
    val yearMonth: YearMonth,
    val label: String,
    val groceriesCents: Long,
    val eatingOutCents: Long,
    val totalCents: Long
)

data class MerchantSummary(
    val merchantName: String,
    val totalCents: Long,
    val receiptCount: Int
)

data class MonthOverviewStats(
    val totalCents: Long,
    val groceriesCents: Long,
    val eatingOutCents: Long,
    val receiptCount: Int,
    val dailyAverageCents: Long,
    val topCategory: CategorySummary?,
    val categoryBreakdown: List<CategorySummary>,
    val topMerchants: List<MerchantSummary> = emptyList()
)

data class InsightsSummary(
    val totalCents: Long = 0L,
    val itemCount: Int = 0,
    val receiptCount: Int = 0,
    val categoryBreakdown: List<CategorySummary> = emptyList(),
    val matchingItems: List<Pair<Receipt, LineItem>> = emptyList()
)

object SpendingAggregator {

    private val dayLabelFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val monthLabelFormatter = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH)

    fun filterReceiptsByMonth(
        receipts: List<Receipt>,
        month: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<Receipt> {
        return receipts.filter { receipt ->
            val date = Instant.ofEpochMilli(receipt.purchasedAtEpochMs).atZone(zoneId).toLocalDate()
            YearMonth.from(date) == month
        }
    }

    fun summarizeInsights(
        receipts: List<Receipt>,
        timeRange: TimeRangeFilter,
        itemFilter: ItemFilter,
        anchorMonth: YearMonth,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): InsightsSummary {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

        val filteredReceipts = receipts.filter { receipt ->
            val date = Instant.ofEpochMilli(receipt.purchasedAtEpochMs).atZone(zoneId).toLocalDate()
            when (timeRange) {
                TimeRangeFilter.TODAY -> date == today
                TimeRangeFilter.THIS_WEEK -> !date.isBefore(weekStart) && !date.isAfter(weekEnd)
                TimeRangeFilter.THIS_MONTH -> YearMonth.from(date) == anchorMonth
                TimeRangeFilter.THIS_YEAR -> date.year == anchorMonth.year
            }
        }

        val pairs = filteredReceipts.flatMap { receipt ->
            receipt.items
                .filter { matchesItemFilter(it, itemFilter) }
                .map { item -> receipt to item }
        }

        val totalCents = pairs.sumOf { it.second.amountCents }
        val grandTotal = totalCents.coerceAtLeast(1L)

        val categoryBreakdown = pairs
            .groupBy { it.second.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.second.amountCents }
                CategorySummary(
                    category = cat,
                    totalCents = sum,
                    itemCount = list.size,
                    shareRatio = sum.toFloat() / grandTotal.toFloat()
                )
            }
            .sortedByDescending { it.totalCents }

        val matchingReceiptCount = pairs.map { it.first.id }.distinct().size

        return InsightsSummary(
            totalCents = totalCents,
            itemCount = pairs.size,
            receiptCount = matchingReceiptCount,
            categoryBreakdown = categoryBreakdown,
            matchingItems = pairs.sortedByDescending { it.first.purchasedAtEpochMs }
        )
    }

    private fun matchesItemFilter(item: LineItem, filter: ItemFilter): Boolean {
        return when (filter) {
            ItemFilter.All -> true
            ItemFilter.EatingOut -> item.category == SpendCategory.EATING_OUT
            ItemFilter.AllGroceries -> item.category.group == SpendGroup.GROCERIES
            is ItemFilter.SubCategory -> item.category == filter.category
        }
    }

    fun computeMonthOverview(
        receipts: List<Receipt>,
        month: YearMonth,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthOverviewStats {
        val monthReceipts = filterReceiptsByMonth(receipts, month, zoneId)
        val allItems = monthReceipts.flatMap { it.items }

        val totalCents = allItems.sumOf { it.amountCents }
        val groceriesCents = allItems
            .filter { it.category.group == SpendGroup.GROCERIES }
            .sumOf { it.amountCents }
        val eatingOutCents = allItems
            .filter { it.category.group == SpendGroup.EATING_OUT }
            .sumOf { it.amountCents }

        val activeDays = when {
            month == YearMonth.from(today) -> today.dayOfMonth.coerceAtLeast(1)
            else -> month.lengthOfMonth()
        }
        val dailyAverageCents = if (totalCents == 0L) 0L else totalCents / activeDays
        val categories = summarizeByCategory(receipts, month, SpendGroup.ALL, zoneId)
        val topMerchants = monthReceipts
            .groupBy { it.merchantName.trim().ifBlank { "Receipt" } }
            .map { (merchant, list) ->
                MerchantSummary(
                    merchantName = merchant,
                    totalCents = list.sumOf { it.totalCents },
                    receiptCount = list.size
                )
            }
            .sortedByDescending { it.totalCents }
            .take(3)

        return MonthOverviewStats(
            totalCents = totalCents,
            groceriesCents = groceriesCents,
            eatingOutCents = eatingOutCents,
            receiptCount = monthReceipts.size,
            dailyAverageCents = dailyAverageCents,
            topCategory = categories.firstOrNull(),
            categoryBreakdown = categories,
            topMerchants = topMerchants
        )
    }

    fun summarizeByCategory(
        receipts: List<Receipt>,
        month: YearMonth,
        group: SpendGroup = SpendGroup.ALL,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<CategorySummary> {
        val items = filterItems(receipts, month, group, zoneId)
        val grandTotal = items.sumOf { it.amountCents }.coerceAtLeast(1L)

        return items
            .groupBy { it.category }
            .map { (category, catItems) ->
                val sum = catItems.sumOf { it.amountCents }
                CategorySummary(
                    category = category,
                    totalCents = sum,
                    itemCount = catItems.size,
                    shareRatio = sum.toFloat() / grandTotal.toFloat()
                )
            }
            .sortedByDescending { it.totalCents }
    }

    fun summarizeByDay(
        receipts: List<Receipt>,
        month: YearMonth,
        group: SpendGroup = SpendGroup.ALL,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DaySummary> {
        val monthReceipts = filterReceiptsByMonth(receipts, month, zoneId)
        val byDate = monthReceipts.groupBy {
            Instant.ofEpochMilli(it.purchasedAtEpochMs).atZone(zoneId).toLocalDate()
        }

        return byDate.entries
            .mapNotNull { (date, dayReceipts) ->
                val filteredTotal = dayReceipts.sumOf { receipt ->
                    receipt.items.filter { matchesGroup(it, group) }.sumOf { it.amountCents }
                }
                if (filteredTotal <= 0L) return@mapNotNull null
                DaySummary(
                    date = date,
                    label = date.format(dayLabelFormatter),
                    totalCents = filteredTotal,
                    receiptCount = dayReceipts.count { r ->
                        r.items.any { matchesGroup(it, group) }
                    }
                )
            }
            .sortedByDescending { it.date }
    }

    fun summarizeByWeek(
        receipts: List<Receipt>,
        month: YearMonth,
        group: SpendGroup = SpendGroup.ALL,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<WeekSummary> {
        val monthReceipts = filterReceiptsByMonth(receipts, month, zoneId)
        val maxDay = month.lengthOfMonth()

        val weekBuckets = listOf(
            1 to 1..7,
            2 to 8..14,
            3 to 15..21,
            4 to 22..28,
            5 to 29..maxDay
        ).filter { (_, range) -> range.first <= maxDay }

        return weekBuckets.map { (weekIndex, dayRange) ->
            val matchingReceipts = monthReceipts.filter { receipt ->
                val day = Instant.ofEpochMilli(receipt.purchasedAtEpochMs).atZone(zoneId).dayOfMonth
                day in dayRange
            }
            val total = matchingReceipts.sumOf { receipt ->
                receipt.items.filter { matchesGroup(it, group) }.sumOf { it.amountCents }
            }
            val count = matchingReceipts.count { r -> r.items.any { matchesGroup(it, group) } }
            val shortMonth = month.month.name.take(3).lowercase().replaceFirstChar { it.uppercaseChar() }
            WeekSummary(
                weekIndex = weekIndex,
                label = "Week $weekIndex",
                dateRangeLabel = "$shortMonth ${dayRange.first}–${dayRange.last}",
                totalCents = total,
                receiptCount = count
            )
        }
    }

    fun summarizeByReceipt(
        receipts: List<Receipt>,
        month: YearMonth,
        group: SpendGroup = SpendGroup.ALL,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ReceiptSummary> {
        return filterReceiptsByMonth(receipts, month, zoneId)
            .mapNotNull { receipt ->
                val filteredItems = receipt.items.filter { matchesGroup(it, group) }
                if (filteredItems.isEmpty()) return@mapNotNull null
                ReceiptSummary(
                    receipt = receipt,
                    filteredTotalCents = filteredItems.sumOf { it.amountCents },
                    filteredItemCount = filteredItems.size,
                    categories = filteredItems.map { it.category }.distinct()
                )
            }
            .sortedByDescending { it.receipt.purchasedAtEpochMs }
    }

    fun summarizeByMonth(
        receipts: List<Receipt>,
        anchorMonth: YearMonth,
        monthsBack: Int = 6,
        group: SpendGroup = SpendGroup.ALL,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MonthSummary> {
        return (0 until monthsBack).map { offset ->
            val targetMonth = anchorMonth.minusMonths((monthsBack - 1 - offset).toLong())
            val monthReceipts = filterReceiptsByMonth(receipts, targetMonth, zoneId)
            val items = monthReceipts.flatMap { it.items }

            val groceries = if (group == SpendGroup.EATING_OUT) 0L else {
                items.filter { it.category.group == SpendGroup.GROCERIES }.sumOf { it.amountCents }
            }
            val eatingOut = if (group == SpendGroup.GROCERIES) 0L else {
                items.filter { it.category.group == SpendGroup.EATING_OUT }.sumOf { it.amountCents }
            }
            MonthSummary(
                yearMonth = targetMonth,
                label = targetMonth.format(monthLabelFormatter),
                groceriesCents = groceries,
                eatingOutCents = eatingOut,
                totalCents = groceries + eatingOut
            )
        }
    }

    private fun filterItems(
        receipts: List<Receipt>,
        month: YearMonth,
        group: SpendGroup,
        zoneId: ZoneId
    ): List<LineItem> {
        return filterReceiptsByMonth(receipts, month, zoneId)
            .flatMap { it.items }
            .filter { matchesGroup(it, group) }
    }

    private fun matchesGroup(item: LineItem, group: SpendGroup): Boolean {
        return when (group) {
            SpendGroup.ALL -> true
            SpendGroup.GROCERIES -> item.category.group == SpendGroup.GROCERIES
            SpendGroup.EATING_OUT -> item.category.group == SpendGroup.EATING_OUT
        }
    }
}
