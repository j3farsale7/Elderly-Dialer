// app/src/main/java/com/example/elderlydialer/ui/screens/contacts/ContactsScreen.kt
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.config.SortMode
import com.example.elderlydialer.data.calllog.TopContacts
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.ui.components.ContactCard
import com.example.elderlydialer.ui.components.EmptyState
import com.example.elderlydialer.ui.components.LoadingState
import com.example.elderlydialer.ui.components.MissedCallsRow
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ContactsScreen(
    searchRequested: Boolean = false,
    onSearchConsumed: () -> Unit = {},
    onAddClick: () -> Unit,
    onOpenDialer: () -> Unit,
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
    val editMs by viewModel.longPressEditMs.collectAsState()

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
            editPressDuration = editMs,
            onAddClick = onAddClick,
            onSearchClick = viewModel::openSearch,
            onOpenDialer = onOpenDialer,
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
    editPressDuration: Long,
    onAddClick: () -> Unit,
    onSearchClick: () -> Unit,
    onOpenDialer: () -> Unit,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onOpenDialer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Dialpad,
                    contentDescription = "Dialpad",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onAddClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "Add",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        if (isLoading && contacts.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingState()
            }
        } else if (
            contacts.isEmpty() &&
            missedCalls.isEmpty() &&
            topContacts.recent.isEmpty() &&
            topContacts.frequent.isEmpty()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    message = "No contacts found.\nTap + to add your first contact."
                )
            }
        } else {
            val hasMissed = missedCalls.isNotEmpty()
            val hasRecent = topContacts.recent.isNotEmpty()
            val hasFrequent = topContacts.frequent.isNotEmpty()
            val hasAll = contacts.isNotEmpty()

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasMissed) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        MissedCallsRow(
                            missedCalls = missedCalls,
                            onClearAllClick = onClearAllClick,
                            onMissedCall = onMissedCallCall,
                            onMissedCallEdit = onMissedCallEdit,
                            editPressDuration = editPressDuration,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (hasMissed && (hasRecent || hasFrequent || hasAll)) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        SectionDivider()
                    }
                }

                if (hasRecent) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = topContacts.recent,
                                key = { "recent_${it.normalizedNumber}" }
                            ) { contact ->
                                Box(modifier = Modifier.width(140.dp)) {
                                    ContactCard(
                                        name = contact.name,
                                        photoUri = contact.photoUri,
                                        onCall = { onContactCall(contact) },
                                        onEdit = { onContactEdit(contact) },
                                        editPressDuration = editPressDuration
                                    )
                                }
                            }
                        }
                    }
                }

                if (hasRecent && (hasFrequent || hasAll)) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        SectionDivider()
                    }
                }

                if (hasFrequent) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = topContacts.frequent,
                                key = { "frequent_${it.normalizedNumber}" }
                            ) { contact ->
                                Box(modifier = Modifier.width(140.dp)) {
                                    ContactCard(
                                        name = contact.name,
                                        photoUri = contact.photoUri,
                                        onCall = { onContactCall(contact) },
                                        onEdit = { onContactEdit(contact) },
                                        editPressDuration = editPressDuration
                                    )
                                }
                            }
                        }
                    }
                }

                if (hasFrequent && hasAll) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        SectionDivider()
                    }
                }

                items(
                    items = contacts,
                    key = { "contact_${it.id}" } // Using Android Contact ID guarantees uniqueness
                ) { contact ->
                    ContactCard(
                        name = contact.name,
                        photoUri = contact.photoUri,
                        onCall = { onContactCall(contact) },
                        onEdit = { onContactEdit(contact) },
                        editPressDuration = editPressDuration
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    Divider(
        color = MaterialTheme.colorScheme.outlineVariant,
        thickness = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    )
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun ContactsScreenContentPreview() {
    ElderlyDialerTheme {
        ContactsScreenContent(
            contacts = listOf(Contact(1, "John", "123", null, normalizedNumber = "+123")),
            missedCalls = emptyList(),
            topContacts = TopContacts(emptyList(), emptyList()),
            isLoading = false,
            gridColumns = 3,
            currentSortMode = SortMode.ALPHABETICAL,
            editPressDuration = 500L,
            onAddClick = {},
            onSearchClick = {},
            onOpenDialer = {},
            onClearAllClick = {},
            onContactCall = {},
            onContactEdit = {},
            onMissedCallCall = {},
            onMissedCallEdit = {}
        )
    }
}