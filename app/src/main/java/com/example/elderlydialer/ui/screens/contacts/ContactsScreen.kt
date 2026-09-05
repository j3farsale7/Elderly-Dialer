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
import androidx.compose.ui.tooling.preview.Preview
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

@Composable
fun ContactsScreen(
    searchRequested: Boolean = false, onSearchConsumed: () -> Unit = {},
    onAddClick: () -> Unit, onSearchClick: () -> Unit,
    viewModel: ContactsViewModel = hiltViewModel()
) {
    LaunchedEffect(searchRequested) { if (searchRequested) { viewModel.openSearch(); onSearchConsumed() } }
    val contacts by viewModel.contacts.collectAsState()
    val missedCalls by viewModel.missedCalls.collectAsState()
    val topContacts by viewModel.topContacts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()
    val callMs by viewModel.longPressCallMs.collectAsState()
    val editMs by viewModel.longPressEditMs.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    if (isSearchActive) {
        ContactSearchContent(searchQuery, searchResults, viewModel::onSearchQueryChange, viewModel::closeSearch, viewModel::onContactCall, viewModel::onContactEdit)
    } else {
        ContactsScreenContent(contacts, missedCalls, topContacts, isLoading, gridColumns, sortMode, callMs, editMs, onAddClick, viewModel::openSearch, viewModel::clearMissedCalls, viewModel::onContactCall, viewModel::onContactEdit, viewModel::onMissedCallCall, viewModel::onMissedCallEdit)
    }
}

@Composable
fun ContactsScreenContent(
    contacts: List<Contact>, missedCalls: List<MissedCall>, topContacts: TopContacts,
    isLoading: Boolean, gridColumns: Int, currentSortMode: SortMode,
    callPressDuration: Long, editPressDuration: Long,
    onAddClick: () -> Unit, onSearchClick: () -> Unit, onClearAllClick: () -> Unit,
    onContactCall: (Contact) -> Unit = {}, onContactEdit: (Contact) -> Unit = {},
    onMissedCallCall: (MissedCall) -> Unit = {}, onMissedCallEdit: (MissedCall) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top Bar
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(onClick = onSearchClick), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Search, "Search", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(onClick = onAddClick), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PersonAdd, "Add", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
            }
        }

        if (isLoading && contacts.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingState() }
        } else if (contacts.isEmpty() && missedCalls.isEmpty() && topContacts.recent.isEmpty() && topContacts.frequent.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { EmptyState("No contacts found.\nTap + to add your first contact.") }
        } else {
            // SINGLE LAZY VERTICAL GRID - Extremely fast, no nested scrolling, no hardcoded heights
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (missedCalls.isNotEmpty()) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        MissedCallsRow(missedCalls, onClearAllClick, onMissedCallCall, onMissedCallEdit, callPressDuration, editPressDuration, Modifier.fillMaxWidth())
                    }
                }

                if (topContacts.recent.isNotEmpty()) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        Text("Recent", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    }
                    item(span = { GridItemSpan(gridColumns) }) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(topContacts.recent, key = { "r_${it.id}" }) { c ->
                                Box(Modifier.width(140.dp)) { ContactCard(c.name, c.photoUri, { onContactCall(c) }, { onContactEdit(c) }, callPressDuration, editPressDuration) }
                            }
                        }
                    }
                }

                if (topContacts.frequent.isNotEmpty()) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        Text("Frequent", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    }
                    item(span = { GridItemSpan(gridColumns) }) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(topContacts.frequent, key = { "f_${it.id}" }) { c ->
                                Box(Modifier.width(140.dp)) { ContactCard(c.name, c.photoUri, { onContactCall(c) }, { onContactEdit(c) }, callPressDuration, editPressDuration) }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(gridColumns) }) {
                    Text("All Contacts", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                }

                items(contacts, key = { it.id }) { contact ->
                    ContactCard(contact.name, contact.photoUri, { onContactCall(contact) }, { onContactEdit(contact) }, callPressDuration, editPressDuration)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable fun ContactsScreenContentPreview() { ElderlyDialerTheme { ContactsScreenContent(listOf(Contact(1, "John", "123", null)), emptyList(), TopContacts(emptyList(), emptyList()), false, 3, SortMode.ALPHABETICAL, 1000, 2000, {}, {}, {}, {}, {}, {}, {}) } }