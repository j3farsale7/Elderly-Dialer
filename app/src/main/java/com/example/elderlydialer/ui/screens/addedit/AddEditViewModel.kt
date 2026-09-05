package com.example.elderlydialer.ui.screens.addedit

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.data.contacts.ContactsRefreshBus
import com.example.elderlydialer.data.contacts.ContactsRepository
import com.example.elderlydialer.domain.models.Contact
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddEditUiState(
    val contactId: Long? = null,
    val name: String = "",
    val phoneNumber: String = "",
    val photoUri: String? = null,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val hasUnsavedChanges: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val navigateBack: Boolean = false
)

@HiltViewModel
class AddEditViewModel @Inject constructor(
    private val contactsRepository: ContactsRepository,
    private val contactsRefreshBus: ContactsRefreshBus
) : ViewModel() {

    private val _state = MutableStateFlow(AddEditUiState())
    val state: StateFlow<AddEditUiState> = _state.asStateFlow()

    private var originalName = ""
    private var originalPhone = ""
    private var originalPhotoUri: String? = null

    fun startAdd(prefilledNumber: String? = null, prefilledName: String? = null) {
        originalName = prefilledName.orEmpty()
        originalPhone = prefilledNumber.orEmpty()
        originalPhotoUri = null

        _state.value = AddEditUiState(
            name = originalName,
            phoneNumber = originalPhone
        )
    }

    fun startEdit(contact: Contact) {
        originalName = contact.name
        originalPhone = contact.phoneNumber
        originalPhotoUri = contact.photoUri

        _state.value = AddEditUiState(
            contactId = contact.id,
            name = contact.name,
            phoneNumber = contact.phoneNumber,
            photoUri = contact.photoUri,
            isEditing = true
        )
    }

    fun onNameChange(name: String) {
        _state.update { current ->
            current.copy(
                name = name,
                errorMessage = null,
                hasUnsavedChanges = name != originalName ||
                        current.phoneNumber != originalPhone ||
                        current.photoUri != originalPhotoUri
            )
        }
    }

    fun onPhoneChange(phone: String) {
        val filtered = phone.filter { char ->
            char.isDigit() || char in "+*#,"
        }

        _state.update { current ->
            current.copy(
                phoneNumber = filtered,
                errorMessage = null,
                hasUnsavedChanges = current.name != originalName ||
                        filtered != originalPhone ||
                        current.photoUri != originalPhotoUri
            )
        }
    }

    fun onPhotoSelected(uri: Uri) {
        _state.update { current ->
            current.copy(
                photoUri = uri.toString(),
                hasUnsavedChanges = current.name != originalName ||
                        current.phoneNumber != originalPhone ||
                        uri.toString() != originalPhotoUri
            )
        }
    }

    fun onBackRequested() {
        if (_state.value.hasUnsavedChanges) {
            _state.update { it.copy(showDiscardDialog = true) }
        } else {
            finishAndReset()
        }
    }

    fun onConfirmDiscard() {
        finishAndReset()
    }

    fun onDismissDiscard() {
        _state.update { it.copy(showDiscardDialog = false) }
    }

    fun onDeletePressed() {
        _state.update { it.copy(showDeleteDialog = true) }
    }

    fun onDismissDelete() {
        _state.update { it.copy(showDeleteDialog = false) }
    }

    fun onSavePressed() {
        val currentState = _state.value
        val name = currentState.name.trim()
        val phone = currentState.phoneNumber.trim()

        if (name.isEmpty() || phone.isEmpty()) {
            _state.update {
                it.copy(errorMessage = "Name and phone number are required.")
            }
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSaving = true,
                    errorMessage = null
                )
            }

            if (currentState.isEditing && currentState.contactId != null) {
                // Update existing contact
                contactsRepository.updateContact(
                    contactId = currentState.contactId,
                    name = name,
                    phoneNumber = phone
                ).fold(
                    onSuccess = {
                        // Save photo if changed
                        if (currentState.photoUri != null && currentState.photoUri != originalPhotoUri) {
                            contactsRepository.updateContactPhoto(currentState.contactId, currentState.photoUri!!)
                        }
                        contactsRefreshBus.requestRefresh()
                        finishAndReset()
                    },
                    onFailure = { error ->
                        _state.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = error.message ?: "Could not save contact."
                            )
                        }
                    }
                )
            } else {
                // Create new contact
                contactsRepository.createContact(
                    name = name,
                    phoneNumber = phone
                ).fold(
                    onSuccess = { newContactId ->
                        // Save photo if provided
                        if (newContactId > 0 && currentState.photoUri != null) {
                            contactsRepository.updateContactPhoto(newContactId, currentState.photoUri!!)
                        }
                        contactsRefreshBus.requestRefresh()
                        finishAndReset()
                    },
                    onFailure = { error ->
                        _state.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = error.message ?: "Could not save contact."
                            )
                        }
                    }
                )
            }
        }
    }

    fun onConfirmDelete() {
        val contactId = _state.value.contactId

        if (contactId == null) {
            _state.update { it.copy(showDeleteDialog = false) }
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSaving = true,
                    errorMessage = null
                )
            }

            contactsRepository.deleteContact(contactId)
                .onSuccess {
                    contactsRefreshBus.requestRefresh()
                    finishAndReset()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isSaving = false,
                            showDeleteDialog = false,
                            errorMessage = error.message ?: "Could not delete contact."
                        )
                    }
                }
        }
    }

    fun onNavigatedBack() {
        _state.update { it.copy(navigateBack = false) }
    }

    private fun finishAndReset() {
        originalName = ""
        originalPhone = ""
        originalPhotoUri = null

        _state.value = AddEditUiState(
            navigateBack = true
        )
    }
}