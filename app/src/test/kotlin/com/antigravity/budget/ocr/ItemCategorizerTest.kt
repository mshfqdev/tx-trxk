package com.antigravity.budget.ocr

import com.antigravity.budget.model.SpendCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemCategorizerTest {

    @Test
    fun categorizesAllSixGroceryCategories() {
        assertEquals(SpendCategory.FRESH_GROCERIES, ItemCategorizer.categorize("Chicken Breast 500g"))
        assertEquals(SpendCategory.VEGETABLES, ItemCategorizer.categorize("Organic Baby Spinach"))
        assertEquals(SpendCategory.FRUITS, ItemCategorizer.categorize("Honeycrisp Apples"))
        assertEquals(SpendCategory.DRY_PANTRY, ItemCategorizer.categorize("Jasmine Rice 5kg"))
        assertEquals(SpendCategory.SNACKS, ItemCategorizer.categorize("Dark Chocolate 70%"))
        assertEquals(SpendCategory.BEVERAGES, ItemCategorizer.categorize("Oat Milk Barista 1L"))
    }

    @Test
    fun categorizesEatingOutByMerchantOrItem() {
        assertEquals(
            SpendCategory.EATING_OUT,
            ItemCategorizer.categorize("House Special", merchantName = "Kopi & Toast Bistro")
        )
        assertEquals(
            SpendCategory.EATING_OUT,
            ItemCategorizer.categorize("Iced Matcha Latte", merchantName = "Corner Market")
        )
    }

    @Test
    fun fallsBackToOtherForUnknownItems() {
        assertEquals(SpendCategory.OTHER, ItemCategorizer.categorize("Paper Towels 2pk"))
    }
}
