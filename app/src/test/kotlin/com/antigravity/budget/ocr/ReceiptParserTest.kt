package com.antigravity.budget.ocr

import com.antigravity.budget.model.SpendCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptParserTest {

    @Test
    fun parsesGroceryReceiptAndFiltersTotals() {
        val raw = """
            FRESH MART GROCER
            2026-11-24
            CHICKEN BREAST         RM 14.80
            BABY SPINACH              4.20
            FUJI APPLE 4PK            7.90
            JASMINE RICE             16.90
            SUBTOTAL                 43.80
            TAX 6%                    2.63
            TOTAL                    46.43
            CASH                     50.00
            CHANGE                    3.57
        """.trimIndent()

        val draft = ReceiptParser.parseFromText(raw)
        assertEquals("Fresh Mart Grocer", draft.merchantName)
        assertEquals(4, draft.items.size)
        assertEquals(1480L, draft.items[0].amountCents)
        assertEquals(SpendCategory.FRESH_GROCERIES, draft.items[0].category)
        assertEquals(SpendCategory.VEGETABLES, draft.items[1].category)
        assertEquals(SpendCategory.FRUITS, draft.items[2].category)
        assertEquals(SpendCategory.DRY_PANTRY, draft.items[3].category)
    }

    @Test
    fun clustersSplitBoundingBoxesIntoLogicalRows() {
        val lines = listOf(
            OcrTextLine("GREEN MARKET", left = 40, top = 10, right = 300, bottom = 40),
            OcrTextLine("Oat Milk 1L", left = 20, top = 100, right = 180, bottom = 124),
            OcrTextLine("5.40", left = 310, top = 102, right = 380, bottom = 126),
            OcrTextLine("Potato Chips", left = 20, top = 150, right = 180, bottom = 174),
            OcrTextLine("$3.95", left = 305, top = 151, right = 380, bottom = 175)
        )

        val draft = ReceiptParser.parseFromGeometry(lines)
        assertEquals("Green Market", draft.merchantName)
        assertEquals(2, draft.items.size)
        assertTrue(draft.items.any { it.category == SpendCategory.BEVERAGES && it.amountCents == 540L })
        assertTrue(draft.items.any { it.category == SpendCategory.SNACKS && it.amountCents == 395L })
    }

    @Test
    fun parsesMultiLineWeightAndUnitPriceItems() {
        val raw = """
            JAYA GROCER
            29/11/2026
            onion
            0.5xRM3/kg           RM1.50
            chicken breast
            1.2kg @ RM12.00/kg   RM14.40
            TOTAL                RM15.90
        """.trimIndent()

        val draft = ReceiptParser.parseFromText(raw)
        println("=== RECEIPT 1: ${draft.merchantName} ===")
        draft.items.forEachIndexed { idx, item ->
            println("  ${idx + 1}. ${item.name} | ${item.category.displayName} | RM ${"%.2f".format(item.amountCents / 100.0)}")
        }
        val sum1 = draft.items.sumOf { it.amountCents }
        println("  COMPUTED SUM:  RM ${"%.2f".format(sum1 / 100.0)}")
        println("  PRINTED TOTAL: RM ${"%.2f".format((draft.printedTotalCents ?: 0L) / 100.0)}")
        println("  DIFF:          RM ${"%.2f".format(kotlin.math.abs(sum1 - (draft.printedTotalCents ?: 0L)) / 100.0)}")
        assertEquals("Jaya Grocer", draft.merchantName)
        assertEquals(2, draft.items.size)
        assertEquals("onion", draft.items[0].name)
        assertEquals(150L, draft.items[0].amountCents)
        assertEquals(SpendCategory.VEGETABLES, draft.items[0].category)
        assertEquals("chicken breast", draft.items[1].name)
        assertEquals(1440L, draft.items[1].amountCents)
        assertEquals(SpendCategory.FRESH_GROCERIES, draft.items[1].category)
    }

    @Test
    fun parsesJayaGrocerReceiptWithDiscountsAndVerifiesTotal() {
        val raw = """
            JAYA GROCER
            Sample Retail Sdn Bhd (000000-T)
            G-01, 100, PERSIARAN SAMPLE 1,
            PUSAT KOMERSIAL SAMPLE, BANDAR SAMPLE,
            10000 SAMPLE TOWN, PULAU PINANG
            TEL: 040000000
            Invoice No : INV000000000001
            100001(CASHIER A)                       93
            005                     11/12/2026 18:48:54
            CAPSICUM-RED (MYS) K5
            2100571000421 KG @        0.184x22.90    4.21
            G/GARDEN CHERRY TOMATO-HONEY 275G P15
            9555658700037 UNIT @           1x7.00    7.00
            01 5.50                                 -1.50
            AQINA PINEAPPLE CHICKEN 1.3KG
            2100173002250 UNIT            1x22.50   22.50
            03 21.50                                -1.00
            FFS MUSHROOM SWISS BROWN 150G (MYS) P15
            9551015790031 UNIT @           1x6.60    6.60
            01 5.90                                 -0.70
            BURRO SFB ROSEMARY SALTED BUTTER 125G
            8032618619918 UNIT            1x16.25   16.25
            HARUMI CHICKEN THIGH
            2111063000782 KG          0.484x16.15    7.82
            JPN A5 WAGYU STEAKS 180G
            2110932010790 PACK           1x107.90  107.90
            BRUSSELS SPROUT-GREEN 250G (AUS) P12
            9555001400683 UNIT @          1x11.90   11.90
            03 8.90                                 -3.00
            Item 8                      SubTotal   177.98
            Qty 6.668                  Spec.Disc     0.00
            Saving 6.20                 Rounding     0.02
                                           Total   178.00
            (0000000000000) MEMBER DISCOUNT          2.45
        """.trimIndent()

        val draft = ReceiptParser.parseFromText(raw)
        println("=== RECEIPT 1: ${draft.merchantName} ===")
        draft.items.forEachIndexed { idx, item ->
            println("  ${idx + 1}. ${item.name} | ${item.category.displayName} | RM ${"%.2f".format(item.amountCents / 100.0)}")
        }
        val sum1 = draft.items.sumOf { it.amountCents }
        println("  COMPUTED SUM:  RM ${"%.2f".format(sum1 / 100.0)}")
        println("  PRINTED TOTAL: RM ${"%.2f".format((draft.printedTotalCents ?: 0L) / 100.0)}")
        println("  DIFF:          RM ${"%.2f".format(kotlin.math.abs(sum1 - (draft.printedTotalCents ?: 0L)) / 100.0)}")
        assertEquals("Jaya Grocer", draft.merchantName)
        assertEquals(8, draft.items.size)
        assertEquals(17798L, draft.items.sumOf { it.amountCents })
        assertEquals(17800L, draft.printedTotalCents)
        assertEquals("Capsicum Red", draft.items[0].name)
        assertEquals(SpendCategory.VEGETABLES, draft.items[0].category)
        assertEquals(550L, draft.items[1].amountCents) // 7.00 - 1.50
        assertEquals(2150L, draft.items[2].amountCents) // 22.50 - 1.00
        assertEquals(SpendCategory.FRESH_GROCERIES, draft.items[6].category) // Wagyu steaks
    }

    @Test
    fun parsesSecondJayaGrocerReceiptAndStripsMetadata() {
        val raw = """
            JAYA GROCER
            Sample Retail Sdn Bhd (000000-T)
            Invoice No : INV000000000002
            100002(CASHIER B)                       21
            005                     08/12/2026 16:56:25
            JULIE'S FINGER LEMON SANDWICH 110G *1
            9556121027040 UNIT             1x4.20    4.20
            UDANG HARIMAU FARM XL
            2111505001275 KG          0.228x55.90   12.75
            FRESH CUT RM6.90
            2200001274389 UNIT             1x6.90    6.90
            CARROT-PACK 500G (AUS) P40
            9551004489311 PACK             1x3.40    3.40
            Item 4                      SubTotal    27.25
                                           Total    27.25
        """.trimIndent()

        val draft = ReceiptParser.parseFromText(raw)
        println("=== RECEIPT 2: ${draft.merchantName} ===")
        draft.items.forEachIndexed { idx, item ->
            println("  ${idx + 1}. ${item.name} | ${item.category.displayName} | RM ${"%.2f".format(item.amountCents / 100.0)}")
        }
        val sum2 = draft.items.sumOf { it.amountCents }
        println("  COMPUTED SUM:  RM ${"%.2f".format(sum2 / 100.0)}")
        println("  PRINTED TOTAL: RM ${"%.2f".format((draft.printedTotalCents ?: 0L) / 100.0)}")
        println("  DIFF:          RM ${"%.2f".format(kotlin.math.abs(sum2 - (draft.printedTotalCents ?: 0L)) / 100.0)}")
        assertEquals(4, draft.items.size)
        assertEquals(2725L, draft.items.sumOf { it.amountCents })
        assertEquals(2725L, draft.printedTotalCents)
        assertEquals(SpendCategory.SNACKS, draft.items[0].category)
        assertEquals("Udang Harimau Farm", draft.items[1].name)
        assertEquals(SpendCategory.FRESH_GROCERIES, draft.items[1].category)
        assertEquals("Carrot", draft.items[3].name)
        assertEquals(SpendCategory.VEGETABLES, draft.items[3].category)
    }
}
