package com.mitch.template.ui.screens.call

import android.telecom.Call
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.gestures.detectTapGestures

@Composable
fun CallScreen(
    viewModel: CallViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var isKeypadVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(1f))

        Text(text = uiState.number, style = MaterialTheme.typography.headlineLarge)
        Text(
            text = when (uiState.state) {
                Call.STATE_RINGING -> "Incoming Call"
                Call.STATE_DIALING -> "Dialing..."
                Call.STATE_ACTIVE -> "Active"
                Call.STATE_HOLDING -> "On Hold"
                Call.STATE_DISCONNECTED -> "Ended"
                else -> "Connecting..."
            },
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(vertical = 32.dp)
        )

        if (uiState.isConference) {
            Text(
                text = "Conference call (${uiState.participantCount} participants)",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (uiState.duration.isNotEmpty() && uiState.state == Call.STATE_ACTIVE) {
            Text(
                text = uiState.duration,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        if (isKeypadVisible && uiState.state == Call.STATE_ACTIVE) {
            DtmfKeypad(
                onDtmfDown = { viewModel.onDtmfDown(it) },
                onDtmfUp = { viewModel.onDtmfUp() },
                onHide = { isKeypadVisible = false },
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        if (uiState.state != Call.STATE_RINGING && uiState.state != Call.STATE_DISCONNECTED) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FilledTonalButton(onClick = { viewModel.toggleMute() }) {
                    Icon(
                        if (uiState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute"
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (uiState.state == Call.STATE_HOLDING) viewModel.unhold() else viewModel.hold()
                    },
                    colors = if (uiState.state == Call.STATE_HOLDING) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    }
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Hold")
                }

                FilledTonalButton(onClick = { isKeypadVisible = !isKeypadVisible }) {
                    Icon(Icons.Default.Dialpad, contentDescription = "Keypad")
                }

                if (uiState.canMerge && uiState.state != Call.STATE_RINGING) {
                    FilledTonalButton(onClick = { viewModel.mergeConferenceCall() }) {
                        Text("Merge")
                    }
                }

                FilledTonalButton(
                    onClick = { viewModel.toggleRecording() },
                    colors = if (uiState.isRecording) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    }
                ) {
                    Icon(Icons.Default.FiberManualRecord, contentDescription = "Record")
                }

                FilledTonalButton(
                    onClick = { viewModel.toggleSpeaker() },
                    colors = if (uiState.isSpeakerOn) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    }
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = "Speaker")
                }
            }
        }

        Row(
            modifier = Modifier.padding(vertical = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            if (uiState.state == Call.STATE_RINGING) {
                Button(onClick = { viewModel.answer() }) {
                    Text("Answer")
                }
            }

            if (uiState.state != Call.STATE_DISCONNECTED) {
                Button(
                    onClick = {
                        if (uiState.state == Call.STATE_RINGING) viewModel.reject() else viewModel.hangup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(
                        Icons.Default.CallEnd,
                        contentDescription = "End Call",
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DtmfKeypad(
    onDtmfDown: (Char) -> Unit,
    onDtmfUp: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
        listOf('*', '0', '#')
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { char ->
                    androidx.compose.material3.TextButton(
                        onClick = {},
                        modifier = Modifier
                            .size(72.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        try {
                                            onDtmfDown(char)
                                            awaitRelease()
                                        } finally {
                                            onDtmfUp()
                                        }
                                    }
                                )
                            },
                        shape = CircleShape,
                    ) {
                        Text(
                            text = char.toString(),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            }
        }
        androidx.compose.material3.TextButton(onClick = onHide) {
            Icon(Icons.Default.KeyboardHide, contentDescription = "Hide Keypad")
        }
    }
}