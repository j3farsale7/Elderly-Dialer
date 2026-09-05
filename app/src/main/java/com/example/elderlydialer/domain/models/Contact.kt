package com.example.elderlydialer.domain.models

data class Contact(
    val id: Long,
    val name: String,
    val phoneNumber: String,
    val photoUri: String?,
    val isFavorite: Boolean = false
)