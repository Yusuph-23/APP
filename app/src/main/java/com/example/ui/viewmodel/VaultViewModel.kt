package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomSourceEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.VaultDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DefaultSources
import com.example.data.repository.VaultRepository
import com.example.data.security.DatabaseKeyManager
import com.example.data.security.SecurityStatus
import com.example.domain.CsvReportExporter
import com.example.domain.DateUtils
import com.example.domain.ExportScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CategoryBudgetProgress(
    val category: String,
    val limitCents: Long,
    val spentCents: Long
) {
    val ratio: Float get() = if (limitCents > 0) (spentCents.toFloat() / limitCents.toFloat()) else 0f
    val remainingCents: Long get() = limitCents - spentCents
}

data class MonthlyTrendPoint(
    val yearMonth: String,
    val label: String,
    val incomeCents: Long,
    val expenseCents: Long
) {
    val netCents: Long get() = incomeCents - expenseCents
}

data class DailySpendPoint(
    val day: Int,
    val dailyExpenseCents: Long,
    val cumulativeExpenseCents: Long
)

data class BreakdownSlice(
    val label: String,
    val amountCents: Long,
    val percentage: Float
)

data class TransactionGroup(
    val dateLabel: String,
    val items: List<TransactionEntity>
)

data class ExportPreview(
    val scope: ExportScope,
    val typeFilter: TransactionType?,
    val rowCount: Int,
    val incomeCents: Long,
    val expenseCents: Long,
    val suggestedFileName: String
)

