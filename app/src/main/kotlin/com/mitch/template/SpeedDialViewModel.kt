package com.mitch.template.ui.screens.speeddial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mitch.template.data.model.Contact
import com.mitch.template.data.repository.PhoneAppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SpeedDialUiState(
    val favoriteContacts: List<Contact> = emptyList(),
    val layout: String = "grid",
    val theme: String = "system"
)

class SpeedDialViewModel(private val repository: PhoneAppRepository) : ViewModel() {

    val uiState: StateFlow<SpeedDialUiState> = combine(
        repository.favoriteContactIds,
        repository.speedDialLayout,
        repository.themePreference
    ) { ids, layout, theme ->
        val allContacts = repository.getContacts()
        val favoriteContacts = ids.mapNotNull { id -> allContacts.find { it.id == id } }
        SpeedDialUiState(favoriteContacts, layout, theme)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpeedDialUiState()
    )

    fun onLayoutChange(layout: String) {
        viewModelScope.launch {
            repository.setSpeedDialLayout(layout)
        }
    }

    fun onThemeChange(theme: String) {
        viewModelScope.launch {
            repository.setThemePreference(theme)
        }
    }

    fun onReorder(fromIndex: Int, toIndex: Int) {
        val favorites = uiState.value.favoriteContacts
        if (fromIndex < 0 || toIndex < 0 || fromIndex >= favorites.size || toIndex >= favorites.size) return

        val mutableList = favorites.toMutableList()
        val item = mutableList.removeAt(fromIndex)
        mutableList.add(toIndex, item)

        viewModelScope.launch {
            repository.saveFavoriteContacts(mutableList)
        }
    }

    companion object {
        fun Factory(repository: PhoneAppRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SpeedDialViewModel(repository) as T
                }
            }
        }
    }
}