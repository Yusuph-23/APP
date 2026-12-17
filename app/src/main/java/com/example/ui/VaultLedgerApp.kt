package com.example.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.AddCustomSourceDialog
import com.example.ui.components.BudgetAmountDialog
import com.example.ui.components.SecurityAndPreferencesSheet
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.PlanningExportScreen
import com.example.ui.screens.TrendsScreen
import com.example.ui.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_LEDGER = "ledger"
const val ROUTE_TRENDS = "trends"
const val ROUTE_PLANNING = "planning"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    NavDestinationItem(
        route = ROUTE_DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    NavDestinationItem(
        route = ROUTE_LEDGER,
        labelRes = R.string.nav_ledger,
        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_ledger"
    ),
    NavDestinationItem(
        route = ROUTE_TRENDS,
        labelRes = R.string.nav_trends,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_trends"
    ),
    NavDestinationItem(
        route = ROUTE_PLANNING,
        labelRes = R.string.nav_planning,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_planning"
    )
)

@Composable
fun VaultLedgerApp(
    viewModel: VaultViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showSecuritySheet by remember { mutableStateOf(false) }
    var budgetDialogState by remember { mutableStateOf<Pair<String, Long?>?>(null) }
    var customSourceDialogState by remember { mutableStateOf<Pair<TransactionType, Boolean>?>(null) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.writeCsvToUri(uri) { _, message ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val label = stringResource(dest.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = {
                            editingTransaction = null
                            showTransactionSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_transaction_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_add_transaction),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val label = stringResource(dest.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier.padding(innerPadding)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onOpenSecuritySheet = { showSecuritySheet = true },
                            onTogglePrivacy = viewModel::toggleHideBalances,
                            onOpenSetOverallBudget = {
                                budgetDialogState = MonthlyBudgetEntity.CATEGORY_OVERALL to uiState.overallBudgetCents
                            },
                            onOpenNewTransaction = {
                                editingTransaction = null
                                showTransactionSheet = true
                            },
                            onEditTransaction = { tx ->
                                editingTransaction = tx
                                showTransactionSheet = true
                            },
                            onNavigateToLedger = { navigateToTab(ROUTE_LEDGER) },
                            onNavigateToTrends = { navigateToTab(ROUTE_TRENDS) },
                            onNavigateToPlanning = { navigateToTab(ROUTE_PLANNING) }
                        )
                    }

                    composable(ROUTE_LEDGER) {
                        LedgerScreen(
                            uiState = uiState,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onFilterTypeChange = viewModel::setFilterType,
                            onFilterSourceChange = viewModel::setFilterSource,
                            onEditTransaction = { tx ->
                                editingTransaction = tx
                                showTransactionSheet = true
                            },
                            onOpenNewTransaction = {
                                editingTransaction = null
                                showTransactionSheet = true
                            }
                        )
                    }

                    composable(ROUTE_TRENDS) {
                        TrendsScreen(
                            uiState = uiState,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onSelectTrendWindow = viewModel::setTrendMonthsCount
                        )
                    }

                    composable(ROUTE_PLANNING) {
                        PlanningExportScreen(
                            uiState = uiState,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onEditBudget = { category, limitCents ->
                                budgetDialogState = category to limitCents
                            },
                            onCopyPreviousMonthBudgets = {
                                viewModel.copyBudgetsFromPreviousMonth { copiedCount ->
                                    coroutineScope.launch {
                                        val msg = if (copiedCount > 0) {
                                            "Copied $copiedCount budget target(s) from previous month"
                                        } else {
                                            "No budgets found in previous month"
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                            },
                            onSelectExportScope = viewModel::setExportScope,
                            onSelectExportType = viewModel::setExportTypeFilter,
                            onSaveCsvToDevice = {
                                createCsvLauncher.launch(uiState.exportPreview.suggestedFileName)
                            },
                            onShareCsvReport = {
                                viewModel.prepareShareCsvUri { uri, err ->
                                    if (uri != null) {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(
                                                Intent.EXTRA_SUBJECT,
                                                "VaultLedger Financial Report (${uiState.exportPreview.scope.label})"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share CSV Report")
                                        )
                                    } else {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(err ?: "Unable to prepare CSV share")
                                        }
                                    }
                                }
                            },
                            onOpenAddCustomSource = { type, isOrigin ->
                                customSourceDialogState = type to isOrigin
                            },
                            onDeleteCustomSource = viewModel::deleteCustomSource
                        )
                    }
                }
            }
        }
    }

    if (showTransactionSheet) {
        TransactionEditorSheet(
            editingTransaction = editingTransaction,
            initialType = TransactionType.EXPENSE,
            currencyCode = uiState.currencyCode,
            incomeSources = uiState.incomeSources,
            expenseCategories = uiState.expenseCategories,
            accountOrigins = uiState.accountOrigins,
            onSave = { existingId, type, amountCents, categoryOrSource, accountOrigin, note, timestampMillis ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    type = type,
                    amountCents = amountCents,
                    categoryOrSource = categoryOrSource,
                    accountOrigin = accountOrigin,
                    note = note,
                    timestampMillis = timestampMillis
                )
            },
            onDelete = { tx ->
                viewModel.deleteTransaction(tx)
                coroutineScope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "Removed ${tx.categoryOrSource}",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteTransaction()
                    } else {
                        viewModel.clearLastDeleted()
                    }
                }
            },
            onAddCustomSource = viewModel::addCustomSource,
            onDismiss = {
                showTransactionSheet = false
                editingTransaction = null
            }
        )
    }

    if (showSecuritySheet) {
        SecurityAndPreferencesSheet(
            securityStatus = uiState.securityStatus,
            currencyCode = uiState.currencyCode,
            hideBalances = uiState.hideBalances,
            onSelectCurrency = viewModel::setCurrencyCode,
            onToggleHideBalances = viewModel::toggleHideBalances,
            onDismiss = { showSecuritySheet = false }
        )
    }

    budgetDialogState?.let { (category, limitCents) ->
        BudgetAmountDialog(
            yearMonth = uiState.selectedYearMonth,
            category = category,
            currentLimitCents = limitCents,
            currencyCode = uiState.currencyCode,
            onSave = { newLimit ->
                viewModel.saveBudget(category, newLimit)
            },
            onDismiss = { budgetDialogState = null }
        )
    }

    customSourceDialogState?.let { (type, isOrigin) ->
        AddCustomSourceDialog(
            title = when {
                isOrigin -> "Add Account / Origin"
                type == TransactionType.INCOME -> "Add Earning Source"
                else -> "Add Expense Category"
            },
            placeholder = when {
                isOrigin -> "e.g., Business Checking"
                type == TransactionType.INCOME -> "e.g., Consulting"
                else -> "e.g., Insurance"
            },
            onConfirm = { newName ->
                viewModel.addCustomSource(newName, type, isOrigin)
                customSourceDialogState = null
            },
            onDismiss = { customSourceDialogState = null }
        )
    }
}
