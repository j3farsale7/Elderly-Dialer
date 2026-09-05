package com.example.elderlydialer.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "call_stats")
data class CallStatEntity(
    @PrimaryKey val phoneNumber: String,
    val contactId: Long?,
    val callCount: Int,
    val lastCallTimestamp: Long,
    val totalDurationSeconds: Long = 0,
    val lastCallType: Int = 0 // 1=Incoming, 2=Outgoing, 3=Missed
)