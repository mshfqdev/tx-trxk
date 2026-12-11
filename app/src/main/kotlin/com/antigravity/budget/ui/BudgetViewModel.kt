package com.antigravity.budget.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antigravity.budget.data.BudgetRepository
import com.antigravity.budget.data.SqliteBudgetRepository
import com.antigravity.budget.domain.CategorySummary
import com.antigravity.budget.domain.DaySummary
import com.antigravity.budget.domain.InsightsSummary
import com.antigravity.budget.domain.MonthOverviewStats
import com.antigravity.budget.domain.MonthSummary
import com.antigravity.budget.domain.ReceiptSummary
import com.antigravity.budget.domain.SpendingAggregator
import com.antigravity.budget.domain.WeekSummary
import com.antigravity.budget.model.BudgetSettings
import com.antigravity.budget.model.ItemFilter
import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.ParsedReceiptDraft
import com.antigravity.budget.model.Receipt
import com.antigravity.budget.model.SpendCategory
import com.antigravity.budget.model.SpendGroup
import com.antigravity.budget.model.SummaryFilter
import com.antigravity.budget.model.ThemeMode
import com.antigravity.budget.model.TimeRangeFilter
import com.antigravity.budget.ocr.ReceiptOcrEngine
import com.antigravity.budget.ocr.ReceiptParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

enum class NavTab(val label: String) {
    OVERVIEW("Overview"),
    SEARCH("Search"),
    SCAN("Scan"),
    INSIGHTS("Insights"),
    SETTINGS("Settings")
}

data class ReceiptEditorState(
    val existingReceiptId: Long? = null,
    val merchantName: String = "",
    val purchasedAtEpochMs: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val items: List<LineItem> = emptyList(),
    val rawOcrText: String = "",
    val printedTotalCents: Long? = null
)

data class BudgetUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedTimeRange: TimeRangeFilter = TimeRangeFilter.THIS_MONTH,
    val selectedItemFilter: ItemFilter = ItemFilter.All,
    val settings: BudgetSettings = BudgetSettings(),
    val overview: MonthOverviewStats = SpendingAggregator.computeMonthOverview(emptyList(), YearMonth.now()),
    val insights: InsightsSummary = InsightsSummary(),
    val recentReceipts: List<Receipt> = emptyList(),
    val allReceipts: List<Receipt> = emptyList(),
    val isScanning: Boolean = false,
    val scanError: String? = null,
    val editorState: ReceiptEditorState? = null
)

