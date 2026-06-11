package com.yiyoubi.app.data.local

import androidx.room.*

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int = 0,
    val name: String,
    val type: String,
    val icon: String? = null,
    val color: String? = null,
    @ColumnInfo(name = "parent_id") val parentId: Int? = null,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "is_preset") val isPreset: Int = 0,
    @ColumnInfo(name = "is_active") val isActive: Int = 1,
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int = 0,
    val name: String,
    val type: String,
    val institution: String? = null,
    @ColumnInfo(name = "last_four") val lastFour: String? = null,
    val currency: String = "CNY",
    @ColumnInfo(name = "initial_balance") val initialBalance: Double = 0.0,
    @ColumnInfo(name = "current_balance") val currentBalance: Double = 0.0,
    @ColumnInfo(name = "is_liability") val isLiability: Int = 0,
    @ColumnInfo(name = "include_in_total") val includeInTotal: Int = 1,
    val icon: String? = null,
    val color: String? = null,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int = 0,
    val amount: Double,
    val type: String,
    @ColumnInfo(name = "category_id") val categoryId: Int,
    @ColumnInfo(name = "subcategory_id") val subcategoryId: Int? = null,
    @ColumnInfo(name = "account_id") val accountId: Int,
    val date: String,
    val note: String? = null,
    val merchant: String? = null,
    val tags: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: String? = null,
)

@Entity(tableName = "smart_rules")
data class SmartRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int = 0,
    val name: String,
    val enabled: Int = 1,
    val priority: Int = 0,
    val conditions: String,
    val actions: String,
    @ColumnInfo(name = "hit_count") val hitCount: Int = 0,
    @ColumnInfo(name = "last_hit_at") val lastHitAt: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: String? = null,
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int = 0,
    val type: String,
    @ColumnInfo(name = "category_id") val categoryId: Int? = null,
    val amount: Double,
    val period: String,
    @ColumnInfo(name = "start_date") val startDate: String,
    val alerts: Int = 1,
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int = 0,
    val name: String,
    @ColumnInfo(name = "target_amount") val targetAmount: Double,
    @ColumnInfo(name = "current_amount") val currentAmount: Double = 0.0,
    val icon: String? = null,
    val color: String? = null,
    val deadline: String? = null,
    val status: String = "active",
    @ColumnInfo(name = "auto_save_rule") val autoSaveRule: String? = null,
)

@Entity(tableName = "ai_corrections")
data class AICorrectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "raw_input") val rawInput: String,
    @ColumnInfo(name = "corrected_type") val correctedType: String,
    @ColumnInfo(name = "corrected_category_id") val correctedCategoryId: Int,
    @ColumnInfo(name = "corrected_account_id") val correctedAccountId: Int,
    @ColumnInfo(name = "corrected_merchant") val correctedMerchant: String? = null,
    @ColumnInfo(name = "corrected_note") val correctedNote: String? = null,
    @ColumnInfo(name = "keywords") val keywords: String,
    @ColumnInfo(name = "hit_count") val hitCount: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: String,
)

// Transient models (not stored in DB, used for queries)
data class TransactionWithDetails(
    val id: Int,
    val amount: Double,
    val type: String,
    @ColumnInfo(name = "category_id") val categoryId: Int,
    val categoryName: String?,
    val categoryColor: String?,
    val categoryIcon: String?,
    val accountName: String?,
    val accountId: Int,
    val date: String,
    val note: String?,
    val merchant: String?,
    val tags: String?,
    val createdAt: String?,
    val updatedAt: String?,
)

data class BudgetWithCategory(
    val id: Int,
    val type: String,
    @ColumnInfo(name = "category_id") val categoryId: Int? = null,
    val amount: Double,
    val period: String,
    @ColumnInfo(name = "start_date") val startDate: String,
    val alerts: Int = 1,
    val categoryName: String? = null,
)

data class MonthlyBreakdown(
    val month: String,
    val expense: Double,
    val income: Double,
)

data class CategoryBreakdown(
    val id: Int,
    val name: String,
    val color: String?,
    val icon: String?,
    val total: Double,
    val count: Int,
)

data class SummaryTotals(
    val todayExpense: Double,
    val todayIncome: Double,
    val monthExpense: Double,
    val monthIncome: Double,
    val totalAssets: Double,
    val totalLiabilities: Double,
)
