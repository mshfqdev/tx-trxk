package com.antigravity.budget.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.antigravity.budget.model.BudgetSettings
import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.Receipt
import com.antigravity.budget.model.SpendCategory
import com.antigravity.budget.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

interface BudgetRepository {
    fun observeReceipts(): Flow<List<Receipt>>
    fun observeSettings(): Flow<BudgetSettings>
    suspend fun saveReceipt(receipt: Receipt): Long
    suspend fun updateReceipt(receipt: Receipt)
    suspend fun deleteReceipt(receiptId: Long)
    suspend fun updateSettings(settings: BudgetSettings)
    suspend fun seedSampleData()
    suspend fun clearAllData()
}

class SqliteBudgetRepository(context: Context) : BudgetRepository {

    private val dbHelper = BudgetDatabaseHelper(context.applicationContext)
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val receiptsFlow = MutableStateFlow<List<Receipt>>(emptyList())
    private val settingsFlow = MutableStateFlow(loadSettings())

    init {
        receiptsFlow.value = queryAllReceipts()
    }

    override fun observeReceipts(): Flow<List<Receipt>> = receiptsFlow.asStateFlow()

    override fun observeSettings(): Flow<BudgetSettings> = settingsFlow.asStateFlow()

    override suspend fun saveReceipt(receipt: Receipt): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        var insertedId = -1L
        db.beginTransaction()
        try {
            val receiptValues = ContentValues().apply {
                put(BudgetDatabaseHelper.COL_MERCHANT_NAME, receipt.merchantName.trim())
                put(BudgetDatabaseHelper.COL_PURCHASED_AT, receipt.purchasedAtEpochMs)
                put(BudgetDatabaseHelper.COL_IMAGE_PATH, receipt.imagePath)
                put(BudgetDatabaseHelper.COL_NOTES, receipt.notes.trim())
            }
            insertedId = db.insertOrThrow(BudgetDatabaseHelper.TABLE_RECEIPTS, null, receiptValues)
            insertItems(db, insertedId, receipt.items)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        receiptsFlow.value = queryAllReceipts()
        insertedId
    }

