package com.antigravity.budget.model

enum class SpendGroup(val label: String) {
    ALL("All"),
    GROCERIES("Groceries"),
    EATING_OUT("Eating Out")
}

enum class SpendCategory(
    val displayName: String,
    val shortName: String,
    val group: SpendGroup,
    val colorHex: Long
) {
    FRESH_GROCERIES(
        displayName = "Fresh Groceries",
        shortName = "Fresh",
        group = SpendGroup.GROCERIES,
        colorHex = 0xFFEF6C57
    ),
    VEGETABLES(
        displayName = "Vegetable Groceries",
        shortName = "Veggies",
        group = SpendGroup.GROCERIES,
        colorHex = 0xFF34C759
    ),
    FRUITS(
        displayName = "Fruits",
        shortName = "Fruits",
        group = SpendGroup.GROCERIES,
        colorHex = 0xFFFF9F0A
    ),
    DRY_PANTRY(
        displayName = "Dry Pantry",
        shortName = "Pantry",
        group = SpendGroup.GROCERIES,
        colorHex = 0xFFC084FC
    ),
    SNACKS(
        displayName = "Snacks",
        shortName = "Snacks",
        group = SpendGroup.GROCERIES,
        colorHex = 0xFFF472B6
    ),
    BEVERAGES(
        displayName = "Beverages",
        shortName = "Drinks",
        group = SpendGroup.GROCERIES,
        colorHex = 0xFF38BDF8
    ),
    EATING_OUT(
        displayName = "Eating Out",
        shortName = "Dining",
        group = SpendGroup.EATING_OUT,
        colorHex = 0xFF4D8BFF
    ),
    OTHER(
        displayName = "Other",
        shortName = "Other",
        group = SpendGroup.GROCERIES,
        colorHex = 0xFF8E98AD
    );

    companion object {
        fun fromStorageKey(key: String): SpendCategory {
            return entries.firstOrNull { it.name == key } ?: OTHER
        }
    }
}

enum class TimeRangeFilter(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year")
}

sealed class ItemFilter(val label: String) {
    data object All : ItemFilter("All Items")
    data object EatingOut : ItemFilter("Eating Out")
    data object AllGroceries : ItemFilter("Groceries (All)")
    data class SubCategory(val category: SpendCategory) : ItemFilter(category.displayName)
}

enum class SummaryFilter(val label: String) {
    PER_CATEGORY("Category"),
    PER_DAY("Day"),
    PER_WEEK("Week"),
    PER_RECEIPT("Receipt"),
    PER_MONTH("Month")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

data class LineItem(
    val id: Long = 0L,
    val receiptId: Long = 0L,
    val name: String,
    val category: SpendCategory,
    val amountCents: Long,
    val quantity: Int = 1
)

data class Receipt(
    val id: Long = 0L,
    val merchantName: String,
    val purchasedAtEpochMs: Long,
    val imagePath: String? = null,
    val notes: String = "",
    val items: List<LineItem> = emptyList()
) {
    val totalCents: Long
        get() = items.sumOf { it.amountCents }

    val groceryCents: Long
        get() = items.filter { it.category.group == SpendGroup.GROCERIES }.sumOf { it.amountCents }

    val eatingOutCents: Long
        get() = items.filter { it.category.group == SpendGroup.EATING_OUT }.sumOf { it.amountCents }
}

data class BudgetSettings(
    val monthlyBudgetCents: Long = 120_000L, // Default 1,200.00
    val currencySymbol: String = "$",
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

data class ParsedReceiptDraft(
    val merchantName: String,
    val purchasedAtEpochMs: Long,
    val items: List<LineItem>,
    val rawText: String,
    val imagePath: String? = null,
    val printedTotalCents: Long? = null
)
