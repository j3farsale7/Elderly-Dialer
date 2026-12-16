// app/src/main/java/com/example/elderlydialer/ui/screens/contacts/ContactSearchScreen.kt
package com.example.elderlydialer.ui.screens.contacts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.elderlydialer.R
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.ui.components.AppTopBar
import com.example.elderlydialer.ui.components.AutoSizeText
import com.example.elderlydialer.ui.components.ContactAvatar
import com.example.elderlydialer.ui.components.EmptyState
import com.example.elderlydialer.ui.components.Spacing
import com.example.elderlydialer.ui.components.contactPress
import com.example.elderlydialer.ui.components.pressScale
import com.example.elderlydialer.ui.theme.AnswerGreen
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

@Composable
fun ContactSearchContent(
    query: String,
    results: List<Contact>,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onContactCall: (Contact) -> Unit = {},
    onContactEdit: (Contact) -> Unit = {},
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS
) {
    BackHandler(onBack = onClose)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AppTopBar(title = stringResource(R.string.search), onBackClick = onClose)

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(30.dp))
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(30.dp))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l)
                .focusRequester(focusRequester)
        )

        if (results.isEmpty()) {
            EmptyState(message = stringResource(R.string.no_results))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                items(
                    items = results,
                    key = { "search_${it.id}" },
                    contentType = { "result" }
                ) { contact ->
                    ContactSearchRow(
                        contact = contact,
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
fun ContactSearchRow(
    contact: Contact,
    onCall: () -> Unit = {},
    onEdit: () -> Unit = {},
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = MaterialTheme.shapes.medium

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.98f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (isPressed) 3.dp else 1.dp,
                color = if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            )
            .contactPress(
                interactionSource = interactionSource,
                onCall = onCall,
                onEdit = onEdit,
                editPressDuration = editPressDuration
            )
            .padding(Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(
            name = contact.name,
            photoUri = contact.photoUri,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.size(80.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            AutoSizeText(
                text = contact.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Default.Call,
            contentDescription = null,
            tint = AnswerGreen,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun ContactSearchContentPreview() {
    ElderlyDialerTheme {
        ContactSearchContent(
            query = "John",
            results = listOf(
                Contact(id = 1, name = "John Doe", phoneNumber = "+123456789", photoUri = null),
                Contact(id = 2, name = "Johnny Smith", phoneNumber = "+987654321", photoUri = null)
            ),
            onQueryChange = {},
            onClose = {}
        )
    }
}