data class VaultUiState(
    val selectedYearMonth: String = DateUtils.currentYearMonth(),
    val currencyCode: String = "USD",
    val hideBalances: Boolean = false,
    val securityStatus: SecurityStatus? = null,
    // Monthly summary
    val monthlyIncomeCents: Long = 0L,
    val monthlyExpenseCents: Long = 0L,
    val monthlyNetCents: Long = 0L,
    val savingsRatePercent: Int = 0,
    val overallBudgetCents: Long? = null,
    val remainingBudgetCents: Long? = null,
    val dailyAllowanceCents: Long? = null,
    val categoryBudgets: List<CategoryBudgetProgress> = emptyList(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    // Ledger filters
    val searchQuery: String = "",
    val filterType: TransactionType? = null,
    val filterSource: String? = null,
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val groupedTransactions: List<TransactionGroup> = emptyList(),
    // Trends & Analytics
    val trendMonthsCount: Int = 6,
    val monthlyTrendPoints: List<MonthlyTrendPoint> = emptyList(),
    val dailyCumulativeSpend: List<DailySpendPoint> = emptyList(),
    val expenseBreakdown: List<BreakdownSlice> = emptyList(),
    val incomeBreakdown: List<BreakdownSlice> = emptyList(),
    // Sources & Categories
    val incomeSources: List<String> = DefaultSources.incomeSources,
    val expenseCategories: List<String> = DefaultSources.expenseCategories,
    val accountOrigins: List<String> = DefaultSources.accountOrigins,
    val customSources: List<CustomSourceEntity> = emptyList(),
    // Export
    val exportPreview: ExportPreview = ExportPreview(
        scope = ExportScope.SELECTED_MONTH,
        typeFilter = null,
        rowCount = 0,
        incomeCents = 0L,
        expenseCents = 0L,
        suggestedFileName = "vaultledger_report.csv"
    ),
    val lastDeletedTransaction: TransactionEntity? = null
)

private data class FilterSelection(
    val selectedYearMonth: String = DateUtils.currentYearMonth(),
    val searchQuery: String = "",
    val filterType: TransactionType? = null,
    val filterSource: String? = null,
    val trendMonthsCount: Int = 6,
    val exportScope: ExportScope = ExportScope.SELECTED_MONTH,
    val exportTypeFilter: TransactionType? = null,
    val lastDeletedTransaction: TransactionEntity? = null
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VaultDatabase.getInstance(application)
    private val repository = VaultRepository(database.vaultDao())
    private val prefsRepository = UserPreferencesRepository(application)
    private val keyManager = DatabaseKeyManager(application)

    private val filterState = MutableStateFlow(FilterSelection())

    val uiState: StateFlow<VaultUiState> = combine(
        repository.allTransactions,
        repository.allBudgets,
        repository.customSources,
        prefsRepository.preferencesFlow,
        filterState
    ) { allTransactions, allBudgets, customSources, prefs, filters ->
        buildUiState(
            allTransactions = allTransactions,
            allBudgets = allBudgets,
            customSources = customSources,
            currencyCode = prefs.currencyCode,
            hideBalances = prefs.hideBalances,
            filters = filters
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VaultUiState(securityStatus = safeSecurityStatus())
    )

    private fun safeSecurityStatus(): SecurityStatus? = runCatching {
        keyManager.getSecurityStatus()
    }.getOrNull()

    private fun buildUiState(
        allTransactions: List<TransactionEntity>,
        allBudgets: List<MonthlyBudgetEntity>,
        customSources: List<CustomSourceEntity>,
        currencyCode: String,
        hideBalances: Boolean,
        filters: FilterSelection
    ): VaultUiState {
        val month = filters.selectedYearMonth
        val monthTx = allTransactions.filter { it.yearMonth == month }
        val monthlyIncome = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val monthlyExpense = monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
        val monthlyNet = monthlyIncome - monthlyExpense
        val savingsRate = if (monthlyIncome > 0L) {
            ((monthlyNet.toDouble() / monthlyIncome.toDouble()) * 100.0).toInt().coerceIn(-999, 100)
        } else 0

        val monthBudgets = allBudgets.filter { it.yearMonth == month }
        val overallBudget = monthBudgets.firstOrNull {
            it.category == MonthlyBudgetEntity.CATEGORY_OVERALL
        }?.limitCents
        val remainingBudget = overallBudget?.let { it - monthlyExpense }
        val remainingDays = DateUtils.remainingDaysInMonth(month)
        val dailyAllowance = if (remainingBudget != null && remainingDays > 0) {
            remainingBudget / remainingDays
        } else null

        val spentByCategory = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryOrSource }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        val categoryBudgetProgress = monthBudgets
            .filter { it.category != MonthlyBudgetEntity.CATEGORY_OVERALL }
            .map { budget ->
                CategoryBudgetProgress(
                    category = budget.category,
                    limitCents = budget.limitCents,
                    spentCents = spentByCategory[budget.category] ?: 0L
                )
            }
            .sortedByDescending { it.ratio }

        // Ledger filters
        val query = filters.searchQuery.trim().lowercase()
        val filtered = monthTx.filter { tx ->
            val matchesType = filters.filterType == null || tx.type == filters.filterType
            val matchesSource = filters.filterSource == null ||
                tx.categoryOrSource.equals(filters.filterSource, ignoreCase = true) ||
                tx.accountOrigin.equals(filters.filterSource, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                tx.categoryOrSource.lowercase().contains(query) ||
                tx.accountOrigin.lowercase().contains(query) ||
                tx.note.lowercase().contains(query)
            matchesType && matchesSource && matchesQuery
        }

        val grouped = filtered
            .groupBy { DateUtils.formatDateLabel(it.timestampMillis) }
            .map { (label, items) -> TransactionGroup(label, items) }

        // Trends: monthly points ending at selectedYearMonth
        val trendPoints = (-(filters.trendMonthsCount - 1)..0).map { offset ->
            val ym = DateUtils.shiftYearMonth(month, offset)
            val txForYm = allTransactions.filter { it.yearMonth == ym }
            MonthlyTrendPoint(
                yearMonth = ym,
                label = DateUtils.formatYearMonthShort(ym),
                incomeCents = txForYm.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = txForYm.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
            )
        }

        // Daily cumulative spend for selected month
        val daysCount = DateUtils.daysInMonth(month)
        val expenseByDay = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { DateUtils.dayOfMonth(it.timestampMillis) }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        var runningSpend = 0L
        val dailyPoints = (1..daysCount).map { day ->
            val daily = expenseByDay[day] ?: 0L
            runningSpend += daily
            DailySpendPoint(
                day = day,
                dailyExpenseCents = daily,
                cumulativeExpenseCents = runningSpend
            )
        }

        // Category & Source Breakdown for selected month
        val expenseBreakdown = computeBreakdown(
            monthTx.filter { it.type == TransactionType.EXPENSE },
            monthlyExpense
        )
        val incomeBreakdown = computeBreakdown(
            monthTx.filter { it.type == TransactionType.INCOME },
            monthlyIncome
        )

        // Merged sources & categories
        val mergedIncomeSources = (DefaultSources.incomeSources + customSources
            .filter { !it.isAccountOrigin && it.type == TransactionType.INCOME }
            .map { it.name }).distinct()
        val mergedExpenseCategories = (DefaultSources.expenseCategories + customSources
            .filter { !it.isAccountOrigin && it.type == TransactionType.EXPENSE }
            .map { it.name }).distinct()
        val mergedAccountOrigins = (DefaultSources.accountOrigins + customSources
            .filter { it.isAccountOrigin }
            .map { it.name }).distinct()

        // Export preview
        val exportTransactions = filterTransactionsForExport(
            allTransactions = allTransactions,
            selectedMonth = month,
            scope = filters.exportScope,
            typeFilter = filters.exportTypeFilter
        )
        val exportIncome = exportTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountCents }
        val exportExpense = exportTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amountCents }

        val fileName = when (filters.exportScope) {
            ExportScope.SELECTED_MONTH -> "vaultledger_${month}.csv"
            ExportScope.LAST_3_MONTHS -> "vaultledger_3m_${month}.csv"
            ExportScope.LAST_12_MONTHS -> "vaultledger_12m_${month}.csv"
            ExportScope.ALL_TIME -> "vaultledger_all_time.csv"
        }

        return VaultUiState(
            selectedYearMonth = month,
            currencyCode = currencyCode,
            hideBalances = hideBalances,
            securityStatus = safeSecurityStatus(),
            monthlyIncomeCents = monthlyIncome,
            monthlyExpenseCents = monthlyExpense,
            monthlyNetCents = monthlyNet,
            savingsRatePercent = savingsRate,
            overallBudgetCents = overallBudget,
            remainingBudgetCents = remainingBudget,
            dailyAllowanceCents = dailyAllowance,
            categoryBudgets = categoryBudgetProgress,
            recentTransactions = monthTx.take(5),
            searchQuery = filters.searchQuery,
            filterType = filters.filterType,
            filterSource = filters.filterSource,
            filteredTransactions = filtered,
            groupedTransactions = grouped,
            trendMonthsCount = filters.trendMonthsCount,
            monthlyTrendPoints = trendPoints,
            dailyCumulativeSpend = dailyPoints,
            expenseBreakdown = expenseBreakdown,
            incomeBreakdown = incomeBreakdown,
            incomeSources = mergedIncomeSources,
            expenseCategories = mergedExpenseCategories,
            accountOrigins = mergedAccountOrigins,
            customSources = customSources,
            exportPreview = ExportPreview(
                scope = filters.exportScope,
                typeFilter = filters.exportTypeFilter,
                rowCount = exportTransactions.size,
                incomeCents = exportIncome,
                expenseCents = exportExpense,
                suggestedFileName = fileName
            ),
            lastDeletedTransaction = filters.lastDeletedTransaction
        )
    }

    private fun computeBreakdown(
        items: List<TransactionEntity>,
        totalCents: Long
    ): List<BreakdownSlice> {
        if (items.isEmpty() || totalCents <= 0L) return emptyList()
        return items
            .groupBy { it.categoryOrSource }
            .map { (label, group) ->
                val sum = group.sumOf { it.amountCents }
                BreakdownSlice(
                    label = label,
                    amountCents = sum,
                    percentage = (sum.toFloat() / totalCents.toFloat()) * 100f
                )
            }
            .sortedByDescending { it.amountCents }
    }

    private fun filterTransactionsForExport(
        allTransactions: List<TransactionEntity>,
        selectedMonth: String,
        scope: ExportScope,
        typeFilter: TransactionType?
    ): List<TransactionEntity> {
        val byScope = when (scope) {
            ExportScope.SELECTED_MONTH -> allTransactions.filter { it.yearMonth == selectedMonth }
            ExportScope.LAST_3_MONTHS -> {
                val from = DateUtils.shiftYearMonth(selectedMonth, -2)
                allTransactions.filter { it.yearMonth in from..selectedMonth }
            }
            ExportScope.LAST_12_MONTHS -> {
                val from = DateUtils.shiftYearMonth(selectedMonth, -11)
                allTransactions.filter { it.yearMonth in from..selectedMonth }
            }
            ExportScope.ALL_TIME -> allTransactions
        }
        return if (typeFilter == null) byScope else byScope.filter { it.type == typeFilter }
    }

    fun previousMonth() {
        filterState.update {
            it.copy(selectedYearMonth = DateUtils.shiftYearMonth(it.selectedYearMonth, -1))
        }
    }

    fun nextMonth() {
        filterState.update {
            it.copy(selectedYearMonth = DateUtils.shiftYearMonth(it.selectedYearMonth, 1))
        }
    }

    fun selectMonth(yearMonth: String) {
        filterState.update { it.copy(selectedYearMonth = yearMonth) }
    }

    fun setSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun setFilterType(type: TransactionType?) {
        filterState.update { it.copy(filterType = type) }
    }

    fun setFilterSource(source: String?) {
        filterState.update { it.copy(filterSource = source) }
    }

    fun setTrendMonthsCount(count: Int) {
        filterState.update { it.copy(trendMonthsCount = count) }
    }

    fun setExportScope(scope: ExportScope) {
        filterState.update { it.copy(exportScope = scope) }
    }

    fun setExportTypeFilter(type: TransactionType?) {
        filterState.update { it.copy(exportTypeFilter = type) }
    }

    fun saveTransaction(
        existingId: Long? = null,
        type: TransactionType,
        amountCents: Long,
        categoryOrSource: String,
        accountOrigin: String,
        note: String,
        timestampMillis: Long
    ) {
        viewModelScope.launch {
            val entity = TransactionEntity(
                id = existingId ?: 0L,
                type = type,
                amountCents = amountCents,
                categoryOrSource = categoryOrSource.trim(),
                accountOrigin = accountOrigin.trim(),
                note = note.trim(),
                timestampMillis = timestampMillis,
                yearMonth = DateUtils.yearMonthFromTimestamp(timestampMillis)
            )
            if (existingId != null && existingId > 0L) {
                repository.updateTransaction(entity)
            } else {
                repository.addTransaction(entity)
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx.id)
            filterState.update { it.copy(lastDeletedTransaction = tx) }
        }
    }

    fun undoDeleteTransaction() {
        val deleted = filterState.value.lastDeletedTransaction ?: return
        viewModelScope.launch {
            repository.addTransaction(deleted.copy(id = 0L))
            filterState.update { it.copy(lastDeletedTransaction = null) }
        }
    }

    fun clearLastDeleted() {
        filterState.update { it.copy(lastDeletedTransaction = null) }
    }

    fun saveBudget(category: String, limitCents: Long) {
        val month = filterState.value.selectedYearMonth
        viewModelScope.launch {
            repository.upsertBudget(month, category, limitCents)
        }
    }

    fun copyBudgetsFromPreviousMonth(onComplete: (Int) -> Unit) {
        val target = filterState.value.selectedYearMonth
        val source = DateUtils.shiftYearMonth(target, -1)
        viewModelScope.launch {
            val copied = repository.copyBudgetsFromMonth(source, target)
            onComplete(copied)
        }
    }

    fun addCustomSource(name: String, type: TransactionType, isAccountOrigin: Boolean = false) {
        viewModelScope.launch {
            repository.addCustomSource(name, type, isAccountOrigin)
        }
    }

    fun deleteCustomSource(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomSource(id)
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch {
            prefsRepository.setCurrencyCode(code)
        }
    }

    fun toggleHideBalances() {
        viewModelScope.launch {
            prefsRepository.setHideBalances(!uiState.value.hideBalances)
        }
    }

    fun writeCsvToUri(uri: Uri, onResult: (Boolean, String) -> Unit) {
        val snapshot = uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = buildCsvForCurrentExport(snapshot)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        CsvReportExporter.writeCsvToStream(stream, csv)
                    } ?: error("Unable to open destination file.")
                }
            }
            if (result.isSuccess) {
                onResult(true, "CSV report saved (${snapshot.exportPreview.rowCount} entries)")
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Export failed")
            }
        }
    }

    fun prepareShareCsvUri(onReady: (Uri?, String?) -> Unit) {
        val snapshot = uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = buildCsvForCurrentExport(snapshot)
                    CsvReportExporter.createShareableCsvUri(
                        context = getApplication(),
                        fileName = snapshot.exportPreview.suggestedFileName,
                        csvContent = csv
                    )
                }
            }
            onReady(result.getOrNull(), result.exceptionOrNull()?.message)
        }
    }

    private suspend fun buildCsvForCurrentExport(snapshot: VaultUiState): String {
        val scope = snapshot.exportPreview.scope
        val month = snapshot.selectedYearMonth
        val all = when (scope) {
            ExportScope.SELECTED_MONTH -> repository.getTransactionsForExport(month, month)
            ExportScope.LAST_3_MONTHS -> repository.getTransactionsForExport(
                DateUtils.shiftYearMonth(month, -2),
                month
            )
            ExportScope.LAST_12_MONTHS -> repository.getTransactionsForExport(
                DateUtils.shiftYearMonth(month, -11),
                month
            )
            ExportScope.ALL_TIME -> repository.getTransactionsForExport(null, null)
        }
        val typeFilter = snapshot.exportPreview.typeFilter
        val filtered = if (typeFilter == null) all else all.filter { it.type == typeFilter }
        val scopeTitle = "${scope.label} (${DateUtils.formatYearMonthFull(month)})"
        return CsvReportExporter.buildCsvContent(
            transactions = filtered,
            currencyCode = snapshot.currencyCode,
            scopeTitle = scopeTitle
        )
    }
}
