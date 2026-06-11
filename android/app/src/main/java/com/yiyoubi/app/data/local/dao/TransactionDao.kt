package com.yiyoubi.app.data.local.dao

import androidx.room.*
import com.yiyoubi.app.data.local.*

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("""
        SELECT t.id, t.amount, t.type, t.category_id, c.name as categoryName, c.color as categoryColor, c.icon as categoryIcon, a.name as accountName, t.account_id as accountId, t.date, t.note, t.merchant, t.tags, t.created_at as createdAt, t.updated_at as updatedAt
        FROM transactions t
        LEFT JOIN categories c ON t.category_id = c.id
        LEFT JOIN accounts a ON t.account_id = a.id
        ORDER BY t.date DESC, t.id DESC
    """)
    suspend fun getAllWithDetails(): List<TransactionWithDetails>

    @Query("""
        SELECT t.id, t.amount, t.type, t.category_id, c.name as categoryName, c.color as categoryColor, c.icon as categoryIcon, a.name as accountName, t.account_id as accountId, t.date, t.note, t.merchant, t.tags, t.created_at as createdAt, t.updated_at as updatedAt
        FROM transactions t
        LEFT JOIN categories c ON t.category_id = c.id
        LEFT JOIN accounts a ON t.account_id = a.id
        WHERE (:type IS NULL OR t.type = :type)
          AND (:categoryId IS NULL OR t.category_id = :categoryId)
          AND (:accountId IS NULL OR t.account_id = :accountId)
          AND (:startDate IS NULL OR t.date >= :startDate)
          AND (:endDate IS NULL OR t.date <= :endDate)
        ORDER BY t.date DESC, t.id DESC
        LIMIT :limit OFFSET :offset
    """)
    suspend fun getFiltered(type: String? = null, categoryId: Int? = null, accountId: Int? = null,
                            startDate: String? = null, endDate: String? = null, limit: Int = 50, offset: Int = 0): List<TransactionWithDetails>

    @Query("SELECT COUNT(*) FROM transactions t WHERE (:type IS NULL OR t.type = :type) AND (:categoryId IS NULL OR t.category_id = :categoryId) AND (:startDate IS NULL OR t.date >= :startDate) AND (:endDate IS NULL OR t.date <= :endDate)")
    suspend fun countFiltered(type: String? = null, categoryId: Int? = null, startDate: String? = null, endDate: String? = null): Int

    @Query("""
        SELECT t.id, t.amount, t.type, t.category_id, c.name as categoryName, c.color as categoryColor, c.icon as categoryIcon, a.name as accountName, t.account_id as accountId, t.date, t.note, t.merchant, t.tags, t.created_at as createdAt, t.updated_at as updatedAt
        FROM transactions t
        LEFT JOIN categories c ON t.category_id = c.id
        LEFT JOIN accounts a ON t.account_id = a.id
        WHERE t.id = :id
    """)
    suspend fun getById(id: Int): TransactionWithDetails?

    @Insert
    suspend fun insert(tx: TransactionEntity): Long

    @Update
    suspend fun update(tx: TransactionEntity)

    @Query("UPDATE transactions SET category_id = :catId, tags = :tags, note = :note, updated_at = datetime('now') WHERE id = :id")
    suspend fun updateSmartRule(id: Int, catId: Int? = null, tags: String? = null, note: String? = null)

    @Delete
    suspend fun delete(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'expense' AND date = :date")
    suspend fun getDayExpense(date: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'income' AND date = :date")
    suspend fun getDayIncome(date: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'expense' AND date LIKE :month || '%'")
    suspend fun getMonthExpense(month: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'income' AND date LIKE :month || '%'")
    suspend fun getMonthIncome(month: String): Double

    @Query("SELECT substr(date, 6, 2) as month, SUM(CASE WHEN type='expense' THEN amount ELSE 0 END) as expense, SUM(CASE WHEN type='income' THEN amount ELSE 0 END) as income FROM transactions WHERE date LIKE :year || '%' GROUP BY substr(date, 6, 2) ORDER BY month")
    suspend fun getMonthlyBreakdown(year: String): List<MonthlyBreakdown>

    @Query("SELECT c.id, c.name, c.color, c.icon, SUM(t.amount) as total, COUNT(*) as count FROM transactions t JOIN categories c ON t.category_id = c.id WHERE t.date LIKE :month || '%' AND t.type = :type GROUP BY t.category_id ORDER BY total DESC")
    suspend fun getCategoryBreakdown(month: String, type: String = "expense"): List<CategoryBreakdown>

    @Query("SELECT COALESCE(SUM(current_balance), 0) FROM accounts WHERE include_in_total = 1 AND is_liability = 0")
    suspend fun getTotalAssets(): Double

    @Query("SELECT COALESCE(SUM(current_balance), 0) FROM accounts WHERE include_in_total = 1 AND is_liability = 1")
    suspend fun getTotalLiabilities(): Double
}
