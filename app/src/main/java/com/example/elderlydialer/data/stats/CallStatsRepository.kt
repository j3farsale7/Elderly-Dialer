package com.example.elderlydialer.data.stats

import com.example.elderlydialer.data.db.dao.CallStatDao
import com.example.elderlydialer.data.db.entity.CallStatEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallStatsRepository @Inject constructor(
    private val callStatDao: CallStatDao
) {
    suspend fun recordCall(phoneNumber: String, contactId: Long?, durationSeconds: Long, callType: Int) {
        val normalized = phoneNumber.filter { it.isDigit() || it == '+' }
        if (normalized.isEmpty()) return

        val existing = callStatDao.getByNumber(normalized)
        val newStat = if (existing != null) {
            existing.copy(
                callCount = existing.callCount + 1,
                lastCallTimestamp = System.currentTimeMillis(),
                totalDurationSeconds = existing.totalDurationSeconds + durationSeconds,
                lastCallType = callType
            )
        } else {
            CallStatEntity(
                phoneNumber = normalized,
                contactId = contactId,
                callCount = 1,
                lastCallTimestamp = System.currentTimeMillis(),
                totalDurationSeconds = durationSeconds,
                lastCallType = callType
            )
        }
        callStatDao.upsert(newStat)
    }

    fun getRecentStats(limit: Int): Flow<List<CallStatEntity>> = callStatDao.getRecentContacts(limit)

    fun getFrequentStats(limit: Int): Flow<List<CallStatEntity>> = callStatDao.getFrequentContacts(limit)

    suspend fun getAllStats(): List<CallStatEntity> = callStatDao.getAllStats()

}