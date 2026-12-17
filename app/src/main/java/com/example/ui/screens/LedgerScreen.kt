package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.MoneyFormatters
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.MonetarySmallStyle
import com.example.ui.viewmodel.VaultUiState

@Composable
fun LedgerScreen(
    uiState: VaultUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterTypeChange: (TransactionType?) -> Unit,
    onFilterSourceChange: (String?) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenNewTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current

    val filteredNetCents = uiState.filteredTransactions.sumOf {
        if (it.type == TransactionType.INCOME) it.amountCents else -it.amountCents
    }
    val allAvailableOriginsAndCategories = (
        uiState.filteredTransactions.map { it.categoryOrSource } +
            uiState.filteredTransactions.map { it.accountOrigin }
        ).distinct().sorted()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Encrypted Ledger",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            item {
                MonthSelectorBar(
                    yearMonth = uiState.selectedYearMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
            }

            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search source, account, or note...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ledger_search_input")
                )
            }

            // Filter Chips Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.filterType == null,
                        onClick = { onFilterTypeChange(null) },
                        label = { Text("All") },
                        modifier = Modifier.testTag("filter_all_chip")
                    )
                    FilterChip(
                        selected = uiState.filterType == TransactionType.INCOME,
                        onClick = {
                            onFilterTypeChange(
                                if (uiState.filterType == TransactionType.INCOME) null else TransactionType.INCOME
                            )
                        },
                        label = { Text("Earnings") },
                        modifier = Modifier.testTag("filter_income_chip")
                    )
                    FilterChip(
                        selected = uiState.filterType == TransactionType.EXPENSE,
                        onClick = {
                            onFilterTypeChange(
                                if (uiState.filterType == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                            )
                        },
                        label = { Text("Expenses") },
                        modifier = Modifier.testTag("filter_expense_chip")
                    )
                    if (uiState.filterSource != null) {
                        FilterChip(
                            selected = true,
                            onClick = { onFilterSourceChange(null) },
                            label = { Text("${uiState.filterSource} ×") }
                        )
                    } else {
                        allAvailableOriginsAndCategories.take(6).forEach { tag ->
                            FilterChip(
                                selected = false,
                                onClick = { onFilterSourceChange(tag) },
                                label = { Text(tag) }
                            )
                        }
                    }
                }
            }

            // Summary strip
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.filteredTransactions.size} entries shown",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Net ${MoneyFormatters.formatCents(filteredNetCents, uiState.currencyCode, uiState.hideBalances, showPlusSign = true)}",
                            style = MonetarySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = if (filteredNetCents >= 0L) ledgerColors.income else ledgerColors.expense
                        )
                    }
                }
            }

            if (uiState.groupedTransactions.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    EmptyVaultCard(
                        title = "No matching entries",
                        subtitle = if (uiState.searchQuery.isNotBlank() || uiState.filterType != null || uiState.filterSource != null) {
                            "Try clearing your search or filter chips, or add a new entry for this month."
                        } else {
                            "No earnings or expenses recorded in this month yet."
                        },
                        actionLabel = "Add Entry",
                        onAction = onOpenNewTransaction
                    )
                }
            } else {
                uiState.groupedTransactions.forEach { group ->
                    item(key = "header_${group.dateLabel}") {
                        Text(
                            text = group.dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(
                        items = group.items,
                        key = { it.id }
                    ) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            currencyCode = uiState.currencyCode,
                            hideBalances = uiState.hideBalances,
                            onClick = { onEditTransaction(tx) }
                        )
                    }
                }
            }
        }
    }
}
