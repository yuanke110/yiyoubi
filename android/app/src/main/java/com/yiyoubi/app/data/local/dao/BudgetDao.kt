package com.yiyoubi.app.data.local.dao

import androidx.room.*
import com.yiyoubi.app.data.local.BudgetEntity
import com.yiyoubi.app.data.local.BudgetWithCategory

@Dao
interface BudgetDao {
    @Query("SELECT b.*, c.name as categoryName FROM budgets b LEFT JOIN categories c ON b.category_id = c.id WHERE b.user_id = :userId ORDER BY b.id ASC")
    suspend fun getAll(userId: Int = 0): List<BudgetWithCategory>

    @Query("SELECT b.*, c.name as categoryName FROM budgets b LEFT JOIN categories c ON b.category_id = c.id WHERE b.user_id = :userId AND b.period = :period ORDER BY b.id ASC")
    suspend fun getByPeriod(period: String, userId: Int = 0): List<BudgetWithCategory>

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun getById(id: Int): BudgetEntity?

    @Insert
    suspend fun insert(budget: BudgetEntity): Long

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)
}
