// app/src/main/java/com/example/elderlydialer/domain/models/Contact.kt
package com.example.elderlydialer.domain.models

import androidx.compose.runtime.Immutable
import com.example.elderlydialer.util.PhoneNumberNormalizer

/** @Immutable lets Compose skip re-drawing unchanged cards while scrolling. */
@Immutable
data class Contact(
    val id: Long,
    val name: String,
    val phoneNumber: String,
    val photoUri: String?,
    val isFavorite: Boolean = false,
    val normalizedNumber: String = PhoneNumberNormalizer.canonical(phoneNumber),
    val searchKeys: Set<String> = PhoneNumberNormalizer.searchKeys(phoneNumber),
    val isRealContact: Boolean = true,
    /** The raw contact that owns [phoneNumber]. Edits and photos are written here. */
    val rawContactId: Long? = null,
    /** The exact phone data row shown as [phoneNumber], so editing changes this number and not another one. */
    val phoneDataId: Long? = null
)
