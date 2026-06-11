package com.yiyoubi.app.data.local.dao

import androidx.room.*
import com.yiyoubi.app.data.local.CategoryEntity

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE user_id = :userId ORDER BY sort_order ASC, id ASC")
    suspend fun getAll(userId: Int = 0): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE user_id = :userId AND type = :type ORDER BY sort_order ASC, id ASC")
    suspend fun getByType(type: String, userId: Int = 0): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Int): CategoryEntity?

    @Insert
    suspend fun insert(cat: CategoryEntity): Long

    @Update
    suspend fun update(cat: CategoryEntity)

    @Delete
    suspend fun delete(cat: CategoryEntity)
}
