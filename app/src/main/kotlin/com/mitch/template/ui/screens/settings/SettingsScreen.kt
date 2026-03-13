package com.mitch.template.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        SettingToggleRow(
            title = "Auto record calls",
            checked = uiState.autoRecordCalls,
            onCheckedChange = viewModel::setAutoRecordCalls
        )

        SettingToggleRow(
            title = "Auto block spam",
            checked = uiState.autoBlockSpam,
            onCheckedChange = viewModel::setAutoBlockSpam
        )

        Text("Recording format", style = MaterialTheme.typography.titleMedium)
        listOf("aac", "mp3", "wav").forEach { format ->
            SettingRadioRow(
                title = format.uppercase(),
                selected = uiState.recordingFormat == format,
                onClick = { viewModel.setRecordingFormat(format) }
            )
        }

        Text("Recording notification sound", style = MaterialTheme.typography.titleMedium)
        listOf("beep", "tone", "voice", "silent").forEach { sound ->
            SettingRadioRow(
                title = sound.replaceFirstChar { it.uppercase() },
                selected = uiState.recordingNotificationSound == sound,
                onClick = { viewModel.setRecordingNotificationSound(sound) }
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title)
        RadioButton(selected = selected, onClick = onClick)
    }
}
