package com.example.elderlydialer.ui.screens.addedit

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.R
import com.example.elderlydialer.data.contacts.ContactNotFoundException
import com.example.elderlydialer.data.contacts.ContactsRefreshBus
import com.example.elderlydialer.data.contacts.ContactsRepository
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.util.ContactPhotoProcessor
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class AddEditUiState(
    val contactId: Long? = null,
    val name: String = "",
    val phoneNumber: String = "",
    /** Photo the contact already has (content:// uri). */
    val photoUri: String? = null,
    /** Newly picked photo, already rotated/cropped/shrunk and ready to save. */
    val newPhoto: ByteArray? = null,
    val isProcessingPhoto: Boolean = false,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    @StringRes val errorRes: Int? = null,
    val hasUnsavedChanges: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    /** Non-null = "this number is already saved as <name>" dialog is showing. */
    val duplicateOfName: String? = null,
    val navigateBack: Boolean = false
) {
    /** What the photo box should display. */
    val photoModel: Any? get() = newPhoto ?: photoUri
    val isBusy: Boolean get() = isSaving || isProcessingPhoto
}

@HiltViewModel
class AddEditViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val contactsRepository: ContactsRepository,
    private val contactsRefreshBus: ContactsRefreshBus,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = MutableStateFlow(AddEditUiState())
    val state: StateFlow<AddEditUiState> = _state.asStateFlow()

    /** The contact as it was when editing started (null when adding). */
    private var original: Contact? = null
    private var originalName = ""
    private var originalPhone = ""

    /**
     * Bumped every time a form is opened or closed. A save/delete/photo job that finishes after
     * the user already left (or opened another contact) must not touch the new form — before,
     * a late save set "navigateBack" on the *next* form and closed it instantly.
     */
    private var session = 0

    init {
        restoreForm()
    }

    fun startAdd(prefilledNumber: String? = null, prefilledName: String? = null) {
        session++
        original = null
        originalName = prefilledName.orEmpty()
        originalPhone = prefilledNumber?.let(::cleanPhoneInput).orEmpty()

        _state.value = AddEditUiState(
            name = originalName,
            phoneNumber = originalPhone
        )
        saveForm()
    }

    fun startEdit(contact: Contact) {
        session++
        original = contact
        originalName = contact.name
        originalPhone = contact.phoneNumber

        _state.value = AddEditUiState(
            contactId = contact.id,
            name = contact.name,
            phoneNumber = contact.phoneNumber,
            photoUri = contact.photoUri,
            isEditing = true
        )
        saveForm()
    }

    fun onNameChange(name: String) {
        _state.update { it.copy(name = name, errorRes = null).withDirtyFlag() }
        saveForm()
    }

    fun onPhoneChange(phone: String) {
        _state.update { it.copy(phoneNumber = cleanPhoneInput(phone), errorRes = null).withDirtyFlag() }
        saveForm()
    }

    /** Called with a gallery/camera uri. The image is processed right away, while we still have permission to read it. */
    fun onPhotoSelected(uri: Uri) {
        val mySession = session
        _state.update { it.copy(isProcessingPhoto = true, errorRes = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { ContactPhotoProcessor.process(appContext.contentResolver, uri) }
            }
            if (mySession != session) return@launch

            result.fold(
                onSuccess = { bytes ->
                    _state.update { it.copy(newPhoto = bytes, isProcessingPhoto = false).withDirtyFlag() }
                },
                onFailure = {
                    _state.update { it.copy(isProcessingPhoto = false, errorRes = R.string.error_photo_failed) }
                }
            )
        }
    }

    fun onBackRequested() {
        val current = _state.value
        when {
            current.isSaving -> Unit // let the save finish; it closes the screen itself
            current.hasUnsavedChanges -> _state.update { it.copy(showDiscardDialog = true) }
            else -> finishAndReset()
        }
    }

    fun onConfirmDiscard() = finishAndReset()

    fun onDismissDiscard() {
        _state.update { it.copy(showDiscardDialog = false) }
    }

    fun onDeletePressed() {
        _state.update { it.copy(showDeleteDialog = true) }
    }

    fun onDismissDelete() {
        _state.update { it.copy(showDeleteDialog = false) }
    }

    fun onSavePressed() = save(allowDuplicate = false)

    fun onConfirmDuplicate() {
        _state.update { it.copy(duplicateOfName = null) }
        save(allowDuplicate = true)
    }

    fun onDismissDuplicate() {
        _state.update { it.copy(duplicateOfName = null) }
    }

    private fun save(allowDuplicate: Boolean) {
        val current = _state.value
        // Guard *synchronously*: a fast double-tap used to start two saves = two identical contacts.
        if (current.isBusy) return

        val name = current.name.trim()
        val phone = current.phoneNumber.trim()

        if (name.isEmpty() || phone.isEmpty()) {
            _state.update { it.copy(errorRes = R.string.error_name_phone_required) }
            return
        }
        if (phone.none { it.isDigit() }) {
            _state.update { it.copy(errorRes = R.string.error_invalid_number) }
            return
        }

        val mySession = session
        val editing = original
        _state.update { it.copy(isSaving = true, errorRes = null) }

        viewModelScope.launch {
            if (!allowDuplicate) {
                val numberChanged = editing == null || phone != originalPhone
                val existing = if (numberChanged) {
                    contactsRepository.currentSnapshot().findByNumber(phone)
                } else {
                    null
                }
                if (existing != null && existing.id != editing?.id) {
                    if (mySession == session) {
                        _state.update { it.copy(isSaving = false, duplicateOfName = existing.name) }
                    }
                    return@launch
                }
            }

            val result: Result<Unit> = if (editing != null) {
                contactsRepository.updateContact(editing, name, phone, current.newPhoto)
            } else {
                contactsRepository.createContact(name, phone, current.newPhoto).map { }
            }

            if (mySession != session) return@launch

            result.fold(
                onSuccess = {
                    contactsRefreshBus.requestRefresh()
                    finishAndReset()
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            isSaving = false,
                            errorRes = if (error is ContactNotFoundException) {
                                R.string.error_contact_missing
                            } else {
                                R.string.error_save_failed
                            }
                        )
                    }
                }
            )
        }
    }

    fun onConfirmDelete() {
        val contact = original
        if (contact == null || _state.value.isBusy) {
            _state.update { it.copy(showDeleteDialog = false) }
            return
        }

        val mySession = session
        _state.update { it.copy(isSaving = true, showDeleteDialog = false, errorRes = null) }

        viewModelScope.launch {
            val result = contactsRepository.deleteContact(contact)
            if (mySession != session) return@launch

            result
                .onSuccess {
                    contactsRefreshBus.requestRefresh()
                    finishAndReset()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isSaving = false,
                            errorRes = if (error is ContactNotFoundException) {
                                R.string.error_contact_missing
                            } else {
                                R.string.error_delete_failed
                            }
                        )
                    }
                }
        }
    }

    fun onNavigatedBack() {
        _state.update { it.copy(navigateBack = false) }
    }

    private fun finishAndReset() {
        session++
        original = null
        originalName = ""
        originalPhone = ""
        savedStateHandle.remove<Boolean>(KEY_ACTIVE)

        _state.value = AddEditUiState(navigateBack = true)
    }

    private fun AddEditUiState.withDirtyFlag(): AddEditUiState = copy(
        hasUnsavedChanges = name != originalName ||
                phoneNumber != originalPhone ||
                newPhoto != null
    )

    // ---------------------------------------------------------------------------------------
    // Survive the app being killed while the camera is open (common on low-memory phones).
    // The new photo itself is re-delivered by the camera result, so it is not stored here.
    // ---------------------------------------------------------------------------------------

    private fun saveForm() {
        val s = _state.value
        savedStateHandle[KEY_ACTIVE] = true
        savedStateHandle[KEY_NAME] = s.name
        savedStateHandle[KEY_PHONE] = s.phoneNumber
        savedStateHandle[KEY_ORIGINAL_NAME] = originalName
        savedStateHandle[KEY_ORIGINAL_PHONE] = originalPhone
        savedStateHandle[KEY_PHOTO_URI] = s.photoUri
        savedStateHandle[KEY_CONTACT_ID] = original?.id
        savedStateHandle[KEY_RAW_CONTACT_ID] = original?.rawContactId
        savedStateHandle[KEY_PHONE_DATA_ID] = original?.phoneDataId
    }

    private fun restoreForm() {
        if (savedStateHandle.get<Boolean>(KEY_ACTIVE) != true) return

        originalName = savedStateHandle[KEY_ORIGINAL_NAME] ?: ""
        originalPhone = savedStateHandle[KEY_ORIGINAL_PHONE] ?: ""
        val photoUri: String? = savedStateHandle[KEY_PHOTO_URI]
        val contactId: Long? = savedStateHandle[KEY_CONTACT_ID]

        original = contactId?.let {
            Contact(
                id = it,
                name = originalName,
                phoneNumber = originalPhone,
                photoUri = photoUri,
                rawContactId = savedStateHandle[KEY_RAW_CONTACT_ID],
                phoneDataId = savedStateHandle[KEY_PHONE_DATA_ID]
            )
        }

        _state.value = AddEditUiState(
            contactId = contactId,
            name = savedStateHandle[KEY_NAME] ?: "",
            phoneNumber = savedStateHandle[KEY_PHONE] ?: "",
            photoUri = photoUri,
            isEditing = contactId != null
        ).withDirtyFlag()
    }

    private companion object {
        const val KEY_ACTIVE = "addedit_active"
        const val KEY_NAME = "addedit_name"
        const val KEY_PHONE = "addedit_phone"
        const val KEY_ORIGINAL_NAME = "addedit_original_name"
        const val KEY_ORIGINAL_PHONE = "addedit_original_phone"
        const val KEY_PHOTO_URI = "addedit_photo_uri"
        const val KEY_CONTACT_ID = "addedit_contact_id"
        const val KEY_RAW_CONTACT_ID = "addedit_raw_contact_id"
        const val KEY_PHONE_DATA_ID = "addedit_phone_data_id"

        /**
         * Keeps digits and dial symbols. Arabic-Indic digits (٠١٢…/۰۱۲…) from an Arabic keyboard
         * are converted to 0-9 — otherwise they were saved as-is and could not be dialled or matched.
         */
        fun cleanPhoneInput(input: String): String = buildString {
            for (ch in input) {
                val converted = when (ch) {
                    in '٠'..'٩' -> '0' + (ch - '٠')
                    in '۰'..'۹' -> '0' + (ch - '۰')
                    else -> ch
                }
                if (converted in '0'..'9' || converted in "+*#,") append(converted)
            }
        }
    }
}
