package com.mitch.template.ui.screens.history

import android.Manifest
import android.provider.CallLog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mitch.template.data.model.CallLogEntry
import com.mitch.template.ui.screens.common.PermissionGatedContent

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onLogClick: (String) -> Unit
) {
    PermissionGatedContent(
        permission = Manifest.permission.READ_CALL_LOG,
        permissionRationale = "Call log permission is required to show call history."
    ) {
        val uiState by viewModel.uiState.collectAsState()

        if (uiState.isLoading) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
            return@PermissionGatedContent
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh call history")
                    }
                }
            }

            if (uiState.callLog.isEmpty()) {
                item {
                    Text(
                        text = "No call history",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                items(uiState.callLog, key = { "${it.number}-${it.date}" }) { entry ->
                    HistoryItem(
                        entry = entry,
                        onClick = { onLogClick(entry.number) },
                        onBlock = { viewModel.blockNumber(entry.number) }
                    )
                    Divider()
                }
            }

            if (uiState.blockedNumbers.isNotEmpty()) {
                item {
                    Text(
                        text = "Blocked numbers",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(uiState.blockedNumbers.toList().sorted()) { number ->
                    BlockedNumberItem(number = number, onUnblock = { viewModel.unblockNumber(number) })
                    Divider()
                }
            }
        }
    }
}

@Composable
private fun HistoryItem(
    entry: CallLogEntry,
    onClick: () -> Unit,
    onBlock: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = when (entry.type) {
            CallLog.Calls.INCOMING_TYPE -> Icons.Default.CallReceived
            CallLog.Calls.OUTGOING_TYPE -> Icons.Default.CallMade
            CallLog.Calls.MISSED_TYPE -> Icons.Default.CallMissed
            else -> Icons.Default.Phone
        }

        Icon(imageVector = icon, contentDescription = null)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(text = entry.number, style = MaterialTheme.typography.bodyLarge)
            Text(text = entry.formattedDate, style = MaterialTheme.typography.bodySmall)
        }

        IconButton(onClick = onBlock) {
            Icon(Icons.Default.Block, contentDescription = "Block number")
        }
    }
}

@Composable
private fun BlockedNumberItem(
    number: String,
    onUnblock: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = number, modifier = Modifier.weight(1f))
            IconButton(onClick = onUnblock) {
                Icon(Icons.Default.Block, contentDescription = "Unblock number")
            }
        }
    }
}
