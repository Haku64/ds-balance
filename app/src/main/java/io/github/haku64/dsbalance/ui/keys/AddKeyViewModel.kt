package io.github.haku64.dsbalance.ui.keys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.haku64.dsbalance.data.repository.AddKeyResult
import io.github.haku64.dsbalance.data.repository.BalanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddKeyUiState(
    val alias: String = "",
    val key: String = "",
    val keyVisible: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

class AddKeyViewModel(private val repo: BalanceRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AddKeyUiState())
    val uiState: StateFlow<AddKeyUiState> = _uiState.asStateFlow()

    fun onAliasChange(value: String) {
        _uiState.update { it.copy(alias = value.take(BalanceRepository.ALIAS_MAX_LENGTH), error = null) }
    }

    fun onKeyChange(value: String) {
        _uiState.update { it.copy(key = value.trim(), error = null) }
    }

    fun toggleKeyVisible() {
        _uiState.update { it.copy(keyVisible = !it.keyVisible) }
    }

    fun submit() {
        val snapshot = _uiState.value
        if (snapshot.saving || snapshot.saved) return
        if (snapshot.key.isBlank()) {
            _uiState.update { it.copy(error = "请输入 API Key") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, error = null) }
            when (val result = repo.addKey(snapshot.key, snapshot.alias)) {
                is AddKeyResult.Success -> _uiState.update { it.copy(saving = false, saved = true) }
                is AddKeyResult.Failure -> _uiState.update { it.copy(saving = false, error = result.message) }
            }
        }
    }

    fun consumeSaved() {
        _uiState.update { it.copy(saved = false) }
    }
}
