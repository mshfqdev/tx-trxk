package com.antigravity.budget.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.antigravity.budget.model.LineItem
import com.antigravity.budget.model.SpendCategory
import com.antigravity.budget.ui.ReceiptEditorState
import com.antigravity.budget.ui.components.CategoryBadge
import com.antigravity.budget.ui.components.formatCurrency
import com.antigravity.budget.ui.components.formatShortDate
import com.antigravity.budget.ui.theme.AntigravityTheme
import kotlin.math.roundToLong

private data class EditableItemRow(
    val id: Long,
    val name: String,
    val category: SpendCategory,
    val priceText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptReviewSheet(
    editorState: ReceiptEditorState,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (merchantName: String, purchasedAtEpochMs: Long, items: List<LineItem>) -> Unit,
    onDeleteReceipt: (Long) -> Unit
) {
    val colors = AntigravityTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var merchantName by remember(editorState) { mutableStateOf(editorState.merchantName) }
    val purchasedAt by remember(editorState) { mutableStateOf(editorState.purchasedAtEpochMs) }

    val rows = remember(editorState) {
        mutableStateListOf<EditableItemRow>().apply {
            editorState.items.forEachIndexed { idx, item ->
                add(
                    EditableItemRow(
                        id = if (item.id > 0L) item.id else (idx + 1).toLong(),
                        name = item.name,
                        category = item.category,
                        priceText = if (item.amountCents > 0L) {
                            String.format(java.util.Locale.US, "%.2f", item.amountCents / 100.0)
                        } else ""
                    )
                )
            }
        }
    }

    val totalCents = rows.sumOf { row ->
        ((row.priceText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (editorState.existingReceiptId != null) "Edit Receipt" else "Review Scanned Items",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = formatShortDate(purchasedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = merchantName,
                onValueChange = { merchantName = it },
                label = { Text("Merchant / Store") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(rows) { index, row ->
                    EditableItemCard(
                        row = row,
                        currencySymbol = currencySymbol,
                        onUpdate = { updated -> rows[index] = updated },
                        onDelete = { if (rows.size > 1) rows.removeAt(index) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = {
                    val nextId = (rows.maxOfOrNull { it.id } ?: 0L) + 1L
                    rows.add(
                        EditableItemRow(
                            id = nextId,
                            name = "",
                            category = SpendCategory.FRESH_GROCERIES,
                            priceText = ""
                        )
                    )
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Item")
            }

            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Receipt Total",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary
                    )
                    val printed = editorState.printedTotalCents
                    if (printed != null && printed > 0L) {
                        val diff = kotlin.math.abs(totalCents - printed)
                        val isMatch = diff <= 5L
                        Text(
                            text = if (isMatch) {
                                "Verified against receipt (${formatCurrency(printed, currencySymbol)})"
                            } else {
                                "Receipt total: ${formatCurrency(printed, currencySymbol)} · diff ${formatCurrency(diff, currencySymbol)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isMatch) colors.positive else colors.warning
                        )
                    }
                }
                Text(
                    text = formatCurrency(totalCents, currencySymbol),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editorState.existingReceiptId != null) {
                    OutlinedButton(
                        onClick = { onDeleteReceipt(editorState.existingReceiptId) },
                        modifier = Modifier.weight(0.4f)
                    ) {
                        Text("Delete", color = colors.danger)
                    }
                }
                Button(
                    onClick = {
                        val lineItems = rows.mapNotNull { r ->
                            val cents = ((r.priceText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
                            if (r.name.isBlank() || cents <= 0L) null
                            else LineItem(
                                name = r.name.trim(),
                                category = r.category,
                                amountCents = cents
                            )
                        }
                        onSave(merchantName, purchasedAt, lineItems)
                    },
                    enabled = rows.any {
                        it.name.isNotBlank() && ((it.priceText.toDoubleOrNull() ?: 0.0) > 0.0)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Receipt")
                }
            }
        }
    }
}

@Composable
private fun EditableItemCard(
    row: EditableItemRow,
    currencySymbol: String,
    onUpdate: (EditableItemRow) -> Unit,
    onDelete: () -> Unit
) {
    val colors = AntigravityTheme.colors
    var categoryExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = row.name,
                onValueChange = { onUpdate(row.copy(name = it)) },
                label = { Text("Item") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = row.priceText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("""^\d{0,5}(\.\d{0,2})?$"""))) {
                        onUpdate(row.copy(priceText = input))
                    }
                },
                label = { Text(currencySymbol) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(100.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Box(modifier = Modifier.clickable { categoryExpanded = true }) {
                    CategoryBadge(category = row.category)
                }
                DropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    SpendCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.displayName) },
                            onClick = {
                                onUpdate(row.copy(category = cat))
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove item",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
