package com.yiyoubi.app.data.local.dao

import androidx.room.*
import com.yiyoubi.app.data.local.AICorrectionEntity

@Dao
interface AICorrectionDao {
    @Query("SELECT * FROM ai_corrections ORDER BY hit_count DESC, id DESC")
    suspend fun getAll(): List<AICorrectionEntity>

    @Query("SELECT * FROM ai_corrections WHERE id = :id")
    suspend fun getById(id: Int): AICorrectionEntity?

    @Insert
    suspend fun insert(correction: AICorrectionEntity): Long

    @Query("UPDATE ai_corrections SET hit_count = hit_count + 1 WHERE id = :id")
    suspend fun incrementHitCount(id: Int)

    @Delete
    suspend fun delete(correction: AICorrectionEntity)
}
