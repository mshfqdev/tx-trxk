package com.antigravity.budget.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class BudgetDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_RECEIPTS (
                $COL_RECEIPT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_MERCHANT_NAME TEXT NOT NULL,
                $COL_PURCHASED_AT INTEGER NOT NULL,
                $COL_IMAGE_PATH TEXT,
                $COL_NOTES TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_LINE_ITEMS (
                $COL_ITEM_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ITEM_RECEIPT_ID INTEGER NOT NULL,
                $COL_ITEM_NAME TEXT NOT NULL,
                $COL_ITEM_CATEGORY TEXT NOT NULL,
                $COL_ITEM_AMOUNT_CENTS INTEGER NOT NULL,
                $COL_ITEM_QUANTITY INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY($COL_ITEM_RECEIPT_ID) REFERENCES $TABLE_RECEIPTS($COL_RECEIPT_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_receipts_purchased_at ON $TABLE_RECEIPTS($COL_PURCHASED_AT DESC)")
        db.execSQL("CREATE INDEX idx_items_receipt_id ON $TABLE_LINE_ITEMS($COL_ITEM_RECEIPT_ID)")
        db.execSQL("CREATE INDEX idx_items_category ON $TABLE_LINE_ITEMS($COL_ITEM_CATEGORY)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_LINE_ITEMS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RECEIPTS")
        onCreate(db)
    }

    companion object {
        private const val DATABASE_NAME = "antigravity_budget.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_RECEIPTS = "receipts"
        const val COL_RECEIPT_ID = "id"
        const val COL_MERCHANT_NAME = "merchant_name"
        const val COL_PURCHASED_AT = "purchased_at"
        const val COL_IMAGE_PATH = "image_path"
        const val COL_NOTES = "notes"

        const val TABLE_LINE_ITEMS = "line_items"
        const val COL_ITEM_ID = "id"
        const val COL_ITEM_RECEIPT_ID = "receipt_id"
        const val COL_ITEM_NAME = "name"
        const val COL_ITEM_CATEGORY = "category"
        const val COL_ITEM_AMOUNT_CENTS = "amount_cents"
        const val COL_ITEM_QUANTITY = "quantity"
    }
}
