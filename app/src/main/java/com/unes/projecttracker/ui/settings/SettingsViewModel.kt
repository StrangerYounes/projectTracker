package com.unes.projecttracker.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unes.projecttracker.data.preferences.AppSettings
import com.unes.projecttracker.data.preferences.SettingsRepository
import com.unes.projecttracker.data.preferences.ThemeMode
import com.unes.projecttracker.data.repository.DataTransfer
import com.unes.projecttracker.ui.container
import com.unes.projecttracker.ui.util.UiMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isWorking: Boolean = false,
    val message: UiMessage? = null,
    val confirmRestoreUri: Uri? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val dataTransfer: DataTransfer
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) = settingsRepository.setThemeMode(mode)
    fun setDynamicColor(enabled: Boolean) = settingsRepository.setDynamicColor(enabled)

    fun backupAll(uri: Uri) = run { dataTransfer.backupAll(uri) }
    fun exportCsv(uri: Uri) = run { dataTransfer.exportCsv(null, uri) }

    fun requestRestore(uri: Uri) = _uiState.update { it.copy(confirmRestoreUri = uri) }
    fun cancelRestore() = _uiState.update { it.copy(confirmRestoreUri = null) }
    fun confirmRestore() {
        val uri = _uiState.value.confirmRestoreUri ?: return
        _uiState.update { it.copy(confirmRestoreUri = null) }
        run { dataTransfer.restore(uri) }
    }

    private fun run(block: suspend () -> String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            val text = block()
            _uiState.update { it.copy(isWorking = false, message = UiMessage(text)) }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(container.settingsRepository, container.dataTransfer) }
        }
    }
}
