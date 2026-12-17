package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionType
import com.example.domain.DateUtils
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.IncomeExpenseTrendChart
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SpendingPaceChart
import com.example.ui.viewmodel.VaultUiState

@Composable
fun TrendsScreen(
    uiState: VaultUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectTrendWindow: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var breakdownType by remember { mutableStateOf(TransactionType.EXPENSE) }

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
                        text = "Spending & Earning Trends",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Visualize cashflow, pace, and category distributions",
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

            // Chart 1: Multi-Month Cashflow Trend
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
                                text = "Cashflow Over Time",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 6, 12).forEach { count ->
                                    FilterChip(
                                        selected = uiState.trendMonthsCount == count,
                                        onClick = { onSelectTrendWindow(count) },
                                        label = { Text("${count}M") },
                                        modifier = Modifier.testTag("trend_window_${count}m")
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        IncomeExpenseTrendChart(
                            points = uiState.monthlyTrendPoints,
                            currencyCode = uiState.currencyCode,
                            hideBalances = uiState.hideBalances
                        )
                    }
                }
            }

            // Chart 2: Daily Spending Pace vs Budget
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Daily Spending Pace",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Cumulative expenses in ${DateUtils.formatYearMonthFull(uiState.selectedYearMonth)} vs. budget ceiling",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SpendingPaceChart(
                            dailyPoints = uiState.dailyCumulativeSpend,
                            overallBudgetCents = uiState.overallBudgetCents,
                            currencyCode = uiState.currencyCode,
                            hideBalances = uiState.hideBalances
                        )
                    }
                }
            }

            // Chart 3: Category / Source Breakdown Donut
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Breakdown by Source & Category",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SegmentedButton(
                                selected = breakdownType == TransactionType.EXPENSE,
                                onClick = { breakdownType = TransactionType.EXPENSE },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("donut_expenses_tab")
                            ) {
                                Text("Expenses")
                            }
                            SegmentedButton(
                                selected = breakdownType == TransactionType.INCOME,
                                onClick = { breakdownType = TransactionType.INCOME },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("donut_earnings_tab")
                            ) {
                                Text("Earnings")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val slices = if (breakdownType == TransactionType.EXPENSE) {
                            uiState.expenseBreakdown
                        } else {
                            uiState.incomeBreakdown
                        }
                        CategoryDonutChart(
                            slices = slices,
                            currencyCode = uiState.currencyCode,
                            hideBalances = uiState.hideBalances,
                            emptyMessage = if (breakdownType == TransactionType.EXPENSE) {
                                "No expenses recorded for ${DateUtils.formatYearMonthFull(uiState.selectedYearMonth)}."
                            } else {
                                "No earnings recorded for ${DateUtils.formatYearMonthFull(uiState.selectedYearMonth)}."
                            }
                        )
                    }
                }
            }
        }
    }
}
