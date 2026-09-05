package com.example.elderlydialer.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    val addEditRequest by viewModel.addEditCoordinator.request.collectAsState()

    var contactsSearchRequested by remember { mutableStateOf(false) }

    LaunchedEffect(addEditRequest) {
        if (addEditRequest != null) {
            pagerState.animateScrollToPage(2)
        }
    }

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
                    // Already handled internally
                },
                onSettingsClick = onOpenSettings,
                onSortClick = {
                    // Handled internally by ContactsViewModel
                }
            )

            2 -> AddEditScreen(
                onBack = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(1)
                    }
                },
                pendingRequest = addEditRequest,
                onRequestConsumed = {
                    viewModel.addEditCoordinator.consume()
                }
            )
        }
    }
}