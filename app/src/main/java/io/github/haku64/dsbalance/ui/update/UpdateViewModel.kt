package io.github.haku64.dsbalance.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.haku64.dsbalance.data.repository.UpdateRepository
import io.github.haku64.dsbalance.domain.model.UpdateCheckResult
import io.github.haku64.dsbalance.domain.model.UpdateInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UpdateDialogState {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateDialogState
    data object UpToDate : UpdateDialogState
    data class Failed(val message: String) : UpdateDialogState
}

data class UpdateUiState(
    val checking: Boolean = false,
    val dialog: UpdateDialogState? = null,
    val autoCheckEnabled: Boolean = true,
    val ignoredVersion: String? = null,
)

class UpdateViewModel(private val repo: UpdateRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private var checkJob: Job? = null

    init {
        viewModelScope.launch {
            repo.autoCheckEnabled.collect { enabled ->
                _uiState.update { it.copy(autoCheckEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            repo.ignoredVersion.collect { version ->
                _uiState.update { it.copy(ignoredVersion = version) }
            }
        }
    }

    /** 回到前台时调用：仅在开启自动检查且距上次检查满 24 小时时静默检查。 */
    fun onAppForeground() {
        if (_uiState.value.checking) return
        viewModelScope.launch {
            if (!repo.shouldAutoCheck()) return@launch
            runCheck(silent = true)
        }
    }

    fun checkManually() {
        if (_uiState.value.checking) return
        runCheck(silent = false)
    }

    private fun runCheck(silent: Boolean) {
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            _uiState.update { it.copy(checking = true) }
            val result = repo.checkForUpdate()
            _uiState.update { it.copy(checking = false) }
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val ignored = _uiState.value.ignoredVersion == result.info.version
                    if (!silent || !ignored) {
                        _uiState.update { it.copy(dialog = UpdateDialogState.UpdateAvailable(result.info)) }
                    }
                }

                UpdateCheckResult.UpToDate -> if (!silent) {
                    _uiState.update { it.copy(dialog = UpdateDialogState.UpToDate) }
                }

                is UpdateCheckResult.Failure -> if (!silent) {
                    _uiState.update { it.copy(dialog = UpdateDialogState.Failed(result.message)) }
                }
            }
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(dialog = null) }
    }

    fun ignoreCurrentVersion() {
        val dialog = _uiState.value.dialog
        if (dialog is UpdateDialogState.UpdateAvailable) {
            viewModelScope.launch { repo.ignoreVersion(dialog.info.version) }
        }
        _uiState.update { it.copy(dialog = null) }
    }

    fun setAutoCheckEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoCheckEnabled(enabled) }
    }
}
