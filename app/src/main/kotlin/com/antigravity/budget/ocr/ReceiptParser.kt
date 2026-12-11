package com.antigravity.budget.ocr

import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.ParsedReceiptDraft
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class OcrTextLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val centerY: Float get() = (top + bottom) / 2f
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

object ReceiptParser {

    private val ignoreLineKeywords = listOf(
        "subtotal", "sub total", "sub-total", "total", "grand total", "net total",
        "amount due", "balance", "cash", "change", "visa", "mastercard", "amex",
        "debit", "credit", "card", "eftpos", "tax", "gst", "sst", "vat",
        "service charge", "svc", "rounding", "discount", "spec.disc", "saving",
        "savings", "thank you", "thanks", "receipt", "invoice", "tel:", "phone",
        "gst id", "reg no", "cashier", "terminal", "approved", "approcode",
        "auth code", "qty", "description", "price", "member no", "grab member",
        "aia vitality", "healthyfood", "sdn bhd", "persiaran", "pusat komersial",
        "pulau pinang", "jalan", "lorong", "taman", "bandar"
    )

    private val footerBoundaryKeywords = listOf(
        "subtotal", "sub total", "sub-total", "grand total", "net total", "amount due"
    )

    private val trailingPriceRegex = Regex(
        """(?:RM|MYR|USD|SGD|EUR|GBP|\$|€|£|S\$)?\s*(-?\d{1,4}(?:,\d{3})*\.\d{2})\s*[A-Za-z\*]{0,2}$"""
    )

    private val leadingQtyRegex = Regex("""^(\d+)\s*[xX\*]\s+""")
    private val trailingQtyRegex = Regex("""\s+[xX\*]\s*(\d+)$""")
    private val leadingSkuRegex = Regex("""^\d{5,}\s*""")
    private val inlineSkuRegex = Regex("""\b\d{6,}\b""")

    // Cleanup patterns for unnecessary product metadata (weights, origins, pack codes, inline prices)
    private val originParenRegex = Regex("""\s*\((?:MYS|AUS|JPN|CHN|USA|NZ|THAI|KOR|IDN|SGP|UK|FR|IT|LOCAL|IMP)\)""", RegexOption.IGNORE_CASE)
    private val weightVolumeRegex = Regex("""\b\d+(?:\.\d+)?\s*(?:kg|g|gm|mg|l|ml|oz|lb|pcs|pc|pack|pkt)\b""", RegexOption.IGNORE_CASE)
    private val trailingCodeRegex = Regex("""\s+(?:[KP]\d{1,3}|XL|XXL|L|M|S|PACK|PKT|\*\d+)$""", RegexOption.IGNORE_CASE)
    private val inlinePriceRegex = Regex("""\b(?:RM|MYR|USD|SGD|\$)\s*\d+(?:\.\d{2})?\b""", RegexOption.IGNORE_CASE)

    private val unitExpressionRegex = Regex(
        """^(?:\d{5,}\s+)?(?:kg|g|mg|l|ml|lb|oz|pc|pcs|unit|pack|pkt|ea|@|\s)*[\d.,\s]*(?:kg|g|mg|l|ml|lb|oz|pc|pcs|unit|pack|x|\*|@)?\s*(?:[xX\*@]\s*)?(?:RM|MYR|USD|SGD|EUR|GBP|\$|€|£|S\$)?\s*\d+(?:\.\d+)?(?:/(?:kg|g|l|ml|lb|oz|pc|pcs|ea|unit))?$""",
        RegexOption.IGNORE_CASE
    )

    private val datePatterns = listOf(
        Regex("""(\d{4})[-/](\d{1,2})[-/](\d{1,2})""") to "ymd",
        Regex("""(\d{1,2})[-/](\d{1,2})[-/](\d{4})""") to "dmy",
        Regex("""(\d{1,2})\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+(\d{4})""", RegexOption.IGNORE_CASE) to "dMy"
    )

