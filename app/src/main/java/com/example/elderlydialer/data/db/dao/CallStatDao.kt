package com.example.elderlydialer.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.elderlydialer.data.db.entity.CallStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CallStatDao {
    @Query("SELECT * FROM call_stats ORDER BY callCount DESC LIMIT :limit")
    fun getFrequentContacts(limit: Int): Flow<List<CallStatEntity>>

    @Query("SELECT * FROM call_stats ORDER BY lastCallTimestamp DESC LIMIT :limit")
    fun getRecentContacts(limit: Int): Flow<List<CallStatEntity>>

    @Query("SELECT * FROM call_stats")
    suspend fun getAllStats(): List<CallStatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: CallStatEntity)

    @Query("SELECT * FROM call_stats WHERE phoneNumber = :phoneNumber LIMIT 1")
    suspend fun getByNumber(phoneNumber: String): CallStatEntity?

    @Query("DELETE FROM call_stats")
    suspend fun clearAll()
}