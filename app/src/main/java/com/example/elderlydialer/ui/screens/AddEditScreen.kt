package com.example.elderlydialer.ui.screens.addedit

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.elderlydialer.ui.components.AppTopBar
import com.example.elderlydialer.ui.components.LargeButton
import com.example.elderlydialer.ui.components.LargeConfirmationDialog
import com.example.elderlydialer.ui.theme.DeclineRed
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

@Composable
fun AddEditScreen(
    onBack: () -> Unit,
    pendingRequest: AddEditRequest? = null,
    onRequestConsumed: () -> Unit = {},
    viewModel: AddEditViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.navigateBack) {
        if (state.navigateBack) {
            onBack()
            viewModel.onNavigatedBack()
        }
    }

    LaunchedEffect(pendingRequest) {
        when (val request = pendingRequest) {
            null -> Unit
            is AddEditRequest.EditContact -> {
                viewModel.startEdit(request.contact)
                onRequestConsumed()
            }
            is AddEditRequest.NewContact -> {
                viewModel.startAdd(
                    prefilledNumber = request.number,
                    prefilledName = request.name
                )
                onRequestConsumed()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.onPhotoSelected(it) }
    }

    AddEditScreenContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onPhoneChange = viewModel::onPhoneChange,
        onSaveClick = viewModel::onSavePressed,
        onDeleteClick = viewModel::onDeletePressed,
        onBackClick = viewModel::onBackRequested,
        onConfirmDiscard = viewModel::onConfirmDiscard,
        onDismissDiscard = viewModel::onDismissDiscard,
        onConfirmDelete = viewModel::onConfirmDelete,
        onDismissDelete = viewModel::onDismissDelete,
        onPickPhoto = { photoPickerLauncher.launch("image/*") }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreenContent(
    state: AddEditUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onBackClick: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onPickPhoto: () -> Unit
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = if (state.isEditing) "Edit Contact" else "Add Contact",
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Photo area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onPickPhoto() },
                contentAlignment = Alignment.Center
            ) {
                if (state.photoUri != null) {
                    AsyncImage(
                        model = state.photoUri,
                        contentDescription = "Contact photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Tap to add photo",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text("Name") },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.phoneNumber,
                onValueChange = onPhoneChange,
                label = { Text("Phone number") },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            LargeButton(
                text = if (state.isSaving) "Saving..." else "Save",
                onClick = onSaveClick,
                enabled = !state.isSaving
            )

            if (state.isEditing) {
                LargeButton(
                    text = "Delete",
                    onClick = onDeleteClick,
                    enabled = !state.isSaving,
                    containerColor = DeclineRed
                )
            }
        }
    }

    if (state.showDiscardDialog) {
        LargeConfirmationDialog(
            title = "Unsaved changes",
            message = "Discard changes and leave?",
            confirmText = "Discard",
            dismissText = "Stay",
            onConfirm = onConfirmDiscard,
            onDismiss = onDismissDiscard
        )
    }

    if (state.showDeleteDialog) {
        LargeConfirmationDialog(
            title = "Delete contact",
            message = "This will delete the contact from this phone.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDelete
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun AddEditScreenContentAddPreview() {
    ElderlyDialerTheme {
        AddEditScreenContent(
            state = AddEditUiState(),
            onNameChange = {},
            onPhoneChange = {},
            onSaveClick = {},
            onDeleteClick = {},
            onBackClick = {},
            onConfirmDiscard = {},
            onDismissDiscard = {},
            onConfirmDelete = {},
            onDismissDelete = {},
            onPickPhoto = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun AddEditScreenContentEditPreview() {
    ElderlyDialerTheme {
        AddEditScreenContent(
            state = AddEditUiState(
                contactId = 1,
                name = "John Doe",
                phoneNumber = "+123456789",
                isEditing = true,
                errorMessage = "Name and phone number are required."
            ),
            onNameChange = {},
            onPhoneChange = {},
            onSaveClick = {},
            onDeleteClick = {},
            onBackClick = {},
            onConfirmDiscard = {},
            onDismissDiscard = {},
            onConfirmDelete = {},
            onDismissDelete = {},
            onPickPhoto = {}
        )
    }
}