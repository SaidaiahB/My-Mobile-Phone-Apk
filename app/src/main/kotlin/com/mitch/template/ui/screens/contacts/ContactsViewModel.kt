package com.mitch.template.ui.screens.contacts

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

data class ContactsUiState(
    val isLoading: Boolean = true,
    val contacts: List<Contact> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val query: String = ""
)

class ContactsViewModel(
    private val repository: PhoneAppRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactsUiState())
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    init {
        refresh()
        observeFavorites()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val contacts = repository.getContacts()
            _uiState.update { it.copy(isLoading = false, contacts = contacts) }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun toggleFavorite(contact: Contact) {
        viewModelScope.launch {
            val currentFavorites = _uiState.value.favoriteIds.toMutableSet()
            if (!currentFavorites.add(contact.id)) {
                currentFavorites.remove(contact.id)
            }
            val favoriteContacts = _uiState.value.contacts.filter { currentFavorites.contains(it.id) }
            repository.saveFavoriteContacts(favoriteContacts)
            _uiState.update { it.copy(favoriteIds = currentFavorites) }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            repository.favoriteContactIds.collect { ids ->
                _uiState.update { it.copy(favoriteIds = ids.toSet()) }
            }
        }
    }

    companion object {
        fun Factory(repository: PhoneAppRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ContactsViewModel(repository) as T
                }
            }
        }
    }
}
