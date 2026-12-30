package io.github.haku64.dsbalance.ui.keys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.haku64.dsbalance.data.repository.BalanceRepository
import io.github.haku64.dsbalance.domain.model.KeySummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class KeysUiState(
    val summaries: List<KeySummary> = emptyList(),
    val activeKeyId: String? = null,
    val loading: Boolean = true,
)

class KeysViewModel(private val repo: BalanceRepository) : ViewModel() {

    val uiState: StateFlow<KeysUiState> = combine(
        repo.observeKeySummaries(),
        repo.selectedKeyId,
    ) { summaries, selectedId ->
        KeysUiState(
            summaries = summaries,
            activeKeyId = selectedId ?: summaries.firstOrNull()?.key?.id,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KeysUiState())

    fun select(id: String) {
        viewModelScope.launch { repo.selectKey(id) }
    }

    fun rename(id: String, alias: String) {
        viewModelScope.launch { repo.renameKey(id, alias) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.deleteKey(id) }
    }
}
