package com.example.elderlydialer.ui.screens

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.ui.screens.addedit.AddEditScreen
import com.example.elderlydialer.ui.screens.contacts.ContactsScreen
import com.example.elderlydialer.ui.screens.dialer.DialerScreen
import kotlinx.coroutines.launch

@Composable
fun MainPagerScreen(
    onOpenSettings: () -> Unit,
    viewModel: MainPagerViewModel = hiltViewModel()
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    val addEditRequest by viewModel.addEditCoordinator.request.collectAsState()
    var contactsSearchRequested by remember { mutableStateOf(false) }
    var showAddEdit by remember { mutableStateOf(false) }

    // Watch for Add/Edit requests
    LaunchedEffect(addEditRequest) {
        if (addEditRequest != null) {
            showAddEdit = true
        }
    }

    if (showAddEdit) {
        AddEditScreen(
            onBack = {
                showAddEdit = false
                viewModel.addEditCoordinator.consume()
            },
            pendingRequest = addEditRequest,
            onRequestConsumed = {
                viewModel.addEditCoordinator.consume()
            }
        )
    } else {
        HorizontalPager(state = pagerState) { page ->
            when (page) {
                0 -> DialerScreen(
                    onAddClick = { number ->
                        viewModel.addEditCoordinator.newContact(
                            number = number.ifEmpty { null }
                        )
                    },
                    onOpenContactsSearch = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(1)
                        }
                        contactsSearchRequested = true
                    },
                    onSettingsClick = onOpenSettings
                )

                1 -> ContactsScreen(
                    searchRequested = contactsSearchRequested,
                    onSearchConsumed = { contactsSearchRequested = false },
                    onAddClick = {
                        viewModel.addEditCoordinator.newContact()
                    },
                    onSearchClick = {
                        // Handled internally
                    }
                )
            }
        }
    }
}