    fun parseFromGeometry(
        ocrLines: List<OcrTextLine>,
        imagePath: String? = null,
        fallbackEpochMs: Long = System.currentTimeMillis()
    ): ParsedReceiptDraft {
        if (ocrLines.isEmpty()) {
            return ParsedReceiptDraft(
                merchantName = "Scanned Receipt",
                purchasedAtEpochMs = fallbackEpochMs,
                items = emptyList(),
                rawText = "",
                imagePath = imagePath,
                printedTotalCents = null
            )
        }

        val sortedHeights = ocrLines.map { it.height }.sorted()
        val medianHeight = sortedHeights[sortedHeights.size / 2].toFloat().coerceAtLeast(12f)
        val rowThreshold = medianHeight * 0.72f

        val sortedByY = ocrLines.sortedBy { it.centerY }
        val rows = mutableListOf<MutableList<OcrTextLine>>()

        for (line in sortedByY) {
            val targetRow = rows.lastOrNull()?.takeIf { row ->
                val avgY = row.map { it.centerY }.average().toFloat()
                abs(line.centerY - avgY) <= rowThreshold
            }
            if (targetRow != null) {
                targetRow.add(line)
            } else {
                rows.add(mutableListOf(line))
            }
        }

        val logicalLines = rows.map { row ->
            row.sortedBy { it.left }.joinToString(" ") { it.text.trim() }.trim()
        }.filter { it.isNotBlank() }

        return parseFromLines(logicalLines, imagePath, fallbackEpochMs)
    }

    fun parseFromText(
        rawText: String,
        imagePath: String? = null,
        fallbackEpochMs: Long = System.currentTimeMillis()
    ): ParsedReceiptDraft {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        return parseFromLines(lines, imagePath, fallbackEpochMs)
    }

    fun parseFromLines(
        lines: List<String>,
        imagePath: String? = null,
        fallbackEpochMs: Long = System.currentTimeMillis()
    ): ParsedReceiptDraft {
        val rawText = lines.joinToString("\n")
        val merchantIndex = findMerchantLineIndex(lines)
        val merchantName = if (merchantIndex >= 0) {
            toTitleCaseIfAllCaps(lines[merchantIndex].trim())
        } else {
            "Scanned Receipt"
        }
        val purchasedAtEpochMs = extractDateEpochMs(lines) ?: fallbackEpochMs
        val printedTotalCents = extractPrintedTotalCents(lines)

        val parsedItems = mutableListOf<LineItem>()
        val pendingNameBuffer = mutableListOf<String>()
        var inFooter = false

        for ((index, rawLine) in lines.withIndex()) {
            if (index == merchantIndex) continue

            val cleanedLine = rawLine.replace(Regex("""\s+"""), " ").trim()
            if (cleanedLine.isBlank()) continue
            if (cleanedLine.all { it == '-' || it == '=' || it == '_' || it == '*' || it == ' ' }) {
                continue
            }

            val lower = cleanedLine.lowercase()
            if (footerBoundaryKeywords.any { lower.contains(it) } ||
                Regex("""\btotal\b""").containsMatchIn(lower)
            ) {
                inFooter = true
                pendingNameBuffer.clear()
                continue
            }
            if (inFooter) continue

            if (shouldIgnoreLine(cleanedLine)) {
                pendingNameBuffer.clear()
                continue
            }
            if (isDateLine(cleanedLine)) {
                pendingNameBuffer.clear()
                continue
            }

            val priceMatch = trailingPriceRegex.find(cleanedLine)
            if (priceMatch == null) {
                // No trailing price: buffer as potential multi-line product name if it has real letters
                val stripped = cleanItemName(cleanedLine)
                if (stripped.length >= 2 && stripped.any { it.isLetter() } && !isUnitOrWeightExpression(cleanedLine)) {
                    // Avoid buffering address/cashier lines before items start
                    if (!looksLikeHeaderNoise(cleanedLine)) {
                        pendingNameBuffer.add(stripped)
                        if (pendingNameBuffer.size > 2) {
                            pendingNameBuffer.removeAt(0)
                        }
                    }
                }
                continue
            }

            val priceStr = priceMatch.groupValues[1].replace(",", "")
            val signedAmountCents = ((priceStr.toDoubleOrNull() ?: continue) * 100.0).roundToLong()

            // Handle per-item discount line like "01 5.50 -1.50" right below an item
            if (signedAmountCents < 0L) {
                if (parsedItems.isNotEmpty()) {
                    val lastIdx = parsedItems.lastIndex
                    val lastItem = parsedItems[lastIdx]
                    val adjusted = (lastItem.amountCents + signedAmountCents).coerceAtLeast(0L)
                    parsedItems[lastIdx] = lastItem.copy(amountCents = adjusted)
                }
                pendingNameBuffer.clear()
                continue
            }

            if (signedAmountCents == 0L || signedAmountCents > 500_000L) {
                pendingNameBuffer.clear()
                continue
            }

            var namePart = cleanedLine.substring(0, priceMatch.range.first).trim()
            var quantity = 1

            val isUnitDetailLine = namePart.isBlank() || isUnitOrWeightExpression(namePart)
            if (isUnitDetailLine) {
                if (pendingNameBuffer.isNotEmpty()) {
                    val resolvedName = cleanItemName(pendingNameBuffer.joinToString(" "))
                    pendingNameBuffer.clear()
                    if (resolvedName.length >= 2) {
                        val normalizedName = toTitleCaseIfAllCaps(resolvedName)
                        val category = ItemCategorizer.categorize(normalizedName, merchantName)
                        parsedItems.add(
                            LineItem(
                                name = normalizedName,
                                category = category,
                                amountCents = signedAmountCents,
                                quantity = 1
                            )
                        )
                    }
                }
                // If pendingNameBuffer is empty (e.g. previous line "FRESH CUT RM6.90" already parsed), skip orphan SKU/unit line
                continue
            }

            // If this line has a valid product name + price on the same line, clear any stale buffer
            pendingNameBuffer.clear()

            leadingQtyRegex.find(namePart)?.let { qtyMatch ->
                quantity = qtyMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 99) ?: 1
                namePart = namePart.removeRange(qtyMatch.range).trim()
            }
            trailingQtyRegex.find(namePart)?.let { qtyMatch ->
                quantity = qtyMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 99) ?: 1
                namePart = namePart.removeRange(qtyMatch.range).trim()
            }

