package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.example.data.security.DatabaseKeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        TransactionEntity::class,
        MonthlyBudgetEntity::class,
        CustomSourceEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(VaultConverters::class)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao

    companion object {
        private const val DATABASE_NAME = "vault_ledger_encrypted.db"

        @Volatile
        private var INSTANCE: VaultDatabase? = null

        fun getInstance(
            context: Context,
            openHelperFactoryOverride: SupportSQLiteOpenHelper.Factory? = null
        ): VaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(
                    context = context.applicationContext,
                    openHelperFactoryOverride = openHelperFactoryOverride
                ).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(
            context: Context,
            openHelperFactoryOverride: SupportSQLiteOpenHelper.Factory?
        ): VaultDatabase {
            val factory = openHelperFactoryOverride ?: run {
                System.loadLibrary("sqlcipher")
                val passphrase = DatabaseKeyManager(context).getOrCreatePassphrase()
                SupportOpenHelperFactory(passphrase)
            }

            return Room.databaseBuilder(
                context,
                VaultDatabase::class.java,
                DATABASE_NAME
            )
                .openHelperFactory(factory)
                .build()
        }
    }
}
