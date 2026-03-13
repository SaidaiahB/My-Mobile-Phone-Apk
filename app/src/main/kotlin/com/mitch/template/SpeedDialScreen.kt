package com.mitch.template.ui.screens.speeddial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mitch.template.ui.screens.common.ContactItem
import com.mitch.template.ui.screens.common.SpeedDialItem

@Composable
fun SpeedDialScreen(
    viewModel: SpeedDialViewModel,
    onCall: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                IconToggleButton(checked = uiState.theme == "light", onCheckedChange = { viewModel.onThemeChange("light") }) {
                    Icon(Icons.Default.LightMode, contentDescription = "Light Mode")
                }
                IconToggleButton(checked = uiState.theme == "dark", onCheckedChange = { viewModel.onThemeChange("dark") }) {
                    Icon(Icons.Default.DarkMode, contentDescription = "Dark Mode")
                }
                IconToggleButton(checked = uiState.theme == "system", onCheckedChange = { viewModel.onThemeChange("system") }) {
                    Icon(Icons.Default.BrightnessAuto, contentDescription = "System Mode")
                }
            }

            IconButton(onClick = { viewModel.onLayoutChange(if (uiState.layout == "grid") "list" else "grid") }) {
                Icon(
                    imageVector = if (uiState.layout == "grid") Icons.Default.Contacts else Icons.Default.Star,
                    contentDescription = "Change Layout"
                )
            }
        }

        if (uiState.favoriteContacts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Add contacts to your speed dial from the contacts page.",
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        } else if (uiState.layout == "grid") {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 128.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.favoriteContacts.size) { index ->
                    val contact = uiState.favoriteContacts[index]
                    SpeedDialItem(
                        contact = contact,
                        onCall = onCall,
                        onMoveLeft = { viewModel.onReorder(index, index - 1) },
                        onMoveRight = { viewModel.onReorder(index, index + 1) },
                        canMoveLeft = index > 0,
                        canMoveRight = index < uiState.favoriteContacts.size - 1
                    )
                }
            }
        } else { // List layout
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(uiState.favoriteContacts) { contact ->
                    ContactItem(contact = contact, onClick = { onCall(contact.phoneNumber) })
                    Divider()
                }
            }
        }
    }
}