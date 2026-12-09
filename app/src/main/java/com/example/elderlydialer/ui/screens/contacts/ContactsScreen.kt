// app/src/main/java/com/example/elderlydialer/ui/screens/contacts/ContactsScreen.kt
package com.example.elderlydialer.ui.screens.contacts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.R
import com.example.elderlydialer.config.SortMode
import com.example.elderlydialer.data.calllog.TopContacts
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.ui.components.CircleActionButton
import com.example.elderlydialer.ui.components.ContactCard
import com.example.elderlydialer.ui.components.EmptyState
import com.example.elderlydialer.ui.components.LoadingState
import com.example.elderlydialer.ui.components.MissedCallsRow
import com.example.elderlydialer.ui.components.SectionHeader
import com.example.elderlydialer.ui.components.Spacing
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import com.example.elderlydialer.ui.theme.MissedRed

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

    // Stable callbacks: method references are new objects on every recomposition, which made
    // every visible card think its inputs changed.
    val onContactCall = remember(viewModel) { { c: Contact -> viewModel.onContactCall(c) } }
    val onContactEdit = remember(viewModel) { { c: Contact -> viewModel.onContactEdit(c) } }
    val onMissedCall = remember(viewModel) { { m: MissedCall -> viewModel.onMissedCallCall(m) } }
    val onMissedEdit = remember(viewModel) { { m: MissedCall -> viewModel.onMissedCallEdit(m) } }
    val onClearMissed = remember(viewModel) { { viewModel.clearMissedCalls() } }
    val onOpenSearch = remember(viewModel) { { viewModel.openSearch() } }
    val onCloseSearch = remember(viewModel) { { viewModel.closeSearch() } }
    val onQueryChange = remember(viewModel) { { q: String -> viewModel.onSearchQueryChange(q) } }

    AnimatedContent(
        targetState = isSearchActive,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.96f)) togetherWith
                    fadeOut(tween(150))
        },
        label = "contactsSearch"
    ) { searching ->
        if (searching) {
            ContactSearchContent(
                query = searchQuery,
                results = searchResults,
                onQueryChange = onQueryChange,
                onClose = onCloseSearch,
                onContactCall = onContactCall,
                onContactEdit = onContactEdit,
                editPressDuration = editMs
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
                onSearchClick = onOpenSearch,
                onOpenDialer = onOpenDialer,
                onClearAllClick = onClearMissed,
                onContactCall = onContactCall,
                onContactEdit = onContactEdit,
                onMissedCallCall = onMissedCall,
                onMissedCallEdit = onMissedEdit
            )
        }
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
        // ===== ACTION BAR: search · dial pad (main, bigger) · add =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CircleActionButton(
                icon = Icons.Default.Search,
                contentDescription = stringResource(R.string.search),
                onClick = onSearchClick
            )
            CircleActionButton(
                icon = Icons.Default.Dialpad,
                contentDescription = stringResource(R.string.dialpad),
                onClick = onOpenDialer,
                size = 76.dp,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
            CircleActionButton(
                icon = Icons.Default.PersonAdd,
                contentDescription = stringResource(R.string.add_contact),
                onClick = onAddClick
            )
        }

        when {
            isLoading && contacts.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingState() }
            }

            contacts.isEmpty() && missedCalls.isEmpty() &&
                    topContacts.recent.isEmpty() && topContacts.frequent.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(message = stringResource(R.string.no_contacts_yet))
                }
            }

            else -> ContactsGrid(
                contacts = contacts,
                missedCalls = missedCalls,
                topContacts = topContacts,
                gridColumns = gridColumns,
                editPressDuration = editPressDuration,
                onClearAllClick = onClearAllClick,
                onContactCall = onContactCall,
                onContactEdit = onContactEdit,
                onMissedCallCall = onMissedCallCall,
                onMissedCallEdit = onMissedCallEdit
            )
        }
    }
}

@Composable
private fun ContactsGrid(
    contacts: List<Contact>,
    missedCalls: List<MissedCall>,
    topContacts: TopContacts,
    gridColumns: Int,
    editPressDuration: Long,
    onClearAllClick: () -> Unit,
    onContactCall: (Contact) -> Unit,
    onContactEdit: (Contact) -> Unit,
    onMissedCallCall: (MissedCall) -> Unit,
    onMissedCallEdit: (MissedCall) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(gridColumns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.m, end = Spacing.m, bottom = Spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        if (missedCalls.isNotEmpty()) {
            item(key = "h_missed", span = { GridItemSpan(gridColumns) }, contentType = "header") {
                SectionHeader(Icons.Default.CallMissed, stringResource(R.string.section_missed), tint = MissedRed)
            }
            item(key = "missed_row", span = { GridItemSpan(gridColumns) }, contentType = "missedRow") {
                MissedCallsRow(
                    missedCalls = missedCalls,
                    onClearAllClick = onClearAllClick,
                    onMissedCall = onMissedCallCall,
                    onMissedCallEdit = onMissedCallEdit,
                    editPressDuration = editPressDuration
                )
            }
        }

        if (topContacts.recent.isNotEmpty()) {
            item(key = "h_recent", span = { GridItemSpan(gridColumns) }, contentType = "header") {
                SectionHeader(Icons.Default.History, stringResource(R.string.section_recent))
            }
            item(key = "recent_row", span = { GridItemSpan(gridColumns) }, contentType = "contactRow") {
                ContactStrip(topContacts.recent, "recent", editPressDuration, onContactCall, onContactEdit)
            }
        }

        if (topContacts.frequent.isNotEmpty()) {
            item(key = "h_frequent", span = { GridItemSpan(gridColumns) }, contentType = "header") {
                SectionHeader(Icons.Default.Star, stringResource(R.string.section_frequent))
            }
            item(key = "frequent_row", span = { GridItemSpan(gridColumns) }, contentType = "contactRow") {
                ContactStrip(topContacts.frequent, "frequent", editPressDuration, onContactCall, onContactEdit)
            }
        }

        if (contacts.isNotEmpty()) {
            item(key = "h_all", span = { GridItemSpan(gridColumns) }, contentType = "header") {
                SectionHeader(Icons.Default.People, stringResource(R.string.section_all_contacts))
            }
            items(
                items = contacts,
                key = { "contact_${it.id}" },
                contentType = { "contact" }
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

/** Horizontal strip of cards (recent / frequent). */
@Composable
private fun ContactStrip(
    contacts: List<Contact>,
    keyPrefix: String,
    editPressDuration: Long,
    onContactCall: (Contact) -> Unit,
    onContactEdit: (Contact) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(
            items = contacts,
            key = { "${keyPrefix}_${it.normalizedNumber}" },
            contentType = { "contact" }
        ) { contact ->
            ContactCard(
                name = contact.name,
                photoUri = contact.photoUri,
                onCall = { onContactCall(contact) },
                onEdit = { onContactEdit(contact) },
                editPressDuration = editPressDuration,
                modifier = Modifier.width(132.dp)
            )
        }
    }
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
            onClearAllClick = {}
        )
    }
}
