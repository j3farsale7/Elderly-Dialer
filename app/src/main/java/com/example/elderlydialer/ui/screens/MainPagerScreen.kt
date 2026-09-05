// app/src/main/java/com/example/elderlydialer/ui/screens/MainPagerScreen.kt
package com.example.elderlydialer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.ui.screens.addedit.AddEditScreen
import com.example.elderlydialer.ui.screens.contacts.ContactsScreen
import com.example.elderlydialer.ui.screens.dialer.DialerScreen

private enum class MainPage {
    CONTACTS,
    DIALER
}

@Composable
fun MainPagerScreen(
    onOpenSettings: () -> Unit,
    viewModel: MainPagerViewModel = hiltViewModel()
) {
    val addEditRequest by viewModel.addEditCoordinator.request.collectAsState()

    var currentPage by remember { mutableStateOf(MainPage.CONTACTS) }
    var contactsSearchRequested by remember { mutableStateOf(false) }
    var showAddEdit by remember { mutableStateOf(false) }

    LaunchedEffect(addEditRequest) {
        if (addEditRequest != null) {
            showAddEdit = true
        }
    }

    BackHandler(
        enabled = (currentPage == MainPage.DIALER || showAddEdit)
    ) {
        if (showAddEdit) {
            // Handled by AddEditScreen's internal BackHandler
        } else if (currentPage == MainPage.DIALER) {
            currentPage = MainPage.CONTACTS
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
        when (currentPage) {
            MainPage.CONTACTS -> {
                ContactsScreen(
                    searchRequested = contactsSearchRequested,
                    onSearchConsumed = { contactsSearchRequested = false },
                    onAddClick = {
                        viewModel.addEditCoordinator.newContact()
                    },
                    onOpenDialer = {
                        currentPage = MainPage.DIALER
                    }
                )
            }

            MainPage.DIALER -> {
                var offsetX by remember { mutableStateOf(0f) }
                val swipeBackModifier = Modifier.pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX > 150) currentPage = MainPage.CONTACTS
                            offsetX = 0f
                        },
                        onDragCancel = { offsetX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            if (dragAmount > 0) offsetX += dragAmount
                        }
                    )
                }

                DialerScreen(
                    onAddClick = { number ->
                        viewModel.addEditCoordinator.newContact(
                            number = number.ifEmpty { null }
                        )
                    },
                    onOpenContactsSearch = {
                        currentPage = MainPage.CONTACTS
                        contactsSearchRequested = true
                    },
                    onSettingsClick = onOpenSettings,
                    modifier = swipeBackModifier
                )
            }
        }
    }
}