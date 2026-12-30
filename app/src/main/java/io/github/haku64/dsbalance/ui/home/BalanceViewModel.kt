package io.github.haku64.dsbalance.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.haku64.dsbalance.data.local.BalanceSnapshotEntity
import io.github.haku64.dsbalance.data.repository.BalanceRepository
import io.github.haku64.dsbalance.data.repository.RefreshResult
import io.github.haku64.dsbalance.domain.model.ApiKey
import io.github.haku64.dsbalance.domain.model.BalanceError
import io.github.haku64.dsbalance.domain.model.BalanceOverview
import io.github.haku64.dsbalance.domain.model.BalancePoint
import io.github.haku64.dsbalance.domain.model.ChartRange
import io.github.haku64.dsbalance.domain.model.chartPoints
import io.github.haku64.dsbalance.domain.model.filterByRange
import io.github.haku64.dsbalance.domain.model.latestOverview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BalanceUiState(
    val initialized: Boolean = false,
    val keys: List<ApiKey> = emptyList(),
    val activeKey: ApiKey? = null,
    val overview: BalanceOverview? = null,
    val snapshots: List<BalanceSnapshotEntity> = emptyList(),
    val currencies: List<String> = emptyList(),
    val selectedCurrency: String? = null,
    val chartRange: ChartRange = ChartRange.DAYS_7,
    val allPoints: List<BalancePoint> = emptyList(),
    val points: List<BalancePoint> = emptyList(),
    val refreshing: Boolean = false,
    val error: BalanceError? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BalanceViewModel(private val repo: BalanceRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(BalanceUiState())
    val uiState: StateFlow<BalanceUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var lastAutoRefreshAt = 0L

    init {
        viewModelScope.launch {
            combine(repo.keys, repo.selectedKeyId) { keys, selectedId ->
                val active = keys.firstOrNull { it.id == selectedId } ?: keys.firstOrNull()
                keys to active
            }.flatMapLatest { (keys, active) ->
                if (active == null) {
                    flowOf(Triple(keys, null, emptyList()))
                } else {
                    repo.observeSnapshots(active.id).map { snapshots -> Triple(keys, active, snapshots) }
                }
            }.collect { (keys, active, snapshots) ->
                applyData(keys, active, snapshots)
            }
        }
    }

    private fun applyData(keys: List<ApiKey>, active: ApiKey?, snapshots: List<BalanceSnapshotEntity>) {
        val previous = _uiState.value
        val overview = active?.let { latestOverview(it.id, snapshots) }
        val currencies = snapshots.map { it.currency }.distinct()
            .sortedWith(compareBy({ if (it == "CNY") 0 else 1 }, { it }))
        val selectedCurrency = previous.selectedCurrency?.takeIf { it in currencies }
            ?: currencies.firstOrNull { it == "CNY" }
            ?: currencies.firstOrNull()
        val allPoints = selectedCurrency?.let { chartPoints(snapshots, it) } ?: emptyList()
        val keyChanged = active?.id != previous.activeKey?.id
        _uiState.update { state ->
            state.copy(
                initialized = true,
                keys = keys,
                activeKey = active,
                overview = overview,
                snapshots = snapshots,
                currencies = currencies,
                selectedCurrency = selectedCurrency,
                allPoints = allPoints,
                points = filterByRange(allPoints, state.chartRange, System.currentTimeMillis()),
                error = if (keyChanged) null else state.error,
                errorMessage = if (keyChanged) null else state.errorMessage,
            )
        }
        if (keyChanged) {
            lastAutoRefreshAt = 0L
            // 冷启动时 onAppForeground 可能早于数据加载完成，这里补一次按 60 秒节流的自动刷新
            if (active != null && (overview == null || System.currentTimeMillis() - overview.fetchedAt >= AUTO_REFRESH_INTERVAL_MS)) {
                refreshFor(active.id)
            }
        }
    }

    /** 回到前台时调用：有缓存且距上次查询不足 60 秒则跳过，避免频繁请求。 */
    fun onAppForeground() {
        val state = _uiState.value
        val key = state.activeKey ?: return
        val now = System.currentTimeMillis()
        val overview = state.overview
        if (overview != null && now - overview.fetchedAt < AUTO_REFRESH_INTERVAL_MS) return
        if (now - lastAutoRefreshAt < AUTO_REFRESH_INTERVAL_MS) return
        refreshFor(key.id)
    }

    fun refresh() {
        val key = _uiState.value.activeKey ?: return
        refreshFor(key.id)
    }

    private fun refreshFor(keyId: String) {
        if (refreshJob?.isActive == true) return
        lastAutoRefreshAt = System.currentTimeMillis()
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true, error = null, errorMessage = null) }
            when (val result = repo.refresh(keyId)) {
                RefreshResult.Success -> _uiState.update { it.copy(refreshing = false) }
                is RefreshResult.Failure -> {
                    if (_uiState.value.activeKey?.id == keyId) {
                        _uiState.update {
                            it.copy(refreshing = false, error = result.error, errorMessage = result.message)
                        }
                    } else {
                        _uiState.update { it.copy(refreshing = false) }
                    }
                }
            }
        }
    }

    fun selectKey(id: String) {
        if (id == _uiState.value.activeKey?.id) return
        refreshJob?.cancel()
        refreshJob = null
        viewModelScope.launch {
            repo.selectKey(id)
            lastAutoRefreshAt = 0L
            _uiState.update { it.copy(refreshing = false, error = null, errorMessage = null) }
            refreshFor(id)
        }
    }

    fun selectCurrency(currency: String) {
        _uiState.update { state ->
            if (currency == state.selectedCurrency) {
                state
            } else {
                val allPoints = chartPoints(state.snapshots, currency)
                state.copy(
                    selectedCurrency = currency,
                    allPoints = allPoints,
                    points = filterByRange(allPoints, state.chartRange, System.currentTimeMillis()),
                )
            }
        }
    }

    fun setRange(range: ChartRange) {
        _uiState.update { state ->
            if (range == state.chartRange) {
                state
            } else {
                state.copy(
                    chartRange = range,
                    points = filterByRange(state.allPoints, range, System.currentTimeMillis()),
                )
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null, errorMessage = null) }
    }

    private companion object {
        const val AUTO_REFRESH_INTERVAL_MS = 60_000L
    }
}
