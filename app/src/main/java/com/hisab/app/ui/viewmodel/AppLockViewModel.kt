package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppLockUiState(
    val isLoaded: Boolean = false,
    val hasPin: Boolean = false,
    val isUnlocked: Boolean = false,
    val errorMessage: String? = null
)

class AppLockViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppLockUiState())
    val uiState: StateFlow<AppLockUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                val hasPin = !settings.pinHash.isNullOrBlank()
                _uiState.value = _uiState.value.copy(
                    isLoaded = true,
                    hasPin = hasPin,
                    isUnlocked = if (!hasPin) true else _uiState.value.isUnlocked
                )
            }
        }
    }

    fun submitPin(pin: String) {
        viewModelScope.launch {
            val ok = settingsRepository.verifyPin(pin)
            if (ok) {
                _uiState.value = _uiState.value.copy(isUnlocked = true, errorMessage = null)
            } else {
                _uiState.value = _uiState.value.copy(errorMessage = "ভুল পিন! আবার চেষ্টা করুন।")
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
