package io.github.haku64.dsbalance.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.haku64.dsbalance.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    title: String,
    paragraphs: List<String>,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            paragraphs.forEach { paragraph ->
                Text(
                    text = paragraph,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(14.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    InfoScreen(
        title = "隐私说明",
        paragraphs = listOf(
            "一、我们收集什么\nDS Balance 不收集、不上传任何个人数据，不集成统计、广告或任何第三方 SDK，也不需要注册或登录账号。",
            "二、API Key 如何保存\n你输入的 API Key 仅保存在本机应用私有存储中，使用 Android Keystore 中不可导出的 AES-256-GCM 密钥加密；界面只显示脱敏后的后四位，日志不会输出完整 Key。",
            "三、网络请求\n应用只会直接请求你配置的 DeepSeek 官方接口（https://api.deepseek.com/user/balance）来查询余额，不经过任何中间服务器，也不会把 Key 发送给其他地址。",
            "四、本地数据\n余额快照与趋势曲线保存在本机数据库，用于离线查看历史记录；卸载应用或在系统设置中清除应用数据后即被删除，你也可以随时在“设置 → 清空历史记录”中删除。",
            "五、备份\n应用已关闭系统备份与设备迁移，Key 密文不会被带到其他设备。",
            "六、权限\n应用仅申请网络权限（INTERNET），用于查询余额。",
            "七、检查更新\n当你手动检查更新或启用“自动检查更新”时，应用会请求 GitHub 公开 API（api.github.com）获取本项目的 Release 信息，用于判断是否有新版本；该请求不携带你的 API Key、账号或设备标识。",
        ),
        onBack = onBack,
    )
}

@Composable
fun DisclaimerScreen(onBack: () -> Unit) {
    InfoScreen(
        title = "非官方声明",
        paragraphs = listOf(
            "一、非官方身份\nDS Balance 是第三方开源工具，与 DeepSeek 官方及其关联公司不存在任何关联、合作、赞助或背书关系。",
            "二、商标归属\n“DeepSeek” 名称及相关商标、标识、Logo 归其权利人所有。本应用不使用官方 Logo，也不以任何方式暗示官方身份或官方认可。",
            "三、数据说明\n应用展示的余额数据来自 DeepSeek 公开 API，仅供参考；实际金额、账单与用量请以 DeepSeek 平台为准。",
            "四、风险提示\nAPI Key 是账户级凭证，请妥善保管，不要分享给他人或在不可信设备上使用。因使用本应用产生的任何后果由使用者自行承担。",
            "五、开源许可\n本项目代码以 Apache License 2.0 开源，第三方组件许可见“开源许可”页面。",
        ),
        onBack = onBack,
    )
}
