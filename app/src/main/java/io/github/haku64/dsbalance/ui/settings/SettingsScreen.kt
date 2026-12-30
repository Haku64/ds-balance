package io.github.haku64.dsbalance.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.haku64.dsbalance.BuildConfig
import io.github.haku64.dsbalance.R
import io.github.haku64.dsbalance.ui.appViewModel
import io.github.haku64.dsbalance.ui.update.UpdateViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    updateViewModel: UpdateViewModel,
    onManageKeys: () -> Unit,
    onPrivacy: () -> Unit,
    onDisclaimer: () -> Unit,
    onLicenses: () -> Unit,
) {
    val viewModel: SettingsViewModel = appViewModel { SettingsViewModel(it.balanceRepository) }
    val keys by viewModel.keys.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("设置", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            SectionLabel("API KEY")
            SettingsGroup {
                SettingsItem(
                    iconRes = R.drawable.ic_key,
                    title = "Key 管理",
                    subtitle = if (keys.isEmpty()) {
                        "尚未添加 API Key"
                    } else {
                        "已添加 ${keys.size} 个 · 点击切换、重命名或删除"
                    },
                    onClick = onManageKeys,
                )
            }

            SectionLabel("数据")
            SettingsGroup {
                SettingsItem(
                    iconRes = R.drawable.ic_history,
                    title = "清空历史记录",
                    subtitle = "删除全部 Key 的余额快照与趋势曲线",
                    onClick = { showClearDialog = true },
                )
            }

            SectionLabel("关于")
            SettingsGroup {
                SettingsItem(
                    iconRes = R.drawable.ic_refresh,
                    title = "检查更新",
                    subtitle = if (updateState.checking) {
                        "正在检查…"
                    } else {
                        "当前版本 ${BuildConfig.VERSION_NAME} · 检查是否有新版本"
                    },
                    onClick = { updateViewModel.checkManually() },
                    trailing = if (updateState.checking) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    } else {
                        null
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                SettingsItem(
                    iconRes = R.drawable.ic_autorenew,
                    title = "自动检查更新",
                    subtitle = "启动时每日最多检查一次，仅请求 GitHub API",
                    onClick = { updateViewModel.setAutoCheckEnabled(!updateState.autoCheckEnabled) },
                    trailing = {
                        Switch(
                            checked = updateState.autoCheckEnabled,
                            onCheckedChange = { updateViewModel.setAutoCheckEnabled(it) },
                        )
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                SettingsItem(
                    iconRes = R.drawable.ic_info,
                    title = "隐私说明",
                    subtitle = "Key 仅本机加密保存，直连官方接口",
                    onClick = onPrivacy,
                )
                HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                SettingsItem(
                    iconRes = R.drawable.ic_lock,
                    title = "非官方声明与商标归属",
                    subtitle = "与 DeepSeek 官方无关联",
                    onClick = onDisclaimer,
                )
                HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                SettingsItem(
                    iconRes = R.drawable.ic_code,
                    title = "开源许可",
                    subtitle = "第三方组件及其许可证",
                    onClick = onLicenses,
                )
                HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                SettingsItem(
                    iconRes = R.drawable.ic_open_in_new,
                    title = "项目主页",
                    subtitle = "GitHub · 版本 ${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_COMMIT})",
                    onClick = { runCatching { uriHandler.openUri(BuildConfig.REPO_URL) } },
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "DS Balance 是第三方开源工具，与 DeepSeek 官方无关联。\n应用代码以 Apache License 2.0 开源。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空历史记录？") },
            text = { Text("将删除全部 Key 的余额快照与趋势曲线，Key 本身会保留。此操作不可恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearHistory {
                            scope.launch { snackbarHostState.showSnackbar("历史记录已清空") }
                        }
                    },
                ) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 8.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsItem(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
