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
import com.example.elderlydialer.ui.screens.addedit.AddEditCoordinator
import com.example.elderlydialer.util.CallHelper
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
    private val callStatsRepository: CallStatsRepository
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

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Contact>>(emptyList())
    val searchResults: StateFlow<List<Contact>> = _searchResults.asStateFlow()

    private var frequencyMap: Map<String, Int> = emptyMap()

    init {
        loadContacts(showLoading = true)
        loadCallData()
        observeRefreshEvents()
        observeSettings()
        loadFrequencyMap()
    }

    private fun loadFrequencyMap() {
        viewModelScope.launch {
            val stats = callStatsRepository.getAllStats()
            frequencyMap = stats.associate { stat ->
                stat.phoneNumber to stat.callCount
            }
            // Re-sort after loading frequency data
            _contacts.value = sortContacts(_contacts.value, _sortMode.value)
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            combine(
                settingsDataStore.sortMode,
                settingsDataStore.gridColumns
            ) { sortStr, grid ->
                val mode = SortMode.values().firstOrNull { it.name == sortStr } ?: AppDefaults.DEFAULT_SORT_MODE
                mode to grid
            }.collect { (mode, grid) ->
                _sortMode.value = mode
                _gridColumns.value = grid

                if (!_isSearchActive.value) {
                    _contacts.value = sortContacts(_contacts.value, mode)
                }
            }
        }
    }

    private fun loadContacts(showLoading: Boolean) {
        viewModelScope.launch {
            if (showLoading) {
                _isLoading.value = true
            }

            contactsRepository.getContacts().collect { contactList ->
                _contacts.value = sortContacts(contactList, _sortMode.value)
                _isLoading.value = false

                if (_isSearchActive.value) {
                    applySearchFilter()
                }
            }
        }
    }

    private fun loadCallData() {
        viewModelScope.launch {
            callLogRepository.getMissedCalls().collect { missed ->
                _missedCalls.value = missed
            }
        }
        viewModelScope.launch {
            callLogRepository.getTopContacts().collect { top ->
                _topContacts.value = top
            }
        }
    }

    private fun observeRefreshEvents() {
        viewModelScope.launch {
            contactsRefreshBus.refreshEvents.collect {
                loadContacts(showLoading = false)
                loadFrequencyMap()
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
        addEditCoordinator.editContact(contact)
    }

    fun onMissedCallCall(missedCall: MissedCall) {
        callHelper.placeCall(missedCall.phoneNumber)
        dismissMissedCall(missedCall.phoneNumber)
    }

    fun onMissedCallEdit(missedCall: MissedCall) {
        addEditCoordinator.newContact(
            number = missedCall.phoneNumber,
            name = missedCall.name
        )
    }

    fun clearMissedCalls() {
        viewModelScope.launch {
            settingsDataStore.clearMissedCalls()
        }
    }

    fun dismissMissedCall(phoneNumber: String) {
        viewModelScope.launch {
            settingsDataStore.dismissMissedCall(phoneNumber)
        }
    }

    fun toggleSortMode() {
        viewModelScope.launch {
            val newMode = if (_sortMode.value == SortMode.ALPHABETICAL) {
                SortMode.FREQUENCY
            } else {
                SortMode.ALPHABETICAL
            }
            settingsDataStore.setSortMode(newMode.name)
        }
    }

    private fun applySearchFilter() {
        val query = _searchQuery.value.trim()
        val allContacts = _contacts.value

        if (query.isEmpty()) {
            _searchResults.value = allContacts
            return
        }

        val normalizedQueryDigits = query.filter { it.isDigit() || it == '+' }

        _searchResults.value = allContacts.filter { contact ->
            val nameMatches = contact.name.contains(query, ignoreCase = true)

            val normalizedNumber = contact.phoneNumber.filter { it.isDigit() || it == '+' }
            val numberMatches = normalizedQueryDigits.isNotEmpty() &&
                    normalizedNumber.contains(normalizedQueryDigits)

            nameMatches || numberMatches
        }
    }

    private fun sortContacts(contacts: List<Contact>, mode: SortMode): List<Contact> {
        return when (mode) {
            SortMode.ALPHABETICAL -> contacts.sortedBy { it.name.lowercase() }
            SortMode.FREQUENCY -> contacts.sortedWith(
                compareByDescending<Contact> { contact ->
                    val normalized = contact.phoneNumber.filter { it.isDigit() || it == '+' }
                    frequencyMap[normalized] ?: 0
                }.thenBy { it.name.lowercase() }
            )
        }
    }
}