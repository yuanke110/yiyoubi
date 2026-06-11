package com.yiyoubi.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yiyoubi.app.data.local.dao.*

@Database(
    entities = [CategoryEntity::class, AccountEntity::class, TransactionEntity::class,
                SmartRuleEntity::class, BudgetEntity::class, SavingsGoalEntity::class,
                AICorrectionEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun smartRuleDao(): SmartRuleDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun aiCorrectionDao(): AICorrectionDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `ai_corrections` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `raw_input` TEXT NOT NULL,
                        `corrected_type` TEXT NOT NULL,
                        `corrected_category_id` INTEGER NOT NULL,
                        `corrected_account_id` INTEGER NOT NULL,
                        `corrected_merchant` TEXT,
                        `corrected_note` TEXT,
                        `keywords` TEXT NOT NULL,
                        `hit_count` INTEGER NOT NULL DEFAULT 0,
                        `created_at` TEXT NOT NULL
                    )
                """)
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val db = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "yiyoubi.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = db
                db
            }
        }
    }
}
