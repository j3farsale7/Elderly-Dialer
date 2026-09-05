// app/src/main/java/com/example/elderlydialer/domain/models/Contact.kt
package com.example.elderlydialer.domain.models

import com.example.elderlydialer.util.PhoneNumberNormalizer

data class Contact(
    val id: Long,
    val name: String,
    val phoneNumber: String,
    val photoUri: String?,
    val isFavorite: Boolean = false,
    val normalizedNumber: String = PhoneNumberNormalizer.canonical(phoneNumber),
    val searchKeys: Set<String> = PhoneNumberNormalizer.searchKeys(phoneNumber),
    val isRealContact: Boolean = true
)