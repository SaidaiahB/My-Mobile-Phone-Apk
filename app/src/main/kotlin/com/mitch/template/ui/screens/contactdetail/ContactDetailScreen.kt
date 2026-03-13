package com.mitch.template.ui.screens.contactdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ContactDetailScreen(
    viewModel: ContactDetailViewModel,
    onCall: (String) -> Unit,
    onDeleted: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.deleteSuccess) {
        if (uiState.deleteSuccess) {
            onDeleted()
        }
    }

    if (uiState.isLoading) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val contact = uiState.contact
    if (contact == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Contact not found")
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Contact details", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = uiState.editedName,
            onValueChange = viewModel::onNameChange,
            label = { Text("Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = uiState.editedNumber,
            onValueChange = viewModel::onNumberChange,
            label = { Text("Phone number") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = { onCall(uiState.editedNumber) },
            modifier = Modifier.fillMaxWidth(),
            enabled = uiState.editedNumber.isNotBlank()
        ) {
            Icon(Icons.Default.Call, contentDescription = null)
            Text(text = "  Call")
        }

        Button(
            onClick = viewModel::save,
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isSaving && uiState.editedName.isNotBlank() && uiState.editedNumber.isNotBlank()
        ) {
            Text(if (uiState.isSaving) "Saving..." else "Save")
        }

        Button(
            onClick = viewModel::deleteContact,
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isDeleting,
        ) {
            Text(if (uiState.isDeleting) "Deleting..." else "Delete Contact")
        }

        if (uiState.saveSuccess) {
            Text(
                text = "Saved",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
