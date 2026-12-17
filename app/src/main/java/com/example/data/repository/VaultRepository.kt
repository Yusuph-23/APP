package com.example.data.repository

import com.example.data.local.CustomSourceEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.VaultDao
import kotlinx.coroutines.flow.Flow

object DefaultSources {
    val incomeSources = listOf(
        "Salary",
        "Freelance",
        "Business",
        "Dividends",
        "Rental",
        "Bonus",
        "Side Hustle",
        "Refund",
        "Other Income"
    )

    val expenseCategories = listOf(
        "Housing",
        "Groceries",
        "Dining",
        "Transport",
        "Utilities",
        "Healthcare",
        "Shopping",
        "Leisure",
        "Education",
        "Subscriptions",
        "Other"
    )

    val accountOrigins = listOf(
        "Main Checking",
        "Cash Wallet",
        "Savings Vault",
        "Credit Card",
        "Client Direct",
        "Digital Wallet"
    )
}

class VaultRepository(private val dao: VaultDao) {

    val allTransactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()
    val allBudgets: Flow<List<MonthlyBudgetEntity>> = dao.observeAllBudgets()
    val customSources: Flow<List<CustomSourceEntity>> = dao.observeCustomSources()

    fun observeTransactionsForMonth(yearMonth: String): Flow<List<TransactionEntity>> =
        dao.observeTransactionsForMonth(yearMonth)

    fun observeBudgetsForMonth(yearMonth: String): Flow<List<MonthlyBudgetEntity>> =
        dao.observeBudgetsForMonth(yearMonth)

    suspend fun addTransaction(transaction: TransactionEntity): Long =
        dao.insertTransaction(transaction)

    suspend fun updateTransaction(transaction: TransactionEntity) =
        dao.updateTransaction(transaction)

    suspend fun deleteTransaction(id: Long) =
        dao.deleteTransactionById(id)

    suspend fun upsertBudget(yearMonth: String, category: String, limitCents: Long) {
        if (limitCents <= 0L) {
            dao.deleteBudget(yearMonth, category)
        } else {
            val existing = dao.getBudgetsForMonthOnce(yearMonth).firstOrNull { it.category == category }
            dao.upsertBudget(
                MonthlyBudgetEntity(
                    id = existing?.id ?: 0L,
                    yearMonth = yearMonth,
                    category = category,
                    limitCents = limitCents
                )
            )
        }
    }

    suspend fun copyBudgetsFromMonth(sourceMonth: String, targetMonth: String): Int {
        val sourceBudgets = dao.getBudgetsForMonthOnce(sourceMonth)
        if (sourceBudgets.isEmpty()) return 0
        val existingTarget = dao.getBudgetsForMonthOnce(targetMonth).associateBy { it.category }
        sourceBudgets.forEach { src ->
            val current = existingTarget[src.category]
            dao.upsertBudget(
                MonthlyBudgetEntity(
                    id = current?.id ?: 0L,
                    yearMonth = targetMonth,
                    category = src.category,
                    limitCents = src.limitCents
                )
            )
        }
        return sourceBudgets.size
    }

    suspend fun addCustomSource(name: String, type: TransactionType, isAccountOrigin: Boolean = false) {
        val cleaned = name.trim()
        if (cleaned.isNotEmpty()) {
            dao.insertCustomSource(
                CustomSourceEntity(
                    name = cleaned,
                    type = type,
                    isAccountOrigin = isAccountOrigin
                )
            )
        }
    }

    suspend fun deleteCustomSource(id: Long) = dao.deleteCustomSource(id)

    suspend fun getTransactionsForExport(
        fromMonth: String?,
        toMonth: String?
    ): List<TransactionEntity> {
        return if (fromMonth != null && toMonth != null) {
            dao.getTransactionsBetweenMonthsOnce(fromMonth, toMonth)
        } else {
            dao.getAllTransactionsOnce()
        }
    }
}
