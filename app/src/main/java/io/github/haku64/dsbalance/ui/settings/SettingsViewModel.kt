package io.github.haku64.dsbalance.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.haku64.dsbalance.data.repository.BalanceRepository
import io.github.haku64.dsbalance.domain.model.ApiKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repo: BalanceRepository) : ViewModel() {

    val keys: StateFlow<List<ApiKey>> = repo.keys.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun clearHistory(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.clearHistory()
            onDone()
        }
    }
}
