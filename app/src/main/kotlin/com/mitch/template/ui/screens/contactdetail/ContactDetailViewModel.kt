package com.mitch.template.ui.screens.contactdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mitch.template.data.model.Contact
import com.mitch.template.data.repository.PhoneAppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContactDetailUiState(
    val isLoading: Boolean = true,
    val contact: Contact? = null,
    val editedName: String = "",
    val editedNumber: String = "",
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteSuccess: Boolean = false
)

class ContactDetailViewModel(
    private val contactId: Long,
    private val repository: PhoneAppRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactDetailUiState())
    val uiState: StateFlow<ContactDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val contact = repository.getContactById(contactId)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    contact = contact,
                    editedName = contact?.name.orEmpty(),
                    editedNumber = contact?.phoneNumber.orEmpty(),
                    saveSuccess = false,
                    deleteSuccess = false
                )
            }
        }
    }

    fun onNameChange(newName: String) {
        _uiState.update { it.copy(editedName = newName, saveSuccess = false) }
    }

    fun onNumberChange(newNumber: String) {
        _uiState.update {
            it.copy(
                editedNumber = newNumber.filter { c -> c.isDigit() || c == '+' || c == '#' || c == '*' },
                saveSuccess = false
            )
        }
    }

    fun save() {
        val current = _uiState.value
        if (current.editedName.isBlank() || current.editedNumber.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveSuccess = false) }
            val ok = repository.updateContact(contactId, current.editedName.trim(), current.editedNumber.trim())
            _uiState.update { it.copy(isSaving = false, saveSuccess = ok) }
            if (ok) {
                load()
            }
        }
    }

    fun deleteContact() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, deleteSuccess = false) }
            val deleted = repository.deleteContact(contactId)
            _uiState.update { it.copy(isDeleting = false, deleteSuccess = deleted) }
        }
    }

    companion object {
        fun Factory(contactId: Long, repository: PhoneAppRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ContactDetailViewModel(contactId, repository) as T
                }
            }
        }
    }
}
