package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionType
import com.example.domain.DateUtils
import com.example.domain.ExportScope
import com.example.domain.MoneyFormatters
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.MonetaryMediumStyle
import com.example.ui.theme.MonetarySmallStyle
import com.example.ui.viewmodel.VaultUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanningExportScreen(
    uiState: VaultUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEditBudget: (category: String, currentLimitCents: Long?) -> Unit,
    onCopyPreviousMonthBudgets: () -> Unit,
    onSelectExportScope: (ExportScope) -> Unit,
    onSelectExportType: (TransactionType?) -> Unit,
    onSaveCsvToDevice: () -> Unit,
    onShareCsvReport: () -> Unit,
    onOpenAddCustomSource: (TransactionType, Boolean) -> Unit,
    onDeleteCustomSource: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current
    val budgetMap = uiState.categoryBudgets.associateBy { it.category }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Planning & CSV Reports",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Configure monthly budgets and export spreadsheets for offline records",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                MonthSelectorBar(
                    yearMonth = uiState.selectedYearMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
            }

            // Section 1: Monthly Budget Planner
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Budget Plan",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(
                                onClick = onCopyPreviousMonthBudgets,
                                modifier = Modifier.testTag("copy_prev_budgets_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Prev Month")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Overall Monthly Cap row
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    onEditBudget(
                                        MonthlyBudgetEntity.CATEGORY_OVERALL,
                                        uiState.overallBudgetCents
                                    )
                                }
                                .testTag("plan_overall_budget_row"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Overall Monthly Spending Limit",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Master cap for ${DateUtils.formatYearMonthFull(uiState.selectedYearMonth)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = uiState.overallBudgetCents?.let {
                                            MoneyFormatters.formatCents(it, uiState.currencyCode, uiState.hideBalances)
                                        } ?: "Not set",
                                        style = MonetaryMediumStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit overall budget",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Projected Savings Banner
                        if (uiState.overallBudgetCents != null && uiState.monthlyIncomeCents > 0L) {
                            val projectedSavings = uiState.monthlyIncomeCents - uiState.overallBudgetCents
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (projectedSavings >= 0L) {
                                    ledgerColors.incomeContainer
                                } else {
                                    ledgerColors.warningContainer
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Projected Savings (Income - Budget)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = MoneyFormatters.formatCents(
                                            projectedSavings,
                                            uiState.currencyCode,
                                            uiState.hideBalances,
                                            showPlusSign = projectedSavings > 0
                                        ),
                                        style = MonetarySmallStyle,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Category Targets (tap to edit)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        uiState.expenseCategories.forEachIndexed { idx, category ->
                            val existing = budgetMap[category]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onEditBudget(category, existing?.limitCents) }
                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                                    .testTag("category_budget_row_$category"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (existing != null) {
                                        Text(
                                            text = "Spent ${MoneyFormatters.formatCents(existing.spentCents, uiState.currencyCode, uiState.hideBalances)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = existing?.let {
                                        MoneyFormatters.formatCents(it.limitCents, uiState.currencyCode, uiState.hideBalances)
                                    } ?: "Set limit",
                                    style = MonetarySmallStyle,
                                    color = if (existing != null) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            if (idx < uiState.expenseCategories.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            }
                        }
                    }
                }
            }

            // Section 2: CSV Report Export
            item {
                val preview = uiState.exportPreview
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "CSV Report Export",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Generate spreadsheet-ready CSV reports for accounting or backup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Report Range",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportScope.entries.forEach { scope ->
                                FilterChip(
                                    selected = preview.scope == scope,
                                    onClick = { onSelectExportScope(scope) },
                                    label = { Text(scope.label) },
                                    modifier = Modifier.testTag("export_scope_${scope.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = preview.typeFilter == null,
                                onClick = { onSelectExportType(null) },
                                label = { Text("All Entries") }
                            )
                            FilterChip(
                                selected = preview.typeFilter == TransactionType.INCOME,
                                onClick = { onSelectExportType(TransactionType.INCOME) },
                                label = { Text("Earnings") }
                            )
                            FilterChip(
                                selected = preview.typeFilter == TransactionType.EXPENSE,
                                onClick = { onSelectExportType(TransactionType.EXPENSE) },
                                label = { Text("Expenses") }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Included Entries",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${preview.rowCount} rows",
                                        style = MonetarySmallStyle,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Report Earnings",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = MoneyFormatters.formatCents(preview.incomeCents, uiState.currencyCode, uiState.hideBalances),
                                        style = MonetarySmallStyle,
                                        color = ledgerColors.income
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Report Expenses",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = MoneyFormatters.formatCents(preview.expenseCents, uiState.currencyCode, uiState.hideBalances),
                                        style = MonetarySmallStyle,
                                        color = ledgerColors.expense
                                    )
                                }
                                Text(
                                    text = "File: ${preview.suggestedFileName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSaveCsvToDevice,
                                enabled = preview.rowCount > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_csv_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save CSV")
                            }

                            OutlinedButton(
                                onClick = onShareCsvReport,
                                enabled = preview.rowCount > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_csv_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                    }
                }
            }

            // Section 3: Custom Sources & Accounts
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Custom Sources & Accounts",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Personalize your earning streams, expense categories, and accounts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenAddCustomSource(TransactionType.INCOME, false) },
                                modifier = Modifier.testTag("add_income_source_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Earning Source")
                            }
                            OutlinedButton(
                                onClick = { onOpenAddCustomSource(TransactionType.EXPENSE, false) },
                                modifier = Modifier.testTag("add_expense_cat_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Expense Category")
                            }
                            OutlinedButton(
                                onClick = { onOpenAddCustomSource(TransactionType.INCOME, true) },
                                modifier = Modifier.testTag("add_account_origin_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Account")
                            }
                        }

                        if (uiState.customSources.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Your Custom Entries (tap to remove)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.customSources.forEach { src ->
                                    val kind = when {
                                        src.isAccountOrigin -> "Account"
                                        src.type == TransactionType.INCOME -> "Income"
                                        else -> "Expense"
                                    }
                                    InputChip(
                                        selected = false,
                                        onClick = { onDeleteCustomSource(src.id) },
                                        label = { Text("${src.name} ($kind) ×") }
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
