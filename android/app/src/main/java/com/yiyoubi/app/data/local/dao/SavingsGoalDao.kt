package com.yiyoubi.app.data.local.dao

import androidx.room.*
import com.yiyoubi.app.data.local.SavingsGoalEntity

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals WHERE user_id = :userId ORDER BY id ASC")
    suspend fun getAll(userId: Int = 0): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getById(id: Int): SavingsGoalEntity?

    @Insert
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Delete
    suspend fun delete(goal: SavingsGoalEntity)
}
