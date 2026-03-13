package com.mitch.template.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mitch.template.data.repository.PhoneAppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val autoRecordCalls: Boolean = false,
    val autoBlockSpam: Boolean = true,
    val recordingFormat: String = "aac",
    val recordingNotificationSound: String = "beep"
)

class SettingsViewModel(
    private val repository: PhoneAppRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.autoRecordCalls,
                repository.autoBlockSpam,
                repository.recordingFormat,
                repository.recordingNotificationSound
            ) { autoRecord, autoBlockSpam, recordingFormat, recordingSound ->
                SettingsUiState(
                    autoRecordCalls = autoRecord,
                    autoBlockSpam = autoBlockSpam,
                    recordingFormat = recordingFormat,
                    recordingNotificationSound = recordingSound
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun setAutoRecordCalls(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoRecordCalls(enabled) }
    }

    fun setAutoBlockSpam(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoBlockSpam(enabled) }
    }

    fun setRecordingFormat(format: String) {
        viewModelScope.launch { repository.setRecordingFormat(format) }
    }

    fun setRecordingNotificationSound(sound: String) {
        viewModelScope.launch { repository.setRecordingNotificationSound(sound) }
    }

    companion object {
        fun Factory(repository: PhoneAppRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(repository) as T
                }
            }
        }
    }
}