class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BudgetRepository = SqliteBudgetRepository(application)
    private val ocrEngine = ReceiptOcrEngine(application)

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedTimeRange = MutableStateFlow(TimeRangeFilter.THIS_MONTH)
    private val selectedItemFilter = MutableStateFlow<ItemFilter>(ItemFilter.All)
    private val isScanning = MutableStateFlow(false)
    private val scanError = MutableStateFlow<String?>(null)
    private val editorState = MutableStateFlow<ReceiptEditorState?>(null)

    private data class SelectionParams(
        val month: YearMonth,
        val timeRange: TimeRangeFilter,
        val itemFilter: ItemFilter,
        val scanning: Boolean,
        val error: String?,
        val editor: ReceiptEditorState?
    )

    private val selectionParams = combine(
        selectedMonth,
        selectedTimeRange,
        selectedItemFilter,
        isScanning,
        scanError,
        editorState
    ) { values ->
        SelectionParams(
            month = values[0] as YearMonth,
            timeRange = values[1] as TimeRangeFilter,
            itemFilter = values[2] as ItemFilter,
            scanning = values[3] as Boolean,
            error = values[4] as String?,
            editor = values[5] as ReceiptEditorState?
        )
    }

    val uiState: StateFlow<BudgetUiState> = combine(
        repository.observeReceipts(),
        repository.observeSettings(),
        selectionParams
    ) { receipts, settings, params ->
        val month = params.month
        BudgetUiState(
            selectedMonth = month,
            selectedTimeRange = params.timeRange,
            selectedItemFilter = params.itemFilter,
            settings = settings,
            overview = SpendingAggregator.computeMonthOverview(receipts, month),
            insights = SpendingAggregator.summarizeInsights(
                receipts = receipts,
                timeRange = params.timeRange,
                itemFilter = params.itemFilter,
                anchorMonth = month
            ),
            recentReceipts = SpendingAggregator.filterReceiptsByMonth(receipts, month).take(8),
            allReceipts = receipts,
            isScanning = params.scanning,
            scanError = params.error,
            editorState = params.editor
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetUiState()
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    fun selectMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    fun setTimeRange(range: TimeRangeFilter) {
        selectedTimeRange.value = range
    }

    fun setItemFilter(filter: ItemFilter) {
        selectedItemFilter.value = filter
    }

    fun clearScanError() {
        scanError.value = null
    }

    fun scanReceiptUri(uri: Uri, savedImagePath: String? = null) {
        viewModelScope.launch {
            isScanning.value = true
            scanError.value = null
            try {
                val draft: ParsedReceiptDraft = withContext(Dispatchers.Default) {
                    ocrEngine.recognizeFromUri(uri, savedImagePath)
                }
                val initialItems = draft.items.ifEmpty {
                    listOf(
                        LineItem(
                            name = "Item 1",
                            category = SpendCategory.OTHER,
                            amountCents = 0L
                        )
                    )
                }
                editorState.value = ReceiptEditorState(
                    merchantName = draft.merchantName,
                    purchasedAtEpochMs = draft.purchasedAtEpochMs,
                    imagePath = draft.imagePath,
                    items = initialItems,
                    rawOcrText = draft.rawText,
                    printedTotalCents = draft.printedTotalCents
                )
            } catch (e: Exception) {
                scanError.value = "Could not read receipt text: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                isScanning.value = false
            }
        }
    }

    fun trySampleReceiptScan() {
        val sampleOcr = """
            SUNRISE FRESH MARKET
            2026-11-28
            FREE RANGE CHICKEN BREAST     14.80
            ATLANTIC SALMON FILLET        22.50
            BABY SPINACH 250G              4.20
            HONEYCRISP APPLES              7.90
            JASMINE RICE 5KG              16.90
            DARK CHOCOLATE 70%             5.80
            OAT MILK BARISTA 1L            5.40
            SUBTOTAL                      77.50
            TOTAL                         77.50
        """.trimIndent()
        val draft = ReceiptParser.parseFromText(sampleOcr)
        editorState.value = ReceiptEditorState(
            merchantName = draft.merchantName,
            purchasedAtEpochMs = System.currentTimeMillis(),
            items = draft.items,
            rawOcrText = draft.rawText,
            printedTotalCents = draft.printedTotalCents
        )
    }

    fun openManualEntry() {
        editorState.value = ReceiptEditorState(
            merchantName = "",
            purchasedAtEpochMs = System.currentTimeMillis(),
            items = listOf(
                LineItem(name = "", category = SpendCategory.FRESH_GROCERIES, amountCents = 0L)
            )
        )
    }

    fun openExistingReceipt(receipt: Receipt) {
        editorState.value = ReceiptEditorState(
            existingReceiptId = receipt.id,
            merchantName = receipt.merchantName,
            purchasedAtEpochMs = receipt.purchasedAtEpochMs,
            imagePath = receipt.imagePath,
            items = receipt.items
        )
    }

    fun dismissEditor() {
        editorState.value = null
    }

    fun saveEditedReceipt(
        merchantName: String,
        purchasedAtEpochMs: Long,
        items: List<LineItem>
    ) {
        val current = editorState.value ?: return
        val cleanedItems = items.filter { it.name.isNotBlank() && it.amountCents > 0L }
        if (cleanedItems.isEmpty()) return

        val receipt = Receipt(
            id = current.existingReceiptId ?: 0L,
            merchantName = merchantName.ifBlank { "Receipt" },
            purchasedAtEpochMs = purchasedAtEpochMs,
            imagePath = current.imagePath,
            items = cleanedItems
        )

        viewModelScope.launch {
            if (current.existingReceiptId != null && current.existingReceiptId > 0L) {
                repository.updateReceipt(receipt)
            } else {
                repository.saveReceipt(receipt)
            }
            val receiptMonth = YearMonth.from(
                Instant.ofEpochMilli(purchasedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
            )
            selectedMonth.value = receiptMonth
            editorState.value = null
        }
    }

    fun deleteReceipt(receiptId: Long) {
        viewModelScope.launch {
            repository.deleteReceipt(receiptId)
            editorState.value = null
        }
    }

    fun updateMonthlyBudget(cents: Long) {
        val current = uiState.value.settings
        viewModelScope.launch {
            repository.updateSettings(current.copy(monthlyBudgetCents = cents.coerceAtLeast(100L)))
        }
    }

    fun updateCurrency(symbol: String) {
        val current = uiState.value.settings
        viewModelScope.launch {
            repository.updateSettings(current.copy(currencySymbol = symbol))
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        val current = uiState.value.settings
        viewModelScope.launch {
            repository.updateSettings(current.copy(themeMode = mode))
        }
    }

    fun loadSampleMonthData() {
        viewModelScope.launch {
            repository.seedSampleData()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
        }
    }
}
