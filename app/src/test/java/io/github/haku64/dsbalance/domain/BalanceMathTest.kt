package io.github.haku64.dsbalance.domain

import io.github.haku64.dsbalance.data.local.BalanceSnapshotEntity
import io.github.haku64.dsbalance.domain.model.ChartRange
import io.github.haku64.dsbalance.domain.model.chartPoints
import io.github.haku64.dsbalance.domain.model.filterByRange
import io.github.haku64.dsbalance.domain.model.latestOverview
import io.github.haku64.dsbalance.ui.format.formatAmount
import io.github.haku64.dsbalance.ui.format.formatSignedDelta
import io.github.haku64.dsbalance.ui.format.formatRelativeTime
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceMathTest {

    private fun snapshot(
        fetchedAt: Long,
        total: String,
        currency: String = "CNY",
        available: Boolean = true,
        granted: String = "10.00",
        toppedUp: String = "100.00",
    ) = BalanceSnapshotEntity(
        keyId = "k1",
        fetchedAt = fetchedAt,
        currency = currency,
        totalBalance = total,
        grantedBalance = granted,
        toppedUpBalance = toppedUp,
        isAvailable = available,
    )

    @Test
    fun latestOverview_usesOnlyLatestFetch_andKeepsAllCurrencies() {
        val snapshots = listOf(
            snapshot(100L, "100.00"),
            snapshot(200L, "90.00", granted = "5.00", toppedUp = "85.00"),
            snapshot(200L, "12.50", currency = "USD", granted = "0.00", toppedUp = "12.50"),
        )
        val overview = latestOverview("k1", snapshots)!!

        assertEquals(200L, overview.fetchedAt)
        assertEquals(2, overview.amounts.size)
        assertEquals("CNY", overview.primary!!.currency)
        assertEquals(BigDecimal("90.00"), overview.primary!!.total)
        assertEquals(BigDecimal("5.00"), overview.primary!!.granted)
        assertEquals(BigDecimal("85.00"), overview.primary!!.toppedUp)
    }

    @Test
    fun latestOverview_returnsNull_whenEmpty() {
        assertNull(latestOverview("k1", emptyList()))
    }

    @Test
    fun latestOverview_prefersCny_whenNoCnyFallsBackToFirst() {
        val usdOnly = latestOverview("k1", listOf(snapshot(1L, "3.00", currency = "USD")))
        assertEquals("USD", usdOnly!!.primary!!.currency)
    }

    @Test
    fun chartPoints_filtersCurrency_andCollapsesRepeatedBalanceWithinWindow() {
        val snapshots = listOf(
            snapshot(0L, "100.00"),
            snapshot(60_000L, "100.00"), // 1 分钟内重复，合并
            snapshot(120_000L, "100.00"), // 仍在上一个保留点的 5 分钟内，合并
            snapshot(10 * 60_000L, "98.00"), // 超过窗口，保留
            snapshot(11 * 60_000L, "98.00"), // 合并
            snapshot(12 * 60_000L, "98.00"),
            snapshot(13 * 60_000L, "98.00"),
            snapshot(14 * 60_000L, "98.00"),
            snapshot(15 * 60_000L, "98.00"),
            snapshot(21 * 60_000L, "98.00"), // 距上一个保留点已超过 5 分钟，保留
            snapshot(22 * 60_000L, "5.00", currency = "USD"),
        )

        val points = chartPoints(snapshots, "CNY")

        // 10 分钟后的 98.00 保留；11~15 分钟的连续相同值合并为最后一个点（15 分钟）；21 分钟距 15 分钟超过 5 分钟，保留
        assertEquals(listOf(120_000L, 15 * 60_000L, 21 * 60_000L), points.map { it.fetchedAt })
        assertEquals(listOf("100.00", "98.00", "98.00"), points.map { it.total.toPlainString() })
        assertEquals(1, chartPoints(snapshots, "USD").size)
    }

    @Test
    fun filterByRange_keepsPointsInsideWindow_only() {
        val now = 100L * 86_400_000L
        val day = 86_400_000L
        val snapshots = listOf(
            snapshot(now - 40 * day, "1.00"),
            snapshot(now - 20 * day, "2.00"),
            snapshot(now - 3 * day, "3.00"),
            snapshot(now - 1 * day, "4.00"),
        )
        val points = chartPoints(snapshots, "CNY")

        assertEquals(4, filterByRange(points, ChartRange.ALL, now).size)
        assertEquals(2, filterByRange(points, ChartRange.DAYS_7, now).size)
        assertEquals(3, filterByRange(points, ChartRange.DAYS_30, now).size)
        assertTrue(filterByRange(points, ChartRange.DAYS_7, now).all { it.fetchedAt >= now - 7 * day })
    }

    @Test
    fun amountFormatting() {
        assertEquals("¥110.00", formatAmount(BigDecimal("110"), "CNY"))
        assertEquals("$1,234.56", formatAmount(BigDecimal("1234.555"), "USD"))
        assertEquals("+¥3.20", formatSignedDelta(BigDecimal("3.2"), "CNY"))
        assertEquals("-¥0.50", formatSignedDelta(BigDecimal("-0.5"), "CNY"))
        assertEquals("¥0.00", formatSignedDelta(BigDecimal.ZERO, "CNY"))
        assertEquals("€9.00", formatAmount(BigDecimal("9"), "EUR"))
    }

    @Test
    fun relativeTime() {
        val now = 10_000_000L
        assertEquals("刚刚", formatRelativeTime(now - 30_000L, now))
        assertEquals("5 分钟前", formatRelativeTime(now - 5 * 60_000L, now))
        assertEquals("2 小时前", formatRelativeTime(now - 2 * 3_600_000L, now))
        assertEquals("3 天前", formatRelativeTime(now - 3 * 86_400_000L, now))
    }

    @Test
    fun releaseNotes_areConvertedToPlainText() {
        val raw = "## DS Balance v1.1.0\r\n\r\n### 新增\r\n- **检测更新**：设置 → 关于\r\n- 查看 `README` 与 [发布页](https://example.com)\r\n"
        val plain = io.github.haku64.dsbalance.ui.format.plainReleaseNotes(raw)
        assertEquals(
            "DS Balance v1.1.0\n\n新增\n- 检测更新：设置 → 关于\n- 查看 README 与 发布页",
            plain,
        )
        assertTrue(!plain.contains("##") && !plain.contains("**") && !plain.contains("`"))
    }
}
