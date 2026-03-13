package com.mitch.template.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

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

    val summary = uiState.summary
    if (summary == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("No analytics available")
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Call Analytics (7 days)", style = MaterialTheme.typography.headlineSmall)
        Text("Total calls: ${summary.totalCalls}")
        Text("Incoming: ${summary.incomingCalls}")
        Text("Outgoing: ${summary.outgoingCalls}")
        Text("Missed: ${summary.missedCalls}")
        Text("Total duration: ${summary.totalDurationSeconds}s")
        Text("Average duration: ${summary.averageDurationSeconds}s")
        Text("Most contacted: ${summary.mostContactedNumber ?: "-"}")

        Button(onClick = viewModel::refresh, modifier = Modifier.fillMaxWidth()) {
            Text("Refresh")
        }
    }
}