    override suspend fun updateReceipt(receipt: Receipt) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val receiptValues = ContentValues().apply {
                put(BudgetDatabaseHelper.COL_MERCHANT_NAME, receipt.merchantName.trim())
                put(BudgetDatabaseHelper.COL_PURCHASED_AT, receipt.purchasedAtEpochMs)
                put(BudgetDatabaseHelper.COL_IMAGE_PATH, receipt.imagePath)
                put(BudgetDatabaseHelper.COL_NOTES, receipt.notes.trim())
            }
            db.update(
                BudgetDatabaseHelper.TABLE_RECEIPTS,
                receiptValues,
                "${BudgetDatabaseHelper.COL_RECEIPT_ID} = ?",
                arrayOf(receipt.id.toString())
            )
            db.delete(
                BudgetDatabaseHelper.TABLE_LINE_ITEMS,
                "${BudgetDatabaseHelper.COL_ITEM_RECEIPT_ID} = ?",
                arrayOf(receipt.id.toString())
            )
            insertItems(db, receipt.id, receipt.items)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        receiptsFlow.value = queryAllReceipts()
    }

    override suspend fun deleteReceipt(receiptId: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete(
            BudgetDatabaseHelper.TABLE_RECEIPTS,
            "${BudgetDatabaseHelper.COL_RECEIPT_ID} = ?",
            arrayOf(receiptId.toString())
        )
        receiptsFlow.value = queryAllReceipts()
    }

    override suspend fun updateSettings(settings: BudgetSettings) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putLong(KEY_MONTHLY_BUDGET_CENTS, settings.monthlyBudgetCents)
            .putString(KEY_CURRENCY_SYMBOL, settings.currencySymbol)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .apply()
        settingsFlow.value = settings
    }

    override suspend fun seedSampleData() = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        fun epochAt(daysAgo: Long, hour: Int = 18): Long {
            return today.minusDays(daysAgo).atTime(hour, 30).atZone(zone).toInstant().toEpochMilli()
        }

        val samples = listOf(
            Receipt(
                merchantName = "FreshMart Grocer",
                purchasedAtEpochMs = epochAt(1, 18),
                items = listOf(
                    LineItem(name = "Free-Range Chicken Breast", category = SpendCategory.FRESH_GROCERIES, amountCents = 1480),
                    LineItem(name = "Atlantic Salmon Fillet", category = SpendCategory.FRESH_GROCERIES, amountCents = 2250),
                    LineItem(name = "Baby Spinach 250g", category = SpendCategory.VEGETABLES, amountCents = 420),
                    LineItem(name = "Broccoli Crowns", category = SpendCategory.VEGETABLES, amountCents = 380),
                    LineItem(name = "Honeycrisp Apples (4pk)", category = SpendCategory.FRUITS, amountCents = 790),
                    LineItem(name = "Oat Milk Barista 1L", category = SpendCategory.BEVERAGES, amountCents = 540)
                )
            ),
            Receipt(
                merchantName = "Kopi & Toast Bistro",
                purchasedAtEpochMs = epochAt(2, 12),
                items = listOf(
                    LineItem(name = "Grilled Chicken Rice Bowl", category = SpendCategory.EATING_OUT, amountCents = 1450),
                    LineItem(name = "Iced Matcha Latte", category = SpendCategory.EATING_OUT, amountCents = 650)
                )
            ),
            Receipt(
                merchantName = "Green Valley Market",
                purchasedAtEpochMs = epochAt(5, 17),
                items = listOf(
                    LineItem(name = "Jasmine Rice 5kg", category = SpendCategory.DRY_PANTRY, amountCents = 1690),
                    LineItem(name = "Extra Virgin Olive Oil", category = SpendCategory.DRY_PANTRY, amountCents = 1350),
                    LineItem(name = "Cavendish Bananas", category = SpendCategory.FRUITS, amountCents = 320),
                    LineItem(name = "Cherry Tomatoes", category = SpendCategory.VEGETABLES, amountCents = 450),
                    LineItem(name = "Dark Chocolate 70%", category = SpendCategory.SNACKS, amountCents = 580)
                )
            ),
            Receipt(
                merchantName = "RamenCraft House",
                purchasedAtEpochMs = epochAt(8, 19),
                items = listOf(
                    LineItem(name = "Tonkotsu Ramen Set", category = SpendCategory.EATING_OUT, amountCents = 1980),
                    LineItem(name = "Gyoza (6pcs)", category = SpendCategory.EATING_OUT, amountCents = 720)
                )
            ),
            Receipt(
                merchantName = "Metro Supermarket",
                purchasedAtEpochMs = epochAt(12, 16),
                items = listOf(
                    LineItem(name = "Tiger Prawns 500g", category = SpendCategory.FRESH_GROCERIES, amountCents = 1950),
                    LineItem(name = "Avocados (3pk)", category = SpendCategory.FRUITS, amountCents = 690),
                    LineItem(name = "Kettle Sea Salt Chips", category = SpendCategory.SNACKS, amountCents = 460),
                    LineItem(name = "Cold Pressed Orange Juice", category = SpendCategory.BEVERAGES, amountCents = 620),
                    LineItem(name = "Spaghetti No.5", category = SpendCategory.DRY_PANTRY, amountCents = 340)
                )
            ),
            Receipt(
                merchantName = "Corner Burger Co.",
                purchasedAtEpochMs = epochAt(16, 20),
                items = listOf(
                    LineItem(name = "Smash Burger Combo", category = SpendCategory.EATING_OUT, amountCents = 1650),
                    LineItem(name = "Sparkling Yuzu", category = SpendCategory.EATING_OUT, amountCents = 490)
                )
            )
        )

        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            for (receipt in samples) {
                val receiptValues = ContentValues().apply {
                    put(BudgetDatabaseHelper.COL_MERCHANT_NAME, receipt.merchantName)
                    put(BudgetDatabaseHelper.COL_PURCHASED_AT, receipt.purchasedAtEpochMs)
                    put(BudgetDatabaseHelper.COL_IMAGE_PATH, receipt.imagePath)
                    put(BudgetDatabaseHelper.COL_NOTES, receipt.notes)
                }
                val id = db.insertOrThrow(BudgetDatabaseHelper.TABLE_RECEIPTS, null, receiptValues)
                insertItems(db, id, receipt.items)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        receiptsFlow.value = queryAllReceipts()
    }

    override suspend fun clearAllData() = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete(BudgetDatabaseHelper.TABLE_LINE_ITEMS, null, null)
            db.delete(BudgetDatabaseHelper.TABLE_RECEIPTS, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        receiptsFlow.value = emptyList()
    }

    private fun insertItems(db: SQLiteDatabase, receiptId: Long, items: List<LineItem>) {
        for (item in items) {
            val itemValues = ContentValues().apply {
                put(BudgetDatabaseHelper.COL_ITEM_RECEIPT_ID, receiptId)
                put(BudgetDatabaseHelper.COL_ITEM_NAME, item.name.trim())
                put(BudgetDatabaseHelper.COL_ITEM_CATEGORY, item.category.name)
                put(BudgetDatabaseHelper.COL_ITEM_AMOUNT_CENTS, item.amountCents)
                put(BudgetDatabaseHelper.COL_ITEM_QUANTITY, item.quantity)
            }
            db.insertOrThrow(BudgetDatabaseHelper.TABLE_LINE_ITEMS, null, itemValues)
        }
    }

    private fun queryAllReceipts(): List<Receipt> {
        val db = dbHelper.readableDatabase
        val itemsByReceipt = mutableMapOf<Long, MutableList<LineItem>>()

        db.query(
            BudgetDatabaseHelper.TABLE_LINE_ITEMS,
            null,
            null,
            null,
            null,
            null,
            "${BudgetDatabaseHelper.COL_ITEM_ID} ASC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_ITEM_ID)
            val receiptIdIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_ITEM_RECEIPT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_ITEM_NAME)
            val catIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_ITEM_CATEGORY)
            val amountIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_ITEM_AMOUNT_CENTS)
            val qtyIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_ITEM_QUANTITY)

            while (cursor.moveToNext()) {
                val receiptId = cursor.getLong(receiptIdIdx)
                val item = LineItem(
                    id = cursor.getLong(idIdx),
                    receiptId = receiptId,
                    name = cursor.getString(nameIdx),
                    category = SpendCategory.fromStorageKey(cursor.getString(catIdx)),
                    amountCents = cursor.getLong(amountIdx),
                    quantity = cursor.getInt(qtyIdx)
                )
                itemsByReceipt.getOrPut(receiptId) { mutableListOf() }.add(item)
            }
        }

        val receipts = mutableListOf<Receipt>()
        db.query(
            BudgetDatabaseHelper.TABLE_RECEIPTS,
            null,
            null,
            null,
            null,
            null,
            "${BudgetDatabaseHelper.COL_PURCHASED_AT} DESC, ${BudgetDatabaseHelper.COL_RECEIPT_ID} DESC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_RECEIPT_ID)
            val merchantIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_MERCHANT_NAME)
            val purchasedAtIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_PURCHASED_AT)
            val imagePathIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_IMAGE_PATH)
            val notesIdx = cursor.getColumnIndexOrThrow(BudgetDatabaseHelper.COL_NOTES)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                receipts.add(
                    Receipt(
                        id = id,
                        merchantName = cursor.getString(merchantIdx),
                        purchasedAtEpochMs = cursor.getLong(purchasedAtIdx),
                        imagePath = if (cursor.isNull(imagePathIdx)) null else cursor.getString(imagePathIdx),
                        notes = cursor.getString(notesIdx),
                        items = itemsByReceipt[id].orEmpty()
                    )
                )
            }
        }
        return receipts
    }

    private fun loadSettings(): BudgetSettings {
        val budget = prefs.getLong(KEY_MONTHLY_BUDGET_CENTS, 120_000L)
        val currency = prefs.getString(KEY_CURRENCY_SYMBOL, "$") ?: "$"
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        return BudgetSettings(
            monthlyBudgetCents = budget,
            currencySymbol = currency,
            themeMode = themeMode
        )
    }

    companion object {
        private const val PREFS_NAME = "antigravity_budget_prefs"
        private const val KEY_MONTHLY_BUDGET_CENTS = "monthly_budget_cents"
        private const val KEY_CURRENCY_SYMBOL = "currency_symbol"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
