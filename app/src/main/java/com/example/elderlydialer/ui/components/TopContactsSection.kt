package com.example.elderlydialer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.elderlydialer.domain.models.Contact

@Composable
fun TopContactsSection(
    recent: List<Contact>,
    frequent: List<Contact>,
    onContactCall: (Contact) -> Unit,
    onContactEdit: (Contact) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (recent.isNotEmpty()) {
            Text(
                text = "Recent",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                items(recent, key = { "recent_${it.id}" }) { contact ->
                    Box(modifier = Modifier.width(140.dp)) {
                        ContactCard(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            onCall = { onContactCall(contact) },
                            onEdit = { onContactEdit(contact) }
                        )
                    }
                }
            }
        }

        if (frequent.isNotEmpty()) {
            Text(
                text = "Frequent",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                items(frequent, key = { "freq_${it.id}" }) { contact ->
                    Box(modifier = Modifier.width(140.dp)) {
                        ContactCard(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            onCall = { onContactCall(contact) },
                            onEdit = { onContactEdit(contact) }
                        )
                    }
                }
            }
        }
    }
}