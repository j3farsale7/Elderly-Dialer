package com.example.elderlydialer.ui.screens.addedit

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.elderlydialer.R
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.ui.components.AppTopBar
import com.example.elderlydialer.ui.components.AutoSizeText
import com.example.elderlydialer.ui.components.BigButton
import com.example.elderlydialer.ui.components.LargeConfirmationDialog
import com.example.elderlydialer.ui.components.Spacing
import com.example.elderlydialer.ui.components.pressScale
import com.example.elderlydialer.ui.theme.AnswerGreen
import com.example.elderlydialer.ui.theme.DeclineRed
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import java.io.File

@Composable
fun AddEditScreen(
    onBack: () -> Unit,
    pendingRequest: AddEditRequest? = null,
    onRequestConsumed: () -> Unit = {},
    viewModel: AddEditViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    var showPhotoOptions by remember { mutableStateOf(false) }
    // Saveable: the camera app can cause our activity to be recreated; a plain `remember`
    // lost the file location and the photo that was just taken was silently dropped.
    var cameraImageUri by rememberSaveable { mutableStateOf<String?>(null) }

    // Handle system back button / swipe gesture
    BackHandler {
        viewModel.onBackRequested()
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.onPhotoSelected(it) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        // Capture delegated property in a local val to allow smart casting
        val uri = cameraImageUri
        if (success && uri != null) {
            viewModel.onPhotoSelected(Uri.parse(uri))
        }
    }

    fun createImageUri(): Uri {
        // Only one capture is ever in progress, so clear old captures (they piled up forever before).
        val dir = File(context.cacheDir, "camera").apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }
        }
        val imageFile = File(dir, "contact_photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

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
        onConfirmDuplicate = viewModel::onConfirmDuplicate,
        onDismissDuplicate = viewModel::onDismissDuplicate,
        onPickPhoto = { if (!state.isBusy) showPhotoOptions = true }
    )

    if (showPhotoOptions) {
        PhotoSourceDialog(
            onDismiss = { showPhotoOptions = false },
            onCamera = {
                showPhotoOptions = false
                val uri = createImageUri()
                cameraImageUri = uri.toString()
                try {
                    cameraLauncher.launch(uri)
                } catch (_: ActivityNotFoundException) {
                    // No camera app on this phone: fall back to the gallery.
                    galleryLauncher.launch("image/*")
                }
            },
            onGallery = {
                showPhotoOptions = false
                galleryLauncher.launch("image/*")
            }
        )
    }
}

/** Two big picture tiles (camera / gallery): understandable from the icons alone. */
@Composable
private fun PhotoSourceDialog(
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.choose_photo_source),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                PhotoSourceTile(Icons.Default.PhotoCamera, stringResource(R.string.take_photo), onCamera, Modifier.weight(1f))
                PhotoSourceTile(Icons.Default.PhotoLibrary, stringResource(R.string.choose_from_gallery), onGallery, Modifier.weight(1f))
            }
        },
        confirmButton = {
            BigButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    )
}

@Composable
private fun PhotoSourceTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(interaction, 0.95f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = Spacing.l, horizontal = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(Spacing.s))
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 2,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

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
    onConfirmDuplicate: () -> Unit = {},
    onDismissDuplicate: () -> Unit = {},
    onPickPhoto: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = if (state.isEditing) stringResource(R.string.edit_contact) else stringResource(R.string.add_contact),
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ===== PHOTO: same 3:4 shape as the card it will become =====
            val photoInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .aspectRatio(AppDefaults.CONTACT_CARD_ASPECT_RATIO)
                    .pressScale(photoInteraction, 0.97f)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                    .clickable(interactionSource = photoInteraction, indication = null, onClick = onPickPhoto),
                contentAlignment = Alignment.Center
            ) {
                when {
                    state.isProcessingPhoto -> CircularProgressIndicator(modifier = Modifier.size(64.dp))
                    state.photoModel != null -> AsyncImage(
                        model = state.photoModel,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    else -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(Spacing.m)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(Spacing.s))
                        AutoSizeText(
                            text = stringResource(R.string.tap_to_add_photo),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Camera badge: "tap here to change the picture".
                if (state.photoModel != null && !state.isProcessingPhoto) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(Spacing.s)
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                    }
                }
            }

            BigTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = stringResource(R.string.name),
                icon = Icons.Default.Person,
                keyboardType = KeyboardType.Text
            )

            BigTextField(
                value = state.phoneNumber,
                onValueChange = onPhoneChange,
                label = stringResource(R.string.phone_number),
                icon = Icons.Default.Phone,
                keyboardType = KeyboardType.Phone
            )

            if (state.errorRes != null) {
                Text(
                    text = stringResource(state.errorRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BigButton(
                text = if (state.isSaving) stringResource(R.string.saving) else stringResource(R.string.save),
                icon = Icons.Default.Check,
                onClick = onSaveClick,
                enabled = !state.isBusy,
                containerColor = AnswerGreen,
                contentColor = Color.White
            )

            if (state.isEditing) {
                BigButton(
                    text = stringResource(R.string.delete),
                    icon = Icons.Default.Delete,
                    onClick = onDeleteClick,
                    enabled = !state.isBusy,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = DeclineRed
                )
            }

            Spacer(Modifier.height(Spacing.xl))
        }
    }

    if (state.showDiscardDialog) {
        LargeConfirmationDialog(
            title = stringResource(R.string.unsaved_changes_title),
            message = stringResource(R.string.unsaved_changes_message),
            confirmText = stringResource(R.string.discard),
            dismissText = stringResource(R.string.stay),
            onConfirm = onConfirmDiscard,
            onDismiss = onDismissDiscard,
            confirmColor = DeclineRed
        )
    }

    if (state.showDeleteDialog) {
        LargeConfirmationDialog(
            title = stringResource(R.string.delete_contact_title),
            message = stringResource(R.string.delete_contact_message),
            confirmText = stringResource(R.string.delete),
            dismissText = stringResource(R.string.cancel),
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDelete,
            confirmColor = DeclineRed
        )
    }

    state.duplicateOfName?.let { existingName ->
        LargeConfirmationDialog(
            title = stringResource(R.string.duplicate_number_title),
            message = stringResource(R.string.duplicate_number_message, existingName),
            confirmText = stringResource(R.string.save_anyway),
            dismissText = stringResource(R.string.cancel),
            onConfirm = onConfirmDuplicate,
            onDismiss = onDismissDuplicate
        )
    }
}

@Composable
private fun BigTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    keyboardType: KeyboardType
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp)) },
        textStyle = MaterialTheme.typography.titleLarge,
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun AddEditScreenContentAddPreview() {
    ElderlyDialerTheme {
        AddEditScreenContent(
            state = AddEditUiState(),
            onNameChange = {}, onPhoneChange = {}, onSaveClick = {}, onDeleteClick = {}, onBackClick = {},
            onConfirmDiscard = {}, onDismissDiscard = {}, onConfirmDelete = {}, onDismissDelete = {},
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
                errorRes = R.string.error_name_phone_required
            ),
            onNameChange = {}, onPhoneChange = {}, onSaveClick = {}, onDeleteClick = {}, onBackClick = {},
            onConfirmDiscard = {}, onDismissDiscard = {}, onConfirmDelete = {}, onDismissDelete = {},
            onPickPhoto = {}
        )
    }
}
