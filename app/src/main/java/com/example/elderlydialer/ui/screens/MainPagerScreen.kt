// app/src/main/java/com/example/elderlydialer/ui/screens/MainPagerScreen.kt
package com.example.elderlydialer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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

    // Saveable: these used to reset whenever this screen left composition (e.g. opening Settings
    // from the dialer and coming back landed on Contacts; rotating/theme change closed the form).
    var currentPage by rememberSaveable { mutableStateOf(MainPage.CONTACTS) }
    var contactsSearchRequested by rememberSaveable { mutableStateOf(false) }
    var showAddEdit by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(addEditRequest) {
        if (addEditRequest != null) {
            showAddEdit = true
        }
    }

    // While the add/edit form is open, its own BackHandler handles back.
    BackHandler(enabled = currentPage == MainPage.DIALER && !showAddEdit) {
        currentPage = MainPage.CONTACTS
    }

    val target = if (showAddEdit) MainView.ADD_EDIT else when (currentPage) {
        MainPage.CONTACTS -> MainView.CONTACTS
        MainPage.DIALER -> MainView.DIALER
    }
    // Slide direction follows reading direction (mirrored in Arabic).
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    AnimatedContent(
        targetState = target,
        transitionSpec = {
            val duration = 320
            when {
                // Form rises from below like a sheet, and sinks back when closed.
                targetState == MainView.ADD_EDIT ->
                    (slideInVertically(tween(duration)) { it / 5 } + fadeIn(tween(duration))) togetherWith
                            fadeOut(tween(duration / 2))
                initialState == MainView.ADD_EDIT ->
                    fadeIn(tween(duration)) togetherWith
                            (slideOutVertically(tween(duration)) { it / 5 } + fadeOut(tween(duration / 2)))
                // Contacts -> dial pad moves "forward", back moves "backward".
                targetState == MainView.DIALER ->
                    (slideInHorizontally(tween(duration)) { dir * it } + fadeIn(tween(duration))) togetherWith
                            (slideOutHorizontally(tween(duration)) { -dir * it / 4 } + fadeOut(tween(duration)))
                else ->
                    (slideInHorizontally(tween(duration)) { -dir * it / 4 } + fadeIn(tween(duration))) togetherWith
                            (slideOutHorizontally(tween(duration)) { dir * it } + fadeOut(tween(duration)))
            }
        },
        label = "mainPager"
    ) { view ->
        when (view) {
            MainView.ADD_EDIT -> AddEditScreen(
                onBack = {
                    showAddEdit = false
                    viewModel.addEditCoordinator.consume()
                },
                pendingRequest = addEditRequest,
                onRequestConsumed = {
                    viewModel.addEditCoordinator.consume()
                }
            )

            MainView.CONTACTS -> ContactsScreen(
                searchRequested = contactsSearchRequested,
                onSearchConsumed = { contactsSearchRequested = false },
                onAddClick = {
                    viewModel.addEditCoordinator.newContact()
                },
                onOpenDialer = {
                    currentPage = MainPage.DIALER
                }
            )

            MainView.DIALER -> {
                var offsetX by remember { mutableStateOf(0f) }
                val swipeBackModifier = Modifier.pointerInput(dir) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX > 150) currentPage = MainPage.CONTACTS
                            offsetX = 0f
                        },
                        onDragCancel = { offsetX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            // Swipe "back" = right in English, left in Arabic.
                            val towardsBack = dragAmount * dir
                            if (towardsBack > 0) offsetX += towardsBack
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

private enum class MainView { CONTACTS, DIALER, ADD_EDIT }
