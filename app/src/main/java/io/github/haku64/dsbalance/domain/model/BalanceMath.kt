package io.github.haku64.dsbalance.domain.model

import io.github.haku64.dsbalance.data.local.BalanceSnapshotEntity
import java.math.BigDecimal

/** 同一 Key 同一币种，短时间内的连续相同余额在曲线上合并为一个点，避免刷屏。 */
const val CHART_COLLAPSE_WINDOW_MS = 5 * 60 * 1000L

enum class ChartRange(val label: String, val windowMs: Long?) {
    DAYS_7("7天", 7L * 24 * 60 * 60 * 1000),
    DAYS_30("30天", 30L * 24 * 60 * 60 * 1000),
    ALL("全部", null),
}

/** 从某个 Key 的全部快照中取出最近一次查询的余额概览（包含该次查询的所有币种）。 */
fun latestOverview(keyId: String, snapshots: List<BalanceSnapshotEntity>): BalanceOverview? {
    if (snapshots.isEmpty()) return null
    val latestAt = snapshots.maxOf { it.fetchedAt }
    val latest = snapshots.filter { it.fetchedAt == latestAt }
    return BalanceOverview(
        keyId = keyId,
        fetchedAt = latestAt,
        isAvailable = latest.first().isAvailable,
        amounts = latest
            .sortedBy { it.currency }
            .mapNotNull { entity ->
                val total = entity.totalBalance.toBigDecimalOrNull() ?: return@mapNotNull null
                BalanceAmount(
                    currency = entity.currency,
                    total = total,
                    granted = entity.grantedBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    toppedUp = entity.toppedUpBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                )
            },
    )
}

/** 把快照转成某个币种的曲线点：按时间升序，并合并短时间内连续相同的余额。 */
fun chartPoints(snapshots: List<BalanceSnapshotEntity>, currency: String): List<BalancePoint> {
    val sorted = snapshots.filter { it.currency == currency }.sortedBy { it.fetchedAt }
    val result = ArrayList<BalancePoint>(sorted.size)
    for (entity in sorted) {
        val total = entity.totalBalance.toBigDecimalOrNull() ?: continue
        val point = BalancePoint(entity.fetchedAt, total)
        val previous = result.lastOrNull()
        if (
            previous != null &&
            previous.total.compareTo(total) == 0 &&
            entity.fetchedAt - previous.fetchedAt < CHART_COLLAPSE_WINDOW_MS
        ) {
            result[result.lastIndex] = point
        } else {
            result.add(point)
        }
    }
    return result
}

/** 按区间过滤曲线点。 */
fun filterByRange(points: List<BalancePoint>, range: ChartRange, now: Long): List<BalancePoint> {
    val window = range.windowMs ?: return points
    return points.filter { it.fetchedAt >= now - window }
}
