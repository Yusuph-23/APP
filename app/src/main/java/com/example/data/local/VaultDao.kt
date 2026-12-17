package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE yearMonth = :yearMonth ORDER BY timestampMillis DESC, id DESC")
    fun observeTransactionsForMonth(yearMonth: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE yearMonth >= :fromMonth AND yearMonth <= :toMonth ORDER BY timestampMillis ASC")
    fun observeTransactionsBetweenMonths(fromMonth: String, toMonth: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE yearMonth = :yearMonth ORDER BY timestampMillis DESC, id DESC")
    suspend fun getTransactionsForMonthOnce(yearMonth: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE yearMonth >= :fromMonth AND yearMonth <= :toMonth ORDER BY timestampMillis DESC, id DESC")
    suspend fun getTransactionsBetweenMonthsOnce(fromMonth: String, toMonth: String): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth ORDER BY CASE WHEN category = 'OVERALL' THEN 0 ELSE 1 END, category ASC")
    fun observeBudgetsForMonth(yearMonth: String): Flow<List<MonthlyBudgetEntity>>

    @Query("SELECT * FROM monthly_budgets ORDER BY yearMonth DESC, category ASC")
    fun observeAllBudgets(): Flow<List<MonthlyBudgetEntity>>

    @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth")
    suspend fun getBudgetsForMonthOnce(yearMonth: String): List<MonthlyBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: MonthlyBudgetEntity): Long

    @Query("DELETE FROM monthly_budgets WHERE yearMonth = :yearMonth AND category = :category")
    suspend fun deleteBudget(yearMonth: String, category: String)

    @Query("SELECT * FROM custom_sources ORDER BY name ASC")
    fun observeCustomSources(): Flow<List<CustomSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCustomSource(source: CustomSourceEntity): Long

    @Query("DELETE FROM custom_sources WHERE id = :id")
    suspend fun deleteCustomSource(id: Long)
}
