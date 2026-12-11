package com.antigravity.budget.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.antigravity.budget.model.Receipt
import com.antigravity.budget.ui.BudgetUiState
import com.antigravity.budget.ui.components.BentoCard
import com.antigravity.budget.ui.components.CategoryBadge
import com.antigravity.budget.ui.components.formatCurrency
import com.antigravity.budget.ui.components.formatShortDate
import com.antigravity.budget.ui.theme.AntigravityTheme
import java.util.Locale

@Composable
fun SearchScreen(
    state: BudgetUiState,
    onReceiptClick: (Receipt) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AntigravityTheme.colors
    val currency = state.settings.currencySymbol
    var query by rememberSaveable { mutableStateOf("") }

    val allReceipts = state.allReceipts
    val normalizedQuery = query.trim().lowercase()

    val matchingReceipts = if (normalizedQuery.isEmpty()) {
        allReceipts.take(5)
    } else {
        allReceipts.filter { receipt ->
            val receiptTotalStr = String.format(Locale.US, "%.2f", receipt.totalCents / 100.0)
            val matchesMerchant = receipt.merchantName.lowercase().contains(normalizedQuery)
            val matchesNotes = receipt.notes.lowercase().contains(normalizedQuery)
            val matchesTotal = receiptTotalStr.contains(normalizedQuery) ||
                formatCurrency(receipt.totalCents, currency).lowercase().contains(normalizedQuery)
            val matchesItem = receipt.items.any { item ->
                val itemPriceStr = String.format(Locale.US, "%.2f", item.amountCents / 100.0)
                item.name.lowercase().contains(normalizedQuery) ||
                    item.category.displayName.lowercase().contains(normalizedQuery) ||
                    itemPriceStr.contains(normalizedQuery)
            }
            matchesMerchant || matchesNotes || matchesTotal || matchesItem
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Search",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Shop, receipt, item, or price (e.g. 14.80)") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                text = "${matchingReceipts.size} RECEIPT(S)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }

        if (matchingReceipts.isEmpty()) {
            item {
                BentoCard {
                    Text(
                        text = "No matching receipts",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try searching another shop name, item, or price.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(matchingReceipts, key = { it.id }) { receipt ->
                val matchingItems = if (normalizedQuery.isEmpty()) {
                    receipt.items.take(3)
                } else {
                    receipt.items.filter { item ->
                        val itemPriceStr = String.format(Locale.US, "%.2f", item.amountCents / 100.0)
                        item.name.lowercase().contains(normalizedQuery) ||
                            item.category.displayName.lowercase().contains(normalizedQuery) ||
                            itemPriceStr.contains(normalizedQuery)
                    }.ifEmpty { receipt.items.take(2) }
                }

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
                            Text(
                                text = "${formatShortDate(receipt.purchasedAtEpochMs)} · ${receipt.items.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatCurrency(receipt.totalCents, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }

                    if (matchingItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.border, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchingItems.take(3).forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryBadge(category = item.category, compact = true)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatCurrency(item.amountCents, currency),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
