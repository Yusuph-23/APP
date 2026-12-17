package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import com.example.domain.MoneyFormatters
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.IncomeExpenseTrendChart
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientMid
import com.example.ui.theme.HeroGradientStart
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.MonetaryHeroStyle
import com.example.ui.theme.MonetaryMediumStyle
import com.example.ui.theme.MonetarySmallStyle
import com.example.ui.viewmodel.CategoryBudgetProgress
import com.example.ui.viewmodel.VaultUiState

@Composable
fun DashboardScreen(
    uiState: VaultUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenSecuritySheet: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenSetOverallBudget: () -> Unit,
    onOpenNewTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onNavigateToLedger: () -> Unit,
    onNavigateToTrends: () -> Unit,
    onNavigateToPlanning: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current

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
            // Top Brand & Vault Status Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenSecuritySheet)
                                .testTag("security_status_button"),
                            shape = RoundedCornerShape(50),
                            color = ledgerColors.incomeContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = stringResource(R.string.cd_security_status),
                                    tint = ledgerColors.income,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.badge_encrypted_offline),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ledgerColors.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier.testTag("privacy_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.hideBalances) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = "Toggle balance visibility",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Month Switcher
            item {
                MonthSelectorBar(
                    yearMonth = uiState.selectedYearMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
            }

            // Hero Net Balance & Cashflow Card
            item {
                HeroCashflowCard(
                    netCents = uiState.monthlyNetCents,
                    incomeCents = uiState.monthlyIncomeCents,
                    expenseCents = uiState.monthlyExpenseCents,
                    savingsRatePercent = uiState.savingsRatePercent,
                    currencyCode = uiState.currencyCode,
                    hideBalances = uiState.hideBalances
                )
            }

            // Monthly Budget Summary Card
            item {
                MonthlyBudgetSummaryCard(
                    uiState = uiState,
                    onSetOverallBudget = onOpenSetOverallBudget,
                    onManageBudgets = onNavigateToPlanning
                )
            }

            // Spending & Earning Trend Preview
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
                            Column {
                                Text(
                                    text = "6-Month Cashflow Trend",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Tap any month bar to inspect",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onNavigateToTrends,
                                modifier = Modifier.testTag("view_full_trends_button")
                            ) {
                                Text("Full Charts")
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

            // Recent Activity Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (uiState.recentTransactions.isNotEmpty()) {
                        TextButton(
                            onClick = onNavigateToLedger,
                            modifier = Modifier.testTag("see_all_ledger_button")
                        ) {
                            Text("See All")
                        }
                    }
                }
            }

            if (uiState.recentTransactions.isEmpty()) {
                item {
                    EmptyVaultCard(
                        title = "Your encrypted ledger is ready",
                        subtitle = "Record earnings from salary, freelance, or dividends and track monthly expenses safely offline.",
                        actionLabel = "Record First Entry",
                        onAction = onOpenNewTransaction
                    )
                }
            } else {
                items(
                    items = uiState.recentTransactions,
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

@Composable
private fun HeroCashflowCard(
    netCents: Long,
    incomeCents: Long,
    expenseCents: Long,
    savingsRatePercent: Int,
    currencyCode: String,
    hideBalances: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd)
                    )
                )
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monthly Net Cashflow",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    if (incomeCents > 0L) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Saved $savingsRatePercent%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD8F3E5),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = MoneyFormatters.formatCents(
                        cents = netCents,
                        currencyCode = currencyCode,
                        hidden = hideBalances,
                        showPlusSign = netCents > 0
                    ),
                    style = MonetaryHeroStyle,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF6CE0A3).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDownward,
                                    contentDescription = "Earnings",
                                    tint = Color(0xFF8FF0BC),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Earnings",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = MoneyFormatters.formatCents(incomeCents, currencyCode, hideBalances),
                                    style = MonetarySmallStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF8A7A).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = "Expenses",
                                    tint = Color(0xFFFFADA1),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Expenses",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = MoneyFormatters.formatCents(expenseCents, currencyCode, hideBalances),
                                    style = MonetarySmallStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyBudgetSummaryCard(
    uiState: VaultUiState,
    onSetOverallBudget: () -> Unit,
    onManageBudgets: () -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val budget = uiState.overallBudgetCents

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Budget Summary",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (budget != null) {
                            "Tracking spend against monthly target"
                        } else {
                            "Set a monthly cap to monitor pacing"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onSetOverallBudget,
                    modifier = Modifier.testTag("edit_overall_budget_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit monthly budget",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (budget != null && budget > 0L) {
                val rawRatio = (uiState.monthlyExpenseCents.toFloat() / budget.toFloat()).coerceIn(0f, 1.5f)
                val animatedProgress by animateFloatAsState(
                    targetValue = rawRatio.coerceIn(0f, 1f),
                    animationSpec = tween(550),
                    label = "budget_progress"
                )
                val barColor = when {
                    rawRatio >= 0.95f -> ledgerColors.expense
                    rawRatio >= 0.75f -> ledgerColors.warning
                    else -> ledgerColors.income
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${MoneyFormatters.formatCents(uiState.monthlyExpenseCents, uiState.currencyCode, uiState.hideBalances)} spent",
                        style = MonetaryMediumStyle,
                        color = barColor
                    )
                    Text(
                        text = "of ${MoneyFormatters.formatCents(budget, uiState.currencyCode, uiState.hideBalances)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(10.dp))

                val remaining = uiState.remainingBudgetCents ?: 0L
                val daily = uiState.dailyAllowanceCents
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (remaining >= 0L) {
                            "${MoneyFormatters.formatCents(remaining, uiState.currencyCode, uiState.hideBalances)} remaining"
                        } else {
                            "${MoneyFormatters.formatCents(-remaining, uiState.currencyCode, uiState.hideBalances)} over budget"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (remaining >= 0L) ledgerColors.income else ledgerColors.expense,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (daily != null && daily > 0L) {
                        Text(
                            text = "${MoneyFormatters.formatCents(daily, uiState.currencyCode, uiState.hideBalances)}/day left",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = onSetOverallBudget)
                        .testTag("set_monthly_budget_banner"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap to set a monthly spending budget",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Set Target",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (uiState.categoryBudgets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                uiState.categoryBudgets.take(3).forEach { catBudget ->
                    CategoryBudgetMiniRow(
                        item = catBudget,
                        currencyCode = uiState.currencyCode,
                        hideBalances = uiState.hideBalances
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                TextButton(
                    onClick = onManageBudgets,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Manage Category Budgets")
                }
            }
        }
    }
}

@Composable
private fun CategoryBudgetMiniRow(
    item: CategoryBudgetProgress,
    currencyCode: String,
    hideBalances: Boolean
) {
    val ledgerColors = LocalLedgerColors.current
    val color = when {
        item.ratio >= 0.95f -> ledgerColors.expense
        item.ratio >= 0.75f -> ledgerColors.warning
        else -> ledgerColors.income
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.category,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${MoneyFormatters.formatCents(item.spentCents, currencyCode, hideBalances)} / ${MoneyFormatters.formatCents(item.limitCents, currencyCode, hideBalances)}",
                style = MonetarySmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { item.ratio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            strokeCap = StrokeCap.Round
        )
    }
}
