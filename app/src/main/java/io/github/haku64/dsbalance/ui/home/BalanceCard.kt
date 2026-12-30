package io.github.haku64.dsbalance.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.haku64.dsbalance.domain.model.BalanceOverview
import io.github.haku64.dsbalance.ui.format.formatAmount
import io.github.haku64.dsbalance.ui.format.formatDateTime
import io.github.haku64.dsbalance.ui.format.formatRelativeTime

private val CardGradientStart = Color(0xFF3B5BFF)
private val CardGradientEnd = Color(0xFF6B7CFF)

@Composable
fun BalanceCard(
    overview: BalanceOverview,
    refreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = overview.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(CardGradientStart, CardGradientEnd))),
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "总余额",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelLarge,
                )
                StatusBadge(available = overview.isAvailable)
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = primary?.let { formatAmount(it.total, it.currency) } ?: "--",
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            overview.amounts.filter { it != primary }.forEach { other ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${other.currency}  ${formatAmount(other.total, other.currency)}",
                    color = Color.White.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            if (primary != null) {
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    BreakdownItem(
                        label = "赠金余额",
                        value = formatAmount(primary.granted, primary.currency),
                        modifier = Modifier.weight(1f),
                    )
                    BreakdownItem(
                        label = "充值余额",
                        value = formatAmount(primary.toppedUp, primary.currency),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "更新于 ${formatRelativeTime(overview.fetchedAt)} · ${formatDateTime(overview.fetchedAt)}",
                    color = Color.White.copy(alpha = 0.74f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                if (refreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(available: Boolean) {
    val dotColor = if (available) Color(0xFF7CFFB2) else Color(0xFFFFB4AB)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (available) "可用" else "余额不足",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun BreakdownItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
