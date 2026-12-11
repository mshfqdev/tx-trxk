package com.antigravity.budget.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import com.antigravity.budget.domain.CategorySummary
import com.antigravity.budget.domain.InsightsSummary
import com.antigravity.budget.model.BudgetSettings
import com.antigravity.budget.model.ItemFilter
import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.Receipt
import com.antigravity.budget.model.SpendCategory
import com.antigravity.budget.model.SpendGroup
import com.antigravity.budget.model.ThemeMode
import com.antigravity.budget.model.TimeRangeFilter
import com.antigravity.budget.ui.BudgetUiState
import com.antigravity.budget.ui.components.AntigravityBarChart
import com.antigravity.budget.ui.components.BentoCard
import com.antigravity.budget.ui.components.CategoryBadge
import com.antigravity.budget.ui.components.ChartBarEntry
import com.antigravity.budget.ui.components.MonthSwitcherBar
import com.antigravity.budget.ui.components.formatCurrency
import com.antigravity.budget.ui.components.formatShortDate
import com.antigravity.budget.ui.theme.AntigravityBudgetTheme
import com.antigravity.budget.ui.theme.AntigravityColors
import com.antigravity.budget.ui.theme.AntigravityTheme
import com.antigravity.budget.ui.theme.LocalAntigravityColors
import androidx.compose.runtime.CompositionLocalProvider
import java.time.YearMonth

