package com.yiyoubi.app.data.local.dao

import androidx.room.*
import com.yiyoubi.app.data.local.SmartRuleEntity

@Dao
interface SmartRuleDao {
    @Query("SELECT * FROM smart_rules WHERE user_id = :userId ORDER BY priority ASC, id ASC")
    suspend fun getAll(userId: Int = 0): List<SmartRuleEntity>

    @Query("SELECT * FROM smart_rules WHERE user_id = :userId AND enabled = 1 ORDER BY priority ASC")
    suspend fun getEnabled(userId: Int = 0): List<SmartRuleEntity>

    @Query("SELECT * FROM smart_rules WHERE id = :id")
    suspend fun getById(id: Int): SmartRuleEntity?

    @Insert
    suspend fun insert(rule: SmartRuleEntity): Long

    @Update
    suspend fun update(rule: SmartRuleEntity)

    @Delete
    suspend fun delete(rule: SmartRuleEntity)
}
