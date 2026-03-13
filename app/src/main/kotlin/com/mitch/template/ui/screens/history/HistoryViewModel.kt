package com.mitch.template.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mitch.template.data.model.CallLogEntry
import com.mitch.template.data.repository.PhoneAppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = true,
    val callLog: List<CallLogEntry> = emptyList(),
    val blockedNumbers: Set<String> = emptySet()
)

class HistoryViewModel(
    private val repository: PhoneAppRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        refresh()
        observeBlockedNumbers()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val logs = repository.getCallLog()
            _uiState.update { it.copy(isLoading = false, callLog = logs) }
        }
    }

    fun blockNumber(number: String) {
        viewModelScope.launch {
            repository.blockNumber(number)
            refresh()
        }
    }

    fun unblockNumber(number: String) {
        viewModelScope.launch {
            repository.unblockNumber(number)
            refresh()
        }
    }

    private fun observeBlockedNumbers() {
        viewModelScope.launch {
            repository.blockedNumbers.collect { blocked ->
                _uiState.update { it.copy(blockedNumbers = blocked) }
            }
        }
    }

    companion object {
        fun Factory(repository: PhoneAppRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(repository) as T
                }
            }
        }
    }
}
