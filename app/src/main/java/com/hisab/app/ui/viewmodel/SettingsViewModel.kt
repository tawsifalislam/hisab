package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<Settings> = settingsRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())

    fun saveShopAndTemplates(
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        messageTemplate: String,
        halkhataTemplate: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.saveSettings(
                current.copy(
                    shopName = shopName.trim().ifBlank { "আমার দোকান" },
                    shopAddress = shopAddress.trim(),
                    shopPhone = shopPhone.trim(),
                    messageTemplate = messageTemplate.trim().ifBlank { Settings.DEFAULT_MESSAGE_TEMPLATE },
                    halkhataTemplate = halkhataTemplate.trim().ifBlank { Settings.DEFAULT_HALKHATA_TEMPLATE }
                )
            )
            onSaved()
        }
    }

    fun setPin(pin: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.setPin(pin)
            onDone()
        }
    }
}
