package com.mitch.template.ui.screens.contacts

import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mitch.template.ui.screens.common.ContactItem
import com.mitch.template.ui.screens.common.PermissionGatedContent

@Composable
fun ContactsScreen(
    viewModel: ContactsViewModel,
    onContactClick: (Long) -> Unit
) {
    PermissionGatedContent(
        permission = Manifest.permission.READ_CONTACTS,
        permissionRationale = "Contacts permission is required to show your contacts."
    ) {
        val uiState by viewModel.uiState.collectAsState()

        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChange,
                label = { Text("Search contacts") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                singleLine = true
            )

            if (uiState.isLoading) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val filtered = if (uiState.query.isBlank()) {
                    uiState.contacts
                } else {
                    val q = uiState.query.trim()
                    uiState.contacts.filter {
                        it.name.contains(q, ignoreCase = true) || it.phoneNumber.contains(q)
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = "No contacts found",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filtered, key = { it.id }) { contact ->
                            ContactItem(
                                contact = contact,
                                onClick = { onContactClick(contact.id) },
                                isFavorite = uiState.favoriteIds.contains(contact.id),
                                onFavoriteClick = { viewModel.toggleFavorite(contact) }
                            )
                            Divider()
                        }
                    }
                }
            }
        }
    }
}
