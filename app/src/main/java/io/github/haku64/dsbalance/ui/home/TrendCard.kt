package io.github.haku64.dsbalance.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.haku64.dsbalance.domain.model.BalancePoint
import io.github.haku64.dsbalance.domain.model.ChartRange
import io.github.haku64.dsbalance.ui.components.SelectableChip
import io.github.haku64.dsbalance.ui.format.formatAmount
import io.github.haku64.dsbalance.ui.format.formatPointTime
import io.github.haku64.dsbalance.ui.format.formatSignedDelta

@Composable
fun TrendCard(
    points: List<BalancePoint>,
    allPointsCount: Int,
    range: ChartRange,
    currencies: List<String>,
    selectedCurrency: String,
    onRangeChange: (ChartRange) -> Unit,
    onCurrencyChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember(points, selectedCurrency) { mutableStateOf<BalancePoint?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "余额趋势",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "仅记录每次查询时的余额",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChartRange.entries.forEach { option ->
                        SelectableChip(
                            text = option.label,
                            selected = option == range,
                            onClick = { onRangeChange(option) },
                        )
                    }
                }
            }

            if (currencies.size > 1) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    currencies.forEach { currency ->
                        SelectableChip(
                            text = currency,
                            selected = currency == selectedCurrency,
                            onClick = { onCurrencyChange(currency) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (points.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (allPointsCount < 2) {
                            "再查询几次，就能看到余额变化曲线"
                        } else {
                            "${range.label}内查询记录不足，切换到“全部”看看"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                val delta = points.last().total.subtract(points.first().total)
                val high = points.maxOf { it.total }
                val low = points.minOf { it.total }
                val deltaColor = when {
                    delta.signum() > 0 -> MaterialTheme.colorScheme.primary
                    delta.signum() < 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatItem(label = "区间变化", value = formatSignedDelta(delta, selectedCurrency), valueColor = deltaColor)
                    StatItem(label = "最高", value = formatAmount(high, selectedCurrency))
                    StatItem(label = "最低", value = formatAmount(low, selectedCurrency))
                }
                Spacer(Modifier.height(12.dp))
                TrendChart(
                    points = points,
                    currency = selectedCurrency,
                    selected = selected,
                    onSelect = { selected = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = selected?.let {
                        "已选时点 ${formatPointTime(it.fetchedAt)} · ${formatAmount(it.total, selectedCurrency)}"
                    } ?: "点击折线上的位置可查看该时点余额",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}
