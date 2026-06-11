package com.yiyoubi.app.data.local.dao

import androidx.room.*
import com.yiyoubi.app.data.local.AccountEntity

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE user_id = :userId ORDER BY sort_order ASC")
    suspend fun getAll(userId: Int = 0): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Int): AccountEntity?

    @Insert
    suspend fun insert(acc: AccountEntity): Long

    @Update
    suspend fun update(acc: AccountEntity)

    @Delete
    suspend fun delete(acc: AccountEntity)
}
