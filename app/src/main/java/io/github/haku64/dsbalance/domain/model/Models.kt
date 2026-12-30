package io.github.haku64.dsbalance.domain.model

import java.math.BigDecimal

data class ApiKey(
    val id: String,
    val alias: String,
    val maskedKey: String,
    val createdAt: Long,
)

data class BalanceAmount(
    val currency: String,
    val total: BigDecimal,
    val granted: BigDecimal,
    val toppedUp: BigDecimal,
)

data class BalanceOverview(
    val keyId: String,
    val fetchedAt: Long,
    val isAvailable: Boolean,
    val amounts: List<BalanceAmount>,
) {
    val primary: BalanceAmount?
        get() = amounts.firstOrNull { it.currency == "CNY" } ?: amounts.firstOrNull()
}

data class BalancePoint(
    val fetchedAt: Long,
    val total: BigDecimal,
)

data class KeySummary(
    val key: ApiKey,
    val latest: BalanceOverview?,
    val snapshotCount: Int,
)

enum class BalanceError {
    INVALID_KEY,
    RATE_LIMITED,
    SERVER_ERROR,
    NETWORK,
    PARSE,
    UNKNOWN,
}

fun BalanceError.userMessage(): String = when (this) {
    BalanceError.INVALID_KEY -> "API Key 无效或已失效，请检查后重试"
    BalanceError.RATE_LIMITED -> "请求过于频繁，请稍后再试"
    BalanceError.SERVER_ERROR -> "DeepSeek 服务暂时不可用，请稍后再试"
    BalanceError.NETWORK -> "网络异常，请检查网络连接"
    BalanceError.PARSE -> "返回数据格式异常"
    BalanceError.UNKNOWN -> "查询失败，请稍后重试"
}
