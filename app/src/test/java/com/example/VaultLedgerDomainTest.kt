package com.example

import com.example.data.local.CustomSourceEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.VaultDao
import com.example.data.repository.VaultRepository
import com.example.domain.CsvReportExporter
import com.example.domain.DateUtils
import com.example.domain.MoneyFormatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultLedgerDomainTest {

    @Test
    fun `repository inserts transactions and copies monthly budgets`() = runTest {
        val fakeDao = InMemoryVaultDao()
        val repository = VaultRepository(fakeDao)
        val now = 1_797_510_000_000L
        val ym = DateUtils.yearMonthFromTimestamp(now)

        repository.addTransaction(
            TransactionEntity(
                type = TransactionType.INCOME,
                amountCents = 450_000L,
                categoryOrSource = "Salary",
                accountOrigin = "Main Checking",
                note = "Monthly payroll",
                timestampMillis = now,
                yearMonth = ym
            )
        )
        repository.addTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountCents = 12_550L,
                categoryOrSource = "Groceries",
                accountOrigin = "Credit Card",
                note = "Weekly market",
                timestampMillis = now,
                yearMonth = ym
            )
        )

        val monthItems = repository.observeTransactionsForMonth(ym).first()
        assertEquals(2, monthItems.size)
        assertEquals(450_000L, monthItems.first { it.type == TransactionType.INCOME }.amountCents)

        repository.upsertBudget(ym, MonthlyBudgetEntity.CATEGORY_OVERALL, 200_000L)
        repository.upsertBudget(ym, "Groceries", 50_000L)

        val nextYm = DateUtils.shiftYearMonth(ym, 1)
        val copied = repository.copyBudgetsFromMonth(ym, nextYm)
        assertEquals(2, copied)

        val nextBudgets = repository.observeBudgetsForMonth(nextYm).first()
        assertEquals(2, nextBudgets.size)
        assertEquals(200_000L, nextBudgets.first { it.category == MonthlyBudgetEntity.CATEGORY_OVERALL }.limitCents)
    }

    @Test
    fun `csv exporter formats rows and neutralizes formula injection`() {
        val txList = listOf(
            TransactionEntity(
                id = 1,
                type = TransactionType.INCOME,
                amountCents = 125_000L,
                categoryOrSource = "Freelance",
                accountOrigin = "Client Direct",
                note = "=SUM(A1:A2), invoice #9",
                timestampMillis = 1_797_510_000_000L,
                yearMonth = "2026-12"
            ),
            TransactionEntity(
                id = 2,
                type = TransactionType.EXPENSE,
                amountCents = 4_525L,
                categoryOrSource = "Dining",
                accountOrigin = "Cash Wallet",
                note = "Lunch",
                timestampMillis = 1_797_510_000_000L,
                yearMonth = "2026-12"
            )
        )

        val csv = CsvReportExporter.buildCsvContent(
            transactions = txList,
            currencyCode = "USD",
            scopeTitle = "Selected Month"
        )

        assertTrue(csv.contains("INCOME,Freelance,Client Direct,1250.00,\"'=SUM(A1:A2), invoice #9\""))
        assertTrue(csv.contains("EXPENSE,Dining,Cash Wallet,-45.25,Lunch"))
        assertTrue(csv.contains("Total Earnings,USD,1250.00"))
        assertTrue(csv.contains("Total Expenses,USD,45.25"))
        assertTrue(csv.contains("Net Balance,USD,1204.75"))
    }

    @Test
    fun `money formatter handles masking and parsing`() {
        assertEquals("$1,250.50", MoneyFormatters.formatCents(125_050L, "USD", hidden = false))
        assertEquals("+$1,250.50", MoneyFormatters.formatCents(125_050L, "USD", hidden = false, showPlusSign = true))
        assertEquals("$••••", MoneyFormatters.formatCents(125_050L, "USD", hidden = true))
        assertEquals(4275L, MoneyFormatters.parseAmountToCents("42.75"))
        assertFalse(MoneyFormatters.parseAmountToCents("-10.00") != null)
        assertEquals("2027-01", DateUtils.shiftYearMonth("2026-12", 1))
        assertEquals("2026-11", DateUtils.shiftYearMonth("2026-12", -1))
    }

    private class InMemoryVaultDao : VaultDao {
        private val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
        private val budgets = MutableStateFlow<List<MonthlyBudgetEntity>>(emptyList())
        private val sources = MutableStateFlow<List<CustomSourceEntity>>(emptyList())
        private var nextTxId = 1L
        private var nextBudgetId = 1L
        private var nextSourceId = 1L

        override fun observeAllTransactions(): Flow<List<TransactionEntity>> = transactions

        override fun observeTransactionsForMonth(yearMonth: String): Flow<List<TransactionEntity>> =
            transactions.map { list -> list.filter { it.yearMonth == yearMonth } }

        override fun observeTransactionsBetweenMonths(fromMonth: String, toMonth: String): Flow<List<TransactionEntity>> =
            transactions.map { list -> list.filter { it.yearMonth in fromMonth..toMonth } }

        override suspend fun getAllTransactionsOnce(): List<TransactionEntity> = transactions.value

        override suspend fun getTransactionsForMonthOnce(yearMonth: String): List<TransactionEntity> =
            transactions.value.filter { it.yearMonth == yearMonth }

        override suspend fun getTransactionsBetweenMonthsOnce(fromMonth: String, toMonth: String): List<TransactionEntity> =
            transactions.value.filter { it.yearMonth in fromMonth..toMonth }

        override suspend fun insertTransaction(transaction: TransactionEntity): Long {
            val id = if (transaction.id == 0L) nextTxId++ else transaction.id
            transactions.value = transactions.value.filterNot { it.id == id } + transaction.copy(id = id)
            return id
        }

        override suspend fun updateTransaction(transaction: TransactionEntity) {
            transactions.value = transactions.value.map { if (it.id == transaction.id) transaction else it }
        }

        override suspend fun deleteTransactionById(id: Long) {
            transactions.value = transactions.value.filterNot { it.id == id }
        }

        override fun observeBudgetsForMonth(yearMonth: String): Flow<List<MonthlyBudgetEntity>> =
            budgets.map { list -> list.filter { it.yearMonth == yearMonth } }

        override fun observeAllBudgets(): Flow<List<MonthlyBudgetEntity>> = budgets

        override suspend fun getBudgetsForMonthOnce(yearMonth: String): List<MonthlyBudgetEntity> =
            budgets.value.filter { it.yearMonth == yearMonth }

        override suspend fun upsertBudget(budget: MonthlyBudgetEntity): Long {
            val existing = budgets.value.firstOrNull {
                it.yearMonth == budget.yearMonth && it.category == budget.category
            }
            val id = existing?.id ?: if (budget.id == 0L) nextBudgetId++ else budget.id
            budgets.value = budgets.value.filterNot {
                it.yearMonth == budget.yearMonth && it.category == budget.category
            } + budget.copy(id = id)
            return id
        }

        override suspend fun deleteBudget(yearMonth: String, category: String) {
            budgets.value = budgets.value.filterNot { it.yearMonth == yearMonth && it.category == category }
        }

        override fun observeCustomSources(): Flow<List<CustomSourceEntity>> = sources

        override suspend fun insertCustomSource(source: CustomSourceEntity): Long {
            val id = nextSourceId++
            sources.value = sources.value + source.copy(id = id)
            return id
        }

        override suspend fun deleteCustomSource(id: Long) {
            sources.value = sources.value.filterNot { it.id == id }
        }
    }
}
