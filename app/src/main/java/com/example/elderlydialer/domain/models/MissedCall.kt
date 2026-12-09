// app/src/main/java/com/example/elderlydialer/domain/models/MissedCall.kt
package com.example.elderlydialer.domain.models

import androidx.compose.runtime.Immutable
import com.example.elderlydialer.util.PhoneNumberNormalizer

/** @Immutable lets Compose skip re-drawing unchanged cards while scrolling. */
@Immutable
data class MissedCall(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    val photoUri: String?,
    val count: Int,
    val timestamp: Long,
    val contactId: Long? = null,
    val normalizedNumber: String = PhoneNumberNormalizer.canonical(phoneNumber),
    val isRealContact: Boolean = contactId != null,
    /** The saved contact for this number, if any (used to open "edit" with the right data). */
    val contact: Contact? = null
)
