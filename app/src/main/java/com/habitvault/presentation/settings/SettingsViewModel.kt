package com.habitvault.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitvault.core.util.BackupManager
import com.habitvault.core.util.ImportResult
import com.habitvault.data.local.db.HabitVaultDatabase
import com.habitvault.data.repository.UserPreferencesRepository
import com.habitvault.presentation.common.theme.AppThemeChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SettingsEvent {
    data class ShowSnackbar(val message: String) : SettingsEvent()
    data class ShareExportJson(val jsonString: String) : SettingsEvent()
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val backupManager: BackupManager,
    private val database: HabitVaultDatabase
) : ViewModel() {

    private val _eventFlow = MutableSharedFlow<SettingsEvent>()
    val eventFlow: SharedFlow<SettingsEvent> = _eventFlow.asSharedFlow()

    val selectedTheme: StateFlow<AppThemeChoice> = userPreferencesRepository.selectedTheme
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppThemeChoice.EMERALD
        )

    val cardDensity: StateFlow<String> = userPreferencesRepository.cardDensity
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "NORMAL"
        )

    val defaultTab: StateFlow<String> = userPreferencesRepository.defaultTab
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "home"
        )

    val reminderTime: StateFlow<String> = userPreferencesRepository.reminderTime
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "20:00"
        )

    fun setTheme(themeChoice: AppThemeChoice) {
        viewModelScope.launch {
            userPreferencesRepository.setTheme(themeChoice)
        }
    }

    fun setCardDensity(density: String) {
        viewModelScope.launch {
            userPreferencesRepository.setCardDensity(density)
        }
    }

    fun setDefaultTab(tab: String) {
        viewModelScope.launch {
            userPreferencesRepository.setDefaultTab(tab)
        }
    }

    fun setReminderTime(time: String) {
        viewModelScope.launch {
            userPreferencesRepository.setReminderTime(time)
        }
    }

    fun exportBackupJson() {
        viewModelScope.launch {
            try {
                val json = backupManager.exportToJson()
                _eventFlow.emit(SettingsEvent.ShareExportJson(json))
            } catch (e: Exception) {
                _eventFlow.emit(SettingsEvent.ShowSnackbar("Export failed: ${e.localizedMessage}"))
            }
        }
    }

    fun importBackupJson(jsonContent: String) {
        viewModelScope.launch {
            try {
                when (val result = backupManager.importFromJson(jsonContent)) {
                    is ImportResult.Success -> {
                        _eventFlow.emit(
                            SettingsEvent.ShowSnackbar(
                                "Backup restored: ${result.habitsImported} habits & ${result.completionsImported} completions imported."
                            )
                        )
                    }
                    is ImportResult.Error -> {
                        _eventFlow.emit(SettingsEvent.ShowSnackbar(result.message))
                    }
                }
            } catch (e: Exception) {
                _eventFlow.emit(SettingsEvent.ShowSnackbar("Import error: ${e.localizedMessage}"))
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            try {
                database.clearAllTables()
                userPreferencesRepository.setCompletedOnboarding(false)
                _eventFlow.emit(SettingsEvent.ShowSnackbar("App data completely reset."))
            } catch (e: Exception) {
                _eventFlow.emit(SettingsEvent.ShowSnackbar("Reset failed: ${e.localizedMessage}"))
            }
        }
    }
}
