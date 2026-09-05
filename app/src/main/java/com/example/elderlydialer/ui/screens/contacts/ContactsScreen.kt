package com.example.elderlydialer.ui.screens.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.Star
import com.example.elderlydialer.config.SortMode
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.data.calllog.TopContacts
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.ui.components.AppTopBar
import com.example.elderlydialer.ui.components.ContactCard
import com.example.elderlydialer.ui.components.EmptyState
import com.example.elderlydialer.ui.components.LoadingState
import com.example.elderlydialer.ui.components.MissedCallsRow
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import androidx.compose.runtime.LaunchedEffect

@Composable
fun ContactsScreen(
    searchRequested: Boolean = false,
    onSearchConsumed: () -> Unit = {},
    onAddClick: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSortClick: () -> Unit,
    viewModel: ContactsViewModel = hiltViewModel()
) {
    // Handle external search request (from Dialer search button)
    LaunchedEffect(searchRequested) {
        if (searchRequested) {
            viewModel.openSearch()
            onSearchConsumed()
        }
    }

    val contacts by viewModel.contacts.collectAsState()
    val missedCalls by viewModel.missedCalls.collectAsState()
    val topContacts by viewModel.topContacts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()

    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    if (isSearchActive) {
        ContactSearchContent(
            query = searchQuery,
            results = searchResults,
            onQueryChange = viewModel::onSearchQueryChange,
            onClose = viewModel::closeSearch,
            onContactCall = viewModel::onContactCall,
            onContactEdit = viewModel::onContactEdit
        )
    } else {
        ContactsScreenContent(
            contacts = contacts,
            missedCalls = missedCalls,
            topContacts = topContacts,
            isLoading = isLoading,
            gridColumns = gridColumns,
            currentSortMode = sortMode,
            onAddClick = onAddClick,
            onSearchClick = viewModel::openSearch,
            onSettingsClick = onSettingsClick,
            onSortClick = viewModel::toggleSortMode,
            onClearAllClick = viewModel::clearMissedCalls,
            onContactCall = viewModel::onContactCall,
            onContactEdit = viewModel::onContactEdit,
            onMissedCallCall = viewModel::onMissedCallCall,
            onMissedCallEdit = viewModel::onMissedCallEdit
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreenContent(
    contacts: List<Contact>,
    missedCalls: List<MissedCall>,
    topContacts: TopContacts,
    isLoading: Boolean,
    gridColumns: Int,
    currentSortMode: SortMode,
    onAddClick: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSortClick: () -> Unit,
    onClearAllClick: () -> Unit,
    onContactCall: (Contact) -> Unit = {},
    onContactEdit: (Contact) -> Unit = {},
    onMissedCallCall: (MissedCall) -> Unit = {},
    onMissedCallEdit: (MissedCall) -> Unit = {}
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = "Contacts",
                actions = {
                    IconButton(onClick = onAddClick) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                    }
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = onSortClick) {
                        val icon = if (currentSortMode == SortMode.ALPHABETICAL) {
                            Icons.Default.Menu
                        } else {
                            Icons.Default.Star
                        }
                        Icon(icon, contentDescription = "Sort mode")
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (missedCalls.isNotEmpty()) {
                MissedCallsRow(
                    missedCalls = missedCalls,
                    onClearAllClick = onClearAllClick,
                    onMissedCall = onMissedCallCall,
                    onMissedCallEdit = onMissedCallEdit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(AppDefaults.MISSED_CALL_SECTION_MAX_HEIGHT_FRACTION)
                )
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingState()
                }
            } else if (contacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(message = "No contacts found.\nTap + to add your first contact.")
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clipToBounds(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Top Contacts Section
                    if (topContacts.recent.isNotEmpty() || topContacts.frequent.isNotEmpty()) {
                        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(gridColumns) }) {
                            TopContactsSection(
                                recent = topContacts.recent,
                                frequent = topContacts.frequent,
                                onContactCall = onContactCall,
                                onContactEdit = onContactEdit
                            )
                        }
                    }

                    items(
                        items = contacts,
                        key = { contact -> contact.id }
                    ) { contact ->
                        ContactCard(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            onCall = { onContactCall(contact) },
                            onEdit = { onContactEdit(contact) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopContactsSection(
    recent: List<Contact>,
    frequent: List<Contact>,
    onContactCall: (Contact) -> Unit,
    onContactEdit: (Contact) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (recent.isNotEmpty()) {
            Text(
                text = "Recent",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 4.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(recent, key = { "recent_${it.id}" }) { contact ->
                    // Use fixed width instead of experimental fillParentMaxWidth
                    Box(modifier = Modifier.width(140.dp)) {
                        ContactCard(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            onCall = { onContactCall(contact) },
                            onEdit = { onContactEdit(contact) }
                        )
                    }
                }
            }
        }

        if (frequent.isNotEmpty()) {
            Text(
                text = "Frequent",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 4.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(frequent, key = { "freq_${it.id}" }) { contact ->
                    // Use fixed width instead of experimental fillParentMaxWidth
                    Box(modifier = Modifier.width(140.dp)) {
                        ContactCard(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            onCall = { onContactCall(contact) },
                            onEdit = { onContactEdit(contact) }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun ContactsScreenContentPreview() {
    ElderlyDialerTheme {
        ContactsScreenContent(
            contacts = listOf(
                Contact(1, "John Doe", "123456789", null),
                Contact(2, "Mary Smith", "987654321", null)
            ),
            missedCalls = listOf(
                MissedCall(10, "Missed Person", "555555555", null, 2, System.currentTimeMillis())
            ),
            topContacts = TopContacts(
                recent = listOf(Contact(1, "John Doe", "123456789", null)),
                frequent = listOf(Contact(2, "Mary Smith", "987654321", null))
            ),
            isLoading = false,
            gridColumns = 3,
            currentSortMode = SortMode.ALPHABETICAL,
            onAddClick = {},
            onSearchClick = {},
            onSettingsClick = {},
            onSortClick = {},
            onClearAllClick = {},
            onContactCall = {},
            onContactEdit = {},
            onMissedCallCall = {},
            onMissedCallEdit = {}
        )
    }
}