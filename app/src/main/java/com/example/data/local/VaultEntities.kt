package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TransactionType {
    INCOME,
    EXPENSE
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["yearMonth"]),
        Index(value = ["type"]),
        Index(value = ["timestampMillis"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: TransactionType,
    val amountCents: Long,
    val categoryOrSource: String,
    val accountOrigin: String,
    val note: String,
    val timestampMillis: Long,
    val yearMonth: String
)

@Entity(
    tableName = "monthly_budgets",
    indices = [
        Index(value = ["yearMonth", "category"], unique = true)
    ]
)
data class MonthlyBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val yearMonth: String,
    val category: String,
    val limitCents: Long
) {
    companion object {
        const val CATEGORY_OVERALL = "OVERALL"
    }
}

@Entity(
    tableName = "custom_sources",
    indices = [
        Index(value = ["name", "type", "isAccountOrigin"], unique = true)
    ]
)
data class CustomSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val isAccountOrigin: Boolean = false
)

class VaultConverters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}