            val cleanedName = cleanItemName(namePart)
            if (cleanedName.length < 2 || cleanedName.all { it.isDigit() || !it.isLetterOrDigit() }) {
                continue
            }

            val normalizedName = toTitleCaseIfAllCaps(cleanedName)
            val category = ItemCategorizer.categorize(normalizedName, merchantName)

            parsedItems.add(
                LineItem(
                    name = normalizedName,
                    category = category,
                    amountCents = signedAmountCents,
                    quantity = quantity
                )
            )
        }

        return ParsedReceiptDraft(
            merchantName = merchantName,
            purchasedAtEpochMs = purchasedAtEpochMs,
            items = parsedItems,
            rawText = rawText,
            imagePath = imagePath,
            printedTotalCents = printedTotalCents
        )
    }

    private fun cleanItemName(raw: String): String {
        var s = raw
            .replace(leadingSkuRegex, "")
            .replace(inlineSkuRegex, "")
            .replace(originParenRegex, "")
            .replace(inlinePriceRegex, "")
            .replace(weightVolumeRegex, "")
            .replace(trailingCodeRegex, "")
            .replace(Regex("""\s*-\s*"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', ':', '.', '*', '@', '/')
        // Run trailing code cleanup once more in case removing weight exposed a trailing code
        s = s.replace(trailingCodeRegex, "").trim(' ', '-', ':', '.', '*', '@', '/')
        return s
    }

    private fun extractPrintedTotalCents(lines: List<String>): Long? {
        var subTotalCents: Long? = null
        var grandTotalCents: Long? = null

        for (line in lines) {
            val lower = line.lowercase()
            val match = trailingPriceRegex.find(line) ?: continue
            val value = ((match.groupValues[1].replace(",", "").toDoubleOrNull() ?: continue) * 100.0).roundToLong()
            if (value <= 0L) continue

            if (lower.contains("subtotal") || lower.contains("sub total") || lower.contains("sub-total")) {
                subTotalCents = value
            } else if (Regex("""\b(?:grand\s+)?total\b""").containsMatchIn(lower) && !lower.contains("item")) {
                grandTotalCents = value
            }
        }
        return grandTotalCents ?: subTotalCents
    }

    private fun isUnitOrWeightExpression(text: String): Boolean {
        val withoutSku = text.replace(leadingSkuRegex, "").replace(inlineSkuRegex, "").trim()
        val compact = withoutSku.replace(Regex("""\s+"""), "")
        if (compact.isEmpty()) return true
        if (unitExpressionRegex.matches(withoutSku)) return true

        val lower = withoutSku.lowercase()
        val hasMultiplicationOrAt = lower.contains("x") || lower.contains("*") || lower.contains("@")
        val hasUnitToken = Regex("""(?:kg|g|ml|lb|oz|pc|pcs|unit|pack|/kg|/g|/lb|/unit|rm|\$)""").containsMatchIn(lower)
        val hasDigit = withoutSku.any { it.isDigit() }
        return hasDigit && (hasMultiplicationOrAt || hasUnitToken) && withoutSku.count { it.isLetter() } <= 10
    }

    private fun looksLikeHeaderNoise(line: String): Boolean {
        val lower = line.lowercase()
        if (Regex("""^\d{3,6}\s*\(""").containsMatchIn(line)) return true // e.g. 100001(CASHIER A)
        if (Regex("""^\d{5}\s+[A-Za-z]""").containsMatchIn(line)) return true // postal code address
        if (lower.startsWith("g-") || lower.contains("sdn bhd")) return true
        return false
    }

    private fun findMerchantLineIndex(lines: List<String>): Int {
        for (i in 0 until minOf(5, lines.size)) {
            val clean = lines[i].trim()
            if (clean.length < 3) continue
            val lower = clean.lowercase()
            if (ignoreLineKeywords.any { lower.contains(it) }) continue
            if (trailingPriceRegex.containsMatchIn(clean)) continue
            if (isDateLine(clean)) continue
            if (clean.count { it.isLetter() } >= 3) {
                return i
            }
        }
        return -1
    }

    private fun isDateLine(line: String): Boolean {
        return datePatterns.any { (regex, _) -> regex.containsMatchIn(line) }
    }

    private fun extractDateEpochMs(lines: List<String>): Long? {
        for (line in lines) {
            for ((regex, kind) in datePatterns) {
                val match = regex.find(line) ?: continue
                val date = runCatching {
                    when (kind) {
                        "ymd" -> LocalDate.of(
                            match.groupValues[1].toInt(),
                            match.groupValues[2].toInt(),
                            match.groupValues[3].toInt()
                        )
                        "dmy" -> LocalDate.of(
                            match.groupValues[3].toInt(),
                            match.groupValues[2].toInt(),
                            match.groupValues[1].toInt()
                        )
                        "dMy" -> {
                            val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
                            val normalizedMonth = match.groupValues[2].take(3).lowercase()
                                .replaceFirstChar { it.uppercaseChar() }
                            LocalDate.parse("${match.groupValues[1]} $normalizedMonth ${match.groupValues[3]}", formatter)
                        }
                        else -> null
                    }
                }.getOrNull()

                if (date != null && date.year in 2020..2035) {
                    return date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
            }
        }
        return null
    }

    private fun shouldIgnoreLine(line: String): Boolean {
        val lower = line.lowercase()
        return ignoreLineKeywords.any { keyword ->
            if (keyword.contains(" ") || keyword.contains(".") || keyword.contains(":")) {
                lower.contains(keyword)
            } else {
                Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(lower)
            }
        }
    }

    private fun toTitleCaseIfAllCaps(input: String): String {
        val letters = input.filter { it.isLetter() }
        if (letters.isEmpty()) return input
        val isMostlyUpper = letters.count { it.isUpperCase() } >= (letters.length * 0.8)
        if (!isMostlyUpper) return input
        return input.lowercase().split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
    }
}
