// app/src/main/java/com/example/elderlydialer/ui/screens/contacts/ContactsViewModel.kt
package com.example.elderlydialer.ui.screens.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.config.SortMode
import com.example.elderlydialer.data.calllog.CallLogRepository
import com.example.elderlydialer.data.calllog.TopContacts
import com.example.elderlydialer.data.contacts.ContactsRefreshBus
import com.example.elderlydialer.data.contacts.ContactsRepository
import com.example.elderlydialer.data.datastore.SettingsDataStore
import com.example.elderlydialer.data.stats.CallStatsRepository
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.telecom.CallManager
import com.example.elderlydialer.ui.screens.addedit.AddEditCoordinator
import com.example.elderlydialer.util.CallHelper
import com.example.elderlydialer.util.PhoneNumberNormalizer
import com.example.elderlydialer.util.T9Utils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContactsViewModel @Inject constructor(
    private val contactsRepository: ContactsRepository,
    private val callLogRepository: CallLogRepository,
    private val contactsRefreshBus: ContactsRefreshBus,
    private val callHelper: CallHelper,
    private val addEditCoordinator: AddEditCoordinator,
    private val settingsDataStore: SettingsDataStore,
    private val callStatsRepository: CallStatsRepository,
    private val callManager: CallManager
) : ViewModel() {

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _missedCalls = MutableStateFlow<List<MissedCall>>(emptyList())
    val missedCalls: StateFlow<List<MissedCall>> = _missedCalls.asStateFlow()

    private val _topContacts = MutableStateFlow(TopContacts(emptyList(), emptyList()))
    val topContacts: StateFlow<TopContacts> = _topContacts.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _gridColumns = MutableStateFlow(AppDefaults.GRID_COLUMNS)
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    private val _sortMode = MutableStateFlow(AppDefaults.DEFAULT_SORT_MODE)
    val sortMode: StateFlow<SortMode> = _sortMode.asStateFlow()

    private val _longPressCallMs = MutableStateFlow(AppDefaults.LONG_PRESS_CALL_MIN_MS)
    val longPressCallMs: StateFlow<Long> = _longPressCallMs.asStateFlow()

    private val _longPressEditMs = MutableStateFlow(AppDefaults.LONG_PRESS_EDIT_MS)
    val longPressEditMs: StateFlow<Long> = _longPressEditMs.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Contact>>(emptyList())
    val searchResults: StateFlow<List<Contact>> = _searchResults.asStateFlow()

    private var frequencyMap: Map<String, Int> = emptyMap()

    init {
        observeContacts()
        loadCallData()
        observeRefreshEvents()
        observeSettings()
        observeCallStats()
    }

    /**
     * Stats are stored with the number as dialled ("0991…") while contacts are matched by the
     * canonical form ("+963991…"), so the old map never matched and "Frequency" sort did nothing.
     * Key by canonical number and add up the different spellings of the same number.
     */
    private suspend fun reloadFrequencyMap() {
        frequencyMap = callStatsRepository.getAllStats()
            .groupBy { PhoneNumberNormalizer.canonical(it.phoneNumber) }
            .filterKeys { it.isNotEmpty() }
            .mapValues { (_, stats) -> stats.sumOf { it.callCount } }

        _contacts.value = sortContacts(_contacts.value, _sortMode.value)
    }

    private fun observeCallStats() {
        viewModelScope.launch {
            // Any finished call updates the "recent" table, which is our cue to re-count.
            callStatsRepository.getRecentStats(1).collect { reloadFrequencyMap() }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            combine(
                settingsDataStore.sortMode,
                settingsDataStore.gridColumns,
                settingsDataStore.longPressCallMs,
                settingsDataStore.longPressEditMs
            ) { sortStr, grid, callMs, editMs ->
                val mode = SortMode.values().firstOrNull { it.name == sortStr }
                    ?: AppDefaults.DEFAULT_SORT_MODE

                listOf(mode, grid, callMs, editMs)
            }.collect { list ->
                _sortMode.value = list[0] as SortMode
                _gridColumns.value = list[1] as Int
                _longPressCallMs.value = list[2] as Long
                _longPressEditMs.value = list[3] as Long

                if (!_isSearchActive.value) {
                    _contacts.value = sortContacts(_contacts.value, _sortMode.value)
                }
            }
        }
    }

    /** Collected once; the repository pushes a new list whenever contacts change. */
    private fun observeContacts() {
        viewModelScope.launch {
            _isLoading.value = true

            contactsRepository.getContacts().collect { list ->
                _contacts.value = sortContacts(list, _sortMode.value)
                _isLoading.value = false

                if (_isSearchActive.value) {
                    applySearchFilter()
                }
            }
        }
    }

    private fun loadCallData() {
        viewModelScope.launch {
            callLogRepository.getMissedCalls().collect {
                _missedCalls.value = it
            }
        }

        viewModelScope.launch {
            callLogRepository.getTopContacts().collect {
                _topContacts.value = it
            }
        }
    }

    private fun observeRefreshEvents() {
        viewModelScope.launch {
            contactsRefreshBus.refreshEvents.collect {
                contactsRepository.refresh()
                reloadFrequencyMap()
            }
        }
    }

    fun openSearch() {
        _isSearchActive.value = true
        _searchQuery.value = ""
        applySearchFilter()
    }

    fun closeSearch() {
        _isSearchActive.value = false
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applySearchFilter()
    }

    fun onContactCall(contact: Contact) {
        callHelper.placeCall(contact.phoneNumber)
    }

    fun onContactEdit(contact: Contact) {
        if (contact.isRealContact) {
            addEditCoordinator.editContact(contact)
        } else {
            val prefilledName = if (
                contact.name.isNotBlank() &&
                contact.name != contact.phoneNumber
            ) {
                contact.name
            } else {
                null
            }

            addEditCoordinator.newContact(
                number = contact.phoneNumber,
                name = prefilledName
            )
        }
    }

    fun onMissedCallCall(missedCall: MissedCall) {
        callHelper.placeCall(missedCall.phoneNumber)
        dismissMissedCall(missedCall.phoneNumber)
    }

    fun onMissedCallEdit(missedCall: MissedCall) {
        val savedContact = missedCall.contact
        if (savedContact != null) {
            addEditCoordinator.editContact(savedContact)
        } else if (missedCall.isRealContact && missedCall.contactId != null) {
            addEditCoordinator.editContact(
                Contact(
                    id = missedCall.contactId,
                    name = missedCall.name ?: missedCall.phoneNumber,
                    phoneNumber = missedCall.phoneNumber,
                    photoUri = missedCall.photoUri,
                    isRealContact = true
                )
            )
        } else {
            addEditCoordinator.newContact(
                number = missedCall.phoneNumber,
                name = missedCall.name
            )
        }
    }

    fun clearMissedCalls() {
        viewModelScope.launch {
            settingsDataStore.clearMissedCalls()
            callManager.clearMissedCallCount()
        }
    }

    fun dismissMissedCall(phoneNumber: String) {
        viewModelScope.launch {
            settingsDataStore.dismissMissedCall(phoneNumber)
        }
    }

    fun toggleSortMode() {
        viewModelScope.launch {
            settingsDataStore.setSortMode(
                if (_sortMode.value == SortMode.ALPHABETICAL) {
                    SortMode.FREQUENCY.name
                } else {
                    SortMode.ALPHABETICAL.name
                }
            )
        }
    }

    private fun applySearchFilter() {
        val query = _searchQuery.value.trim()

        if (query.isEmpty()) {
            _searchResults.value = _contacts.value
            return
        }

        val digitQuery = query.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        val canonicalQuery = PhoneNumberNormalizer.canonical(digitQuery)

        _searchResults.value = _contacts.value.filter { contact ->
            val nameMatches = contact.name.contains(query, ignoreCase = true)

            val numberMatches = digitQuery.isNotEmpty() && contact.searchKeys.any { key ->
                key.contains(digitQuery, ignoreCase = true) ||
                        digitQuery.contains(key, ignoreCase = true)
            }

            val canonicalMatches = canonicalQuery.isNotEmpty() && (
                    contact.normalizedNumber.contains(canonicalQuery.removePrefix("+")) ||
                            canonicalQuery.contains(contact.normalizedNumber.removePrefix("+"))
                    )

            val t9Matches = T9Utils.matchesT9(query, contact.name)

            nameMatches || numberMatches || canonicalMatches || t9Matches
        }
    }

    private fun sortContacts(contacts: List<Contact>, mode: SortMode): List<Contact> {
        return if (mode == SortMode.ALPHABETICAL) {
            contacts.sortedBy { it.name.lowercase() }
        } else {
            contacts.sortedWith(
                compareByDescending<Contact> {
                    frequencyMap[it.normalizedNumber] ?: 0
                }.thenBy {
                    it.name.lowercase()
                }
            )
        }
    }
}