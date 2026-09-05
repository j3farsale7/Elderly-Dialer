// app/src/main/java/com/example/elderlydialer/data/stats/BlockListRepository.kt
package com.example.elderlydialer.data.stats

import com.example.elderlydialer.data.db.dao.BlockListDao
import com.example.elderlydialer.data.db.entity.BlockListEntity
import com.example.elderlydialer.util.PhoneNumberNormalizer
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlockListRepository @Inject constructor(
    private val blockListDao: BlockListDao
) {
    fun getAllBlocked(): Flow<List<BlockListEntity>> = blockListDao.getAllBlocked()

    suspend fun isBlocked(phoneNumber: String): Boolean {
        val normalized = PhoneNumberNormalizer.canonical(phoneNumber)
        if (normalized.isEmpty()) return false
        return blockListDao.getByNumber(normalized) != null
    }

    suspend fun blockNumber(phoneNumber: String) {
        val normalized = PhoneNumberNormalizer.canonical(phoneNumber)
        if (normalized.isEmpty()) return

        blockListDao.blockNumber(
            BlockListEntity(phoneNumber = normalized)
        )
    }

    suspend fun unblockNumber(phoneNumber: String) {
        val normalized = PhoneNumberNormalizer.canonical(phoneNumber)
        if (normalized.isEmpty()) return

        blockListDao.unblockNumber(normalized)
    }
}