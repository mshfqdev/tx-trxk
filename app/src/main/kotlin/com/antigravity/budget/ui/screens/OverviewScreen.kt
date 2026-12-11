package com.antigravity.budget.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.antigravity.budget.domain.CategorySummary
import com.antigravity.budget.domain.MerchantSummary
import com.antigravity.budget.domain.MonthOverviewStats
import com.antigravity.budget.model.BudgetSettings
import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.Receipt
import com.antigravity.budget.model.SpendCategory
import com.antigravity.budget.model.ThemeMode
import com.antigravity.budget.ui.BudgetUiState
import com.antigravity.budget.ui.components.BentoCard
import com.antigravity.budget.ui.components.CategoryBadge
import com.antigravity.budget.ui.components.MonthSwitcherBar
import com.antigravity.budget.ui.components.formatCurrency
import com.antigravity.budget.ui.components.formatShortDate
import com.antigravity.budget.ui.theme.AntigravityBudgetTheme
import com.antigravity.budget.ui.theme.AntigravityColors
import com.antigravity.budget.ui.theme.AntigravityTheme
import com.antigravity.budget.ui.theme.LocalAntigravityColors
import java.time.YearMonth

@Composable
fun OverviewScreen(
    state: BudgetUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (java.time.YearMonth) -> Unit = {},
    onScanClick: () -> Unit,
    onViewInsightsClick: () -> Unit,
    onReceiptClick: (Receipt) -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AntigravityTheme.colors
    val currency = state.settings.currencySymbol
    val budgetCents = state.settings.monthlyBudgetCents.coerceAtLeast(1L)
    val spentCents = state.overview.totalCents
    val remainingCents = budgetCents - spentCents
    val usageRatio = (spentCents.toFloat() / budgetCents.toFloat()).coerceIn(0f, 1.2f)
    val animatedProgress by animateFloatAsState(
        targetValue = usageRatio.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "budgetProgress"
    )

    val progressColor = when {
        usageRatio >= 1f -> colors.danger
        usageRatio >= 0.85f -> colors.warning
        else -> colors.accent
    }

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
                    text = "Overview",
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

        // Hero Monthly Budget Bento Card
        item {
            BentoCard(containerColor = colors.surfaceElevated) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MONTHLY SPEND",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = if (remainingCents >= 0) {
                            "${formatCurrency(remainingCents, currency)} left"
                        } else {
                            "${formatCurrency(-remainingCents, currency)} over"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (remainingCents >= 0) colors.positive else colors.danger
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatCurrency(spentCents, currency),
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "/ ${formatCurrency(budgetCents, currency)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(progressColor)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Symmetric 50/50 Groceries vs Eating Out Split Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SplitPill(
                        label = "Groceries",
                        amount = formatCurrency(state.overview.groceriesCents, currency),
                        dotColor = colors.groceryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    SplitPill(
                        label = "Eating Out",
                        amount = formatCurrency(state.overview.eatingOutCents, currency),
                        dotColor = colors.eatingOutAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Combined Daily Average + Expandable Top 3 Categories & Top 3 Shops Card
        item {
            var summaryExpanded by rememberSaveable { mutableStateOf(false) }

            BentoCard(modifier = Modifier.animateContentSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DAILY AVERAGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatCurrency(state.overview.dailyAverageCents, currency),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${state.overview.receiptCount} receipts logged",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { summaryExpanded = !summaryExpanded },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (summaryExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = if (summaryExpanded) "Collapse details" else "Expand details",
                            tint = colors.textSecondary
                        )
                    }
                }

                if (summaryExpanded) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "TOP 3 CATEGORIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val topCategories = state.overview.categoryBreakdown.take(3)
                    if (topCategories.isEmpty()) {
                        Text(
                            text = "No category data yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            topCategories.forEach { cat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cat.category.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = formatCurrency(cat.totalCents, currency),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "TOP 3 SHOPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val topMerchants = state.overview.topMerchants.take(3)
                    if (topMerchants.isEmpty()) {
                        Text(
                            text = "No shop data yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            topMerchants.forEachIndexed { idx, shop ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${shop.merchantName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatCurrency(shop.totalCents, currency),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Breakdown Card
        if (state.overview.categoryBreakdown.isNotEmpty()) {
            item {
                BentoCard(onClick = onViewInsightsClick) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CATEGORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "See all filters →",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.overview.categoryBreakdown.take(5).forEach { catSummary ->
                            val catColor = Color(catSummary.category.colorHex)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = catSummary.category.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = formatCurrency(catSummary.totalCents, currency),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.surfaceElevated)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(catSummary.shareRatio.coerceIn(0.03f, 1f))
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(catColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Receipts Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT RECEIPTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }

        if (state.recentReceipts.isEmpty()) {
            item {
                BentoCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No receipts for this month yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Scan a grocery or dining receipt, or load sample data to explore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accent)
                                    .clickable(onClick = onScanClick)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Scan Receipt",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                    .clickable(onClick = onLoadSampleData)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Load Sample Data",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(state.recentReceipts.take(3), key = { it.id }) { receipt ->
                BentoCard(onClick = { onReceiptClick(receipt) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = receipt.merchantName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatShortDate(receipt.purchasedAtEpochMs)} · ${receipt.items.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = formatCurrency(receipt.totalCents, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    val distinctCats = receipt.items.map { it.category }.distinct().take(3)
                    if (distinctCats.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.border, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            distinctCats.forEach { cat ->
                                CategoryBadge(category = cat, compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPill(
    label: String,
    amount: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = AntigravityTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dotColor
        )
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OverviewObsidianLilacPreview() {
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
    val categories = listOf(
        CategorySummary(SpendCategory.EATING_OUT, 6940L, 6, 0.34f),
        CategorySummary(SpendCategory.FRESH_GROCERIES, 5680L, 3, 0.28f),
        CategorySummary(SpendCategory.DRY_PANTRY, 3380L, 3, 0.17f),
        CategorySummary(SpendCategory.FRUITS, 1800L, 3, 0.09f),
        CategorySummary(SpendCategory.VEGETABLES, 1250L, 3, 0.06f)
    )
    val sampleState = BudgetUiState(
        selectedMonth = YearMonth.of(2026, 12),
        settings = BudgetSettings(monthlyBudgetCents = 120_000L, currencySymbol = "RM", themeMode = ThemeMode.DARK),
        overview = MonthOverviewStats(
            totalCents = 21250L,
            groceriesCents = 14310L,
            eatingOutCents = 6940L,
            receiptCount = 6,
            dailyAverageCents = 732L,
            topCategory = categories.first(),
            categoryBreakdown = categories,
            topMerchants = listOf(
                MerchantSummary("FreshMart Grocer", 5860L, 1),
                MerchantSummary("Green Valley Market", 4390L, 1),
                MerchantSummary("Metro Supermarket", 4060L, 1)
            )
        ),
        recentReceipts = listOf(
            Receipt(
                id = 1L,
                merchantName = "FreshMart Grocer",
                purchasedAtEpochMs = 1796470000000L,
                items = listOf(
                    LineItem(name = "Chicken Breast", category = SpendCategory.FRESH_GROCERIES, amountCents = 1480L),
                    LineItem(name = "Baby Spinach", category = SpendCategory.VEGETABLES, amountCents = 420L),
                    LineItem(name = "Apples", category = SpendCategory.FRUITS, amountCents = 790L)
                )
            )
        )
    )
    AntigravityBudgetTheme(themeMode = ThemeMode.DARK) {
        CompositionLocalProvider(LocalAntigravityColors provides obsidianLilac) {
            OverviewScreen(
                state = sampleState,
                onPreviousMonth = {},
                onNextMonth = {},
                onSelectMonth = {},
                onScanClick = {},
                onViewInsightsClick = {},
                onReceiptClick = {},
                onLoadSampleData = {}
            )
        }
    }
}
