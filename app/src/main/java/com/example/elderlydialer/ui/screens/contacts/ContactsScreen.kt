package com.example.elderlydialer.ui.screens.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.config.SortMode
import com.example.elderlydialer.data.calllog.TopContacts
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.ui.components.ContactCard
import com.example.elderlydialer.ui.components.EmptyState
import com.example.elderlydialer.ui.components.LoadingState
import com.example.elderlydialer.ui.components.MissedCallsRow
import com.example.elderlydialer.ui.components.TopContactsSection
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

@Composable
fun ContactsScreen(
    searchRequested: Boolean = false,
    onSearchConsumed: () -> Unit = {},
    onAddClick: () -> Unit,
    onSearchClick: () -> Unit,
    viewModel: ContactsViewModel = hiltViewModel()
) {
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
            onClearAllClick = viewModel::clearMissedCalls,
            onContactCall = viewModel::onContactCall,
            onContactEdit = viewModel::onContactEdit,
            onMissedCallCall = viewModel::onMissedCallCall,
            onMissedCallEdit = viewModel::onMissedCallEdit
        )
    }
}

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
    onClearAllClick: () -> Unit,
    onContactCall: (Contact) -> Unit = {},
    onContactEdit: (Contact) -> Unit = {},
    onMissedCallCall: (MissedCall) -> Unit = {},
    onMissedCallEdit: (MissedCall) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ===== TOP BAR =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Search button - far left, big and vivid
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Add contact button - far right, big
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onAddClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.PersonAdd,
                    contentDescription = "Add contact",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // ===== SCROLLABLE CONTENT =====
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Missed calls section - only show if there ARE missed calls
            if (missedCalls.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "Missed Calls",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 16.dp, bottom = 4.dp)
                        )
                        MissedCallsRow(
                            missedCalls = missedCalls,
                            onClearAllClick = onClearAllClick,
                            onMissedCall = onMissedCallCall,
                            onMissedCallEdit = onMissedCallEdit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Top contacts section
            if (topContacts.recent.isNotEmpty() || topContacts.frequent.isNotEmpty()) {
                item {
                    TopContactsSection(
                        recent = topContacts.recent,
                        frequent = topContacts.frequent,
                        onContactCall = onContactCall,
                        onContactEdit = onContactEdit,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // Loading / Empty / Contacts Grid
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingState()
                    }
                }
            } else if (contacts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(message = "No contacts found.\nTap + to add your first contact.")
                    }
                }
            } else {
                item {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((contacts.size / gridColumns + 1) * 180.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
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
            onClearAllClick = {},
            onContactCall = {},
            onContactEdit = {},
            onMissedCallCall = {},
            onMissedCallEdit = {}
        )
    }
}