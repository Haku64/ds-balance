package io.github.haku64.dsbalance.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.haku64.dsbalance.BuildConfig
import io.github.haku64.dsbalance.ui.format.formatFileSize
import io.github.haku64.dsbalance.ui.format.plainReleaseNotes

@Composable
fun UpdateDialog(
    state: UpdateDialogState,
    onDismiss: () -> Unit,
    onDownload: (String) -> Unit,
    onRetry: () -> Unit,
    onIgnoreVersion: () -> Unit,
) {
    when (state) {
        is UpdateDialogState.UpdateAvailable -> {
            val info = state.info
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("发现新版本 ${info.version}") },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = "当前版本 ${BuildConfig.VERSION_NAME} → 新版本 ${info.version}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        info.apkSize?.let { size ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "安装包大小 ${formatFileSize(size)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = plainReleaseNotes(info.notes).ifBlank { "包含问题修复与体验优化。" },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDownload(info.apkUrl ?: info.releaseUrl)
                            onDismiss()
                        },
                    ) {
                        Text("前往下载")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onIgnoreVersion) { Text("忽略此版本") }
                        TextButton(onClick = onDismiss) { Text("稍后") }
                    }
                },
            )
        }

        UpdateDialogState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("已是最新版本") },
                text = { Text("当前版本 ${BuildConfig.VERSION_NAME} 已是最新。") },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("好的") }
                },
            )
        }

        is UpdateDialogState.Failed -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("检查更新失败") },
                text = { Text(state.message) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onRetry()
                        },
                    ) {
                        Text("重试")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                },
            )
        }
    }
}
