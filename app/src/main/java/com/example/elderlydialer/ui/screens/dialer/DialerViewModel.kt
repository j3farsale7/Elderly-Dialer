package com.example.elderlydialer.ui.screens.dialer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.data.contacts.ContactsRepository
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.util.CallHelper
import com.example.elderlydialer.util.KeypadFeedbackController
import com.example.elderlydialer.util.SimHelper
import com.example.elderlydialer.util.SimInfo
import com.example.elderlydialer.util.T9Utils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DialerUiState(
    val enteredNumber: String = "",
    val searchResults: List<Contact> = emptyList(),
    val allContacts: List<Contact> = emptyList()
)

@HiltViewModel
class DialerViewModel @Inject constructor(
    private val keypadFeedback: KeypadFeedbackController,
    private val callHelper: CallHelper,
    private val contactsRepository: ContactsRepository,
    private val simHelper: SimHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(DialerUiState())
    val uiState: StateFlow<DialerUiState> = _uiState.asStateFlow()

    private val _availableSims = MutableStateFlow<List<SimInfo>>(emptyList())
    val availableSims: StateFlow<List<SimInfo>> = _availableSims.asStateFlow()

    init {
        loadContacts()
        loadSims()
    }

    private fun loadContacts() {
        viewModelScope.launch {
            contactsRepository.getContacts().collect { contacts ->
                _uiState.update { it.copy(allContacts = contacts) }
            }
        }
    }

    private fun loadSims() {
        _availableSims.value = simHelper.getAvailableSims()
    }

    fun onDigit(digit: String) {
        _uiState.update { current ->
            val newNumber = current.enteredNumber + digit
            val results = searchContacts(newNumber, current.allContacts)
            current.copy(
                enteredNumber = newNumber,
                searchResults = results
            )
        }
        keypadFeedback.playDigit(digit)
        keypadFeedback.vibrateShort()
    }

    fun onBackspace() {
        _uiState.update { current ->
            if (current.enteredNumber.isNotEmpty()) {
                val newNumber = current.enteredNumber.dropLast(1)
                val results = searchContacts(newNumber, current.allContacts)
                current.copy(
                    enteredNumber = newNumber,
                    searchResults = results
                )
            } else {
                current
            }
        }
        keypadFeedback.vibrateShort()
    }

    fun onLongBackspace() {
        _uiState.update { current ->
            current.copy(
                enteredNumber = "",
                searchResults = emptyList()
            )
        }
        keypadFeedback.vibrateLong()
    }

    fun onCallPressed() {
        val number = _uiState.value.enteredNumber.trim()
        if (number.isEmpty()) return
        callHelper.placeCall(number)
    }

    fun onCallWithSim(simIndex: Int) {
        val number = _uiState.value.enteredNumber.trim()
        if (number.isEmpty()) return

        val sims = _availableSims.value
        if (simIndex < sims.size) {
            callHelper.placeCall(number, sims[simIndex].handle)
        } else {
            callHelper.placeCall(number)
        }
    }

    fun onContactSelected(contact: Contact) {
        callHelper.placeCall(contact.phoneNumber)
    }

    fun clearNumber() {
        _uiState.update { current ->
            current.copy(
                enteredNumber = "",
                searchResults = emptyList()
            )
        }
    }

    private fun searchContacts(input: String, contacts: List<Contact>): List<Contact> {
        if (input.isEmpty()) return emptyList()

        return contacts.filter { contact ->
            val normalizedNumber = contact.phoneNumber.filter { it.isDigit() || it == '+' }
            val numberMatches = normalizedNumber.contains(input)
            val t9Matches = T9Utils.matchesT9(input, contact.name)
            numberMatches || t9Matches
        }.take(5) // Take more, UI will show only 1-2
    }
}