@Composable
fun InsightsScreen(
    state: BudgetUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit = {},
    onSelectTimeRange: (TimeRangeFilter) -> Unit,
    onSelectItemFilter: (ItemFilter) -> Unit,
    onReceiptClick: (Receipt) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AntigravityTheme.colors
    val currency = state.settings.currencySymbol
    val insights = state.insights
    var inspectedCategory by remember { mutableStateOf<SpendCategory?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                MonthSwitcherBar(
                    selectedMonth = state.selectedMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onSelectMonth = onSelectMonth
                )
            }
        }

        // Time Range Filters: Today, This Week, This Month, This Year
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TimeRangeFilter.entries.forEach { range ->
                    FilterChipPill(
                        label = range.label,
                        selected = state.selectedTimeRange == range,
                        onClick = { onSelectTimeRange(range) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hierarchical Item Filter Dropdown: All / Eating Out / Groceries -> Subcategories
        item {
            ItemFilterDropdown(
                selectedFilter = state.selectedItemFilter,
                onSelectFilter = onSelectItemFilter
            )
        }

        // Summary + Bar Chart Card
        item {
            BentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${state.selectedTimeRange.label.uppercase()} · ${state.selectedItemFilter.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatCurrency(insights.totalCents, currency),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                    }
                    Text(
                        text = "${insights.itemCount} items",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }

                val chartEntries = insights.categoryBreakdown.take(6).map {
                    ChartBarEntry(it.category.shortName, it.totalCents, Color(it.category.colorHex))
                }
                if (chartEntries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AntigravityBarChart(entries = chartEntries)
                }
            }
        }

        // Detailed Breakdown
        if (insights.categoryBreakdown.isEmpty()) {
            item { EmptyFilterCard() }
        } else if (state.selectedItemFilter is ItemFilter.SubCategory || state.selectedItemFilter is ItemFilter.EatingOut) {
            items(insights.matchingItems, key = { "${it.first.id}_${it.second.id}_${it.second.name}" }) { (receipt, item) ->
                BentoCard(onClick = { onReceiptClick(receipt) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${receipt.merchantName} · ${formatShortDate(receipt.purchasedAtEpochMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatCurrency(item.amountCents, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        } else {
            items(insights.categoryBreakdown, key = { it.category.name }) { cat ->
                BentoCard(onClick = { inspectedCategory = cat.category }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            CategoryBadge(category = cat.category)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${cat.itemCount} items · ${(cat.shareRatio * 100).toInt()}% of spend",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = formatCurrency(cat.totalCents, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }

    val activePopupCategory = inspectedCategory
    if (activePopupCategory != null) {
        val categoryItems = insights.matchingItems.filter { it.second.category == activePopupCategory }
        CategoryItemsPopupDialog(
            category = activePopupCategory,
            items = categoryItems,
            currencySymbol = currency,
            onDismiss = { inspectedCategory = null }
        )
    }
}

private enum class CategoryItemSort(val label: String) {
    RECENT("Recent"),
    COST_ASC("Cost ↑"),
    COST_DESC("Cost ↓")
}

@Composable
private fun CategoryItemsPopupDialog(
    category: SpendCategory,
    items: List<Pair<Receipt, LineItem>>,
    currencySymbol: String,
    onDismiss: () -> Unit
) {
    val colors = AntigravityTheme.colors
    var sortMode by remember { mutableStateOf(CategoryItemSort.RECENT) }

    val sortedItems = remember(items, sortMode) {
        when (sortMode) {
            CategoryItemSort.RECENT -> items.sortedByDescending { it.first.purchasedAtEpochMs }
            CategoryItemSort.COST_ASC -> items.sortedBy { it.second.amountCents }
            CategoryItemSort.COST_DESC -> items.sortedByDescending { it.second.amountCents }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = category)
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Sort pills: Recent, Cost ↑, Cost ↓
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoryItemSort.entries.forEach { mode ->
                        FilterChipPill(
                            label = mode.label,
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = colors.border)

                if (sortedItems.isEmpty()) {
                    Text(
                        text = "No items in this category",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sortedItems, key = { "${it.first.id}_${it.second.id}_${it.second.name}" }) { (receipt, item) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${receipt.merchantName} · ${formatShortDate(receipt.purchasedAtEpochMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatCurrency(item.amountCents, currencySymbol),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun ItemFilterDropdown(
    selectedFilter: ItemFilter,
    onSelectFilter: (ItemFilter) -> Unit
) {
    val colors = AntigravityTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val grocerySubCategories = SpendCategory.entries.filter { it.group == SpendGroup.GROCERIES }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Filter: ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = selectedFilter.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Select item filter",
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surfaceElevated
        ) {
            DropdownMenuItem(
                text = { Text("All Items", color = colors.textPrimary) },
                onClick = {
                    onSelectFilter(ItemFilter.All)
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("Eating Out", color = colors.textPrimary) },
                onClick = {
                    onSelectFilter(ItemFilter.EatingOut)
                    expanded = false
                }
            )
            HorizontalDivider(color = colors.border)
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Groceries (All)",
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                },
                onClick = {
                    onSelectFilter(ItemFilter.AllGroceries)
                    expanded = false
                }
            )
            grocerySubCategories.forEach { cat ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = cat.displayName,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    },
                    onClick = {
                        onSelectFilter(ItemFilter.SubCategory(cat))
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AntigravityTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.accentSoft else colors.surface)
            .border(
                width = 1.dp,
                color = if (selected) colors.accent else colors.border,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.accent else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyFilterCard() {
    val colors = AntigravityTheme.colors
    BentoCard {
        Text(
            text = "No matching items for this filter",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Try switching the time range, item filter, or scan a new receipt.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun InsightsScreenPreview() {
    val sampleState = BudgetUiState(
        selectedMonth = YearMonth.of(2026, 12),
        selectedTimeRange = TimeRangeFilter.THIS_MONTH,
        selectedItemFilter = ItemFilter.All,
        settings = BudgetSettings(currencySymbol = "RM", themeMode = ThemeMode.DARK),
        insights = InsightsSummary(
            totalCents = 20210L,
            itemCount = 20,
            receiptCount = 6,
            categoryBreakdown = listOf(
                CategorySummary(SpendCategory.EATING_OUT, 6940L, 6, 0.34f),
                CategorySummary(SpendCategory.FRESH_GROCERIES, 5680L, 3, 0.28f),
                CategorySummary(SpendCategory.DRY_PANTRY, 3380L, 3, 0.17f),
                CategorySummary(SpendCategory.FRUITS, 1800L, 3, 0.09f),
                CategorySummary(SpendCategory.VEGETABLES, 1250L, 3, 0.06f),
                CategorySummary(SpendCategory.BEVERAGES, 1160L, 2, 0.06f)
            )
        )
    )
    AntigravityBudgetTheme(themeMode = ThemeMode.DARK) {
        InsightsScreen(
            state = sampleState,
            onPreviousMonth = {},
            onNextMonth = {},
            onSelectMonth = {},
            onSelectTimeRange = {},
            onSelectItemFilter = {},
            onReceiptClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun InsightsObsidianLilacPreview() {
    val obsidianLilac = AntigravityColors(
        canvas = Color(0xFF020204),
        surface = Color(0xFF0C0A12),
        surfaceElevated = Color(0xFF171422),
        border = Color(0xFF262138),
        textPrimary = Color(0xFFF6F4FC),
        textSecondary = Color(0xFF9C94B5),
        accent = Color(0xFFB994FF),
        accentSoft = Color(0x26B994FF),
        positive = Color(0xFF4ADE80),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
        groceryAccent = Color(0xFF4ADE80),
        eatingOutAccent = Color(0xFFB994FF),
        isDark = true
    )
    val sampleState = BudgetUiState(
        selectedMonth = YearMonth.of(2026, 12),
        selectedTimeRange = TimeRangeFilter.THIS_MONTH,
        selectedItemFilter = ItemFilter.All,
        settings = BudgetSettings(currencySymbol = "RM", themeMode = ThemeMode.DARK),
        insights = InsightsSummary(
            totalCents = 20210L,
            itemCount = 20,
            receiptCount = 6,
            categoryBreakdown = listOf(
                CategorySummary(SpendCategory.EATING_OUT, 6940L, 6, 0.34f),
                CategorySummary(SpendCategory.FRESH_GROCERIES, 5680L, 3, 0.28f),
                CategorySummary(SpendCategory.DRY_PANTRY, 3380L, 3, 0.17f),
                CategorySummary(SpendCategory.FRUITS, 1800L, 3, 0.09f),
                CategorySummary(SpendCategory.VEGETABLES, 1250L, 3, 0.06f),
                CategorySummary(SpendCategory.BEVERAGES, 1160L, 2, 0.06f)
            )
        )
    )
    AntigravityBudgetTheme(themeMode = ThemeMode.DARK) {
        CompositionLocalProvider(LocalAntigravityColors provides obsidianLilac) {
            InsightsScreen(
                state = sampleState,
                onPreviousMonth = {},
                onNextMonth = {},
                onSelectMonth = {},
                onSelectTimeRange = {},
                onSelectItemFilter = {},
                onReceiptClick = {}
            )
        }
    }
}
