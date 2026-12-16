package com.example.elderlydialer.ui.screens.addedit

import com.example.elderlydialer.domain.models.Contact
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed class AddEditRequest {
    data class EditContact(val contact: Contact) : AddEditRequest()
    data class NewContact(
        val number: String? = null,
        val name: String? = null
    ) : AddEditRequest()
}

@Singleton
class AddEditCoordinator @Inject constructor() {

    private val _request = MutableStateFlow<AddEditRequest?>(null)
    val request: StateFlow<AddEditRequest?> = _request.asStateFlow()

    fun editContact(contact: Contact) {
        _request.value = AddEditRequest.EditContact(contact)
    }

    fun newContact(number: String? = null, name: String? = null) {
        _request.value = AddEditRequest.NewContact(number = number, name = name)
    }

    fun consume() {
        _request.value = null
    }
}