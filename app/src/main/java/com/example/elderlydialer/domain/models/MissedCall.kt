package com.example.elderlydialer.domain.models

data class MissedCall(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    val photoUri: String?,
    val count: Int,
    val timestamp: Long
)