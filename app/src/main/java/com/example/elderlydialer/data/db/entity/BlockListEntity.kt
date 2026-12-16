package com.example.elderlydialer.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "block_list")
data class BlockListEntity(
    @PrimaryKey val phoneNumber: String,
    val blockedAt: Long = System.currentTimeMillis()
)