package com.example.elderlydialer.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.elderlydialer.data.db.entity.BlockListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockListDao {
    @Query("SELECT * FROM block_list ORDER BY blockedAt DESC")
    fun getAllBlocked(): Flow<List<BlockListEntity>>

    @Query("SELECT * FROM block_list WHERE phoneNumber = :phoneNumber LIMIT 1")
    suspend fun getByNumber(phoneNumber: String): BlockListEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun blockNumber(entity: BlockListEntity)

    @Query("DELETE FROM block_list WHERE phoneNumber = :phoneNumber")
    suspend fun unblockNumber(phoneNumber: String)

    @Query("DELETE FROM block_list")
    suspend fun clearAll()
}