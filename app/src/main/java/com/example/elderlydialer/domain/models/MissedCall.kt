// app/src/main/java/com/example/elderlydialer/domain/models/MissedCall.kt
package com.example.elderlydialer.domain.models

import com.example.elderlydialer.util.PhoneNumberNormalizer

data class MissedCall(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    val photoUri: String?,
    val count: Int,
    val timestamp: Long,
    val contactId: Long? = null,
    val normalizedNumber: String = PhoneNumberNormalizer.canonical(phoneNumber),
    val isRealContact: Boolean = contactId != null
)