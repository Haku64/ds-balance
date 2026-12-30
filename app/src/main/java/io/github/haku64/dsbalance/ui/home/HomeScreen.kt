package io.github.haku64.dsbalance.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.haku64.dsbalance.R
import io.github.haku64.dsbalance.ui.appViewModel
import io.github.haku64.dsbalance.ui.components.EmptyState
import io.github.haku64.dsbalance.ui.components.ErrorBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddKey: () -> Unit,
    onManageKeys: () -> Unit,
) {
    val viewModel: BalanceViewModel = appViewModel { BalanceViewModel(it.balanceRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var menuExpanded by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        viewModel.onAppForeground()
    }
    // 底部标签在同一个返回栈条目内切换，重新进入组合时也按节流规则刷新一次
    LaunchedEffect(Unit) {
        viewModel.onAppForeground()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "DS Balance",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    val active = state.activeKey
                    if (active != null) {
                        Box {
                            TextButton(onClick = { menuExpanded = true }) {
                                Text(
                                    text = active.alias,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 108.dp),
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_drop_down),
                                    contentDescription = "切换 Key",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                state.keys.forEach { key ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = key.alias,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = key.maskedKey,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            if (key.id == active.id) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_check),
                                                    contentDescription = "当前",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.selectKey(key.id)
                                        },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("管理 Key") },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_key),
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onManageKeys()
                                    },
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { viewModel.refresh() },
                        enabled = state.activeKey != null && !state.refreshing,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = "刷新",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        when {
            !state.initialized -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            state.keys.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        iconRes = R.drawable.ic_key,
                        title = "还没有 API Key",
                        message = "添加一个 DeepSeek API Key，即可查看账户余额与变化趋势。Key 只保存在本机。",
                        actionText = "添加 API Key",
                        onAction = onAddKey,
                    )
                }
            }

            else -> {
                PullToRefreshBox(
                    isRefreshing = state.refreshing && state.overview != null,
                    onRefresh = { viewModel.refresh() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        state.errorMessage?.let { message ->
                            item(key = "error") {
                                ErrorBanner(message = message, onRetry = { viewModel.refresh() })
                            }
                        }

                        val overview = state.overview
                        if (overview == null) {
                            item(key = "placeholder") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 72.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (state.refreshing) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator()
                                            Spacer(Modifier.height(14.dp))
                                            Text(
                                                text = "正在查询余额…",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    } else {
                                        EmptyState(
                                            iconRes = R.drawable.ic_info,
                                            title = "暂无余额信息",
                                            message = "下拉刷新或点击右上角刷新按钮重新查询。",
                                            actionText = "重新查询",
                                            onAction = { viewModel.refresh() },
                                        )
                                    }
                                }
                            }
                        } else {
                            item(key = "balance") {
                                BalanceCard(overview = overview, refreshing = state.refreshing)
                            }
                            item(key = "trend") {
                                TrendCard(
                                    points = state.points,
                                    allPointsCount = state.allPoints.size,
                                    range = state.chartRange,
                                    currencies = state.currencies,
                                    selectedCurrency = state.selectedCurrency ?: "CNY",
                                    onRangeChange = viewModel::setRange,
                                    onCurrencyChange = viewModel::selectCurrency,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
