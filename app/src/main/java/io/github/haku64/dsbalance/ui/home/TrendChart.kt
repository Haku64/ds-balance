package io.github.haku64.dsbalance.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.haku64.dsbalance.domain.model.BalancePoint
import io.github.haku64.dsbalance.ui.format.formatAxisAmount
import io.github.haku64.dsbalance.ui.format.formatShortDate
import io.github.haku64.dsbalance.ui.format.formatTime
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.roundToInt

private val LeftPad = 62.dp
private val RightPad = 10.dp
private val TopPad = 10.dp
private val BottomPad = 22.dp

/**
 * 自绘折线图：渐变填充 + 首尾时间标签 + 最大值/中间值/最小值三条刻度线，点击折线可选中最近的数据点。
 */
@Composable
fun TrendChart(
    points: List<BalancePoint>,
    currency: String,
    selected: BalancePoint?,
    onSelect: (BalancePoint?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = labelColor, fontSize = 10.sp)

    if (points.isEmpty()) return

    val values = points.map { it.total.toDouble() }
    val minValue = values.min()
    val maxValue = values.max()
    val spread = (maxValue - minValue).takeIf { it > 0.0 } ?: (abs(maxValue).coerceAtLeast(1.0) * 0.1)
    val padding = spread * 0.15
    val yMin = minValue - padding
    val yMax = maxValue + padding
    val firstTime = points.first().fetchedAt
    val lastTime = points.last().fetchedAt
    val timeSpan = lastTime - firstTime

    Canvas(
        modifier = modifier.pointerInput(points) {
            detectTapGestures { offset ->
                val left = LeftPad.toPx()
                val right = size.width - RightPad.toPx()
                if (right <= left || points.isEmpty()) return@detectTapGestures
                val fraction = ((offset.x - left) / (right - left)).coerceIn(0f, 1f)
                val index = (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.size - 1)
                onSelect(points[index])
            }
        },
    ) {
        val left = LeftPad.toPx()
        val right = size.width - RightPad.toPx()
        val top = TopPad.toPx()
        val bottom = size.height - BottomPad.toPx()
        val chartWidth = right - left
        val chartHeight = bottom - top
        if (chartWidth <= 0f || chartHeight <= 0f) return@Canvas

        fun xOf(index: Int): Float =
            if (points.size == 1) left + chartWidth / 2f
            else left + chartWidth * index / (points.size - 1)

        fun yOf(value: Double): Float =
            bottom - ((value - yMin) / (yMax - yMin) * chartHeight).toFloat()

        // 三条水平刻度线与 Y 轴标签
        val ticks = listOf(yMax, (yMax + yMin) / 2.0, yMin)
        ticks.forEachIndexed { index, tick ->
            val y = top + chartHeight * index / 2f
            drawLine(
                color = gridColor,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = 1.dp.toPx(),
            )
            val layout = textMeasurer.measure(formatAxisAmount(BigDecimal(tick), currency), labelStyle)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    x = (left - layout.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                    y = y - layout.size.height / 2f,
                ),
            )
        }

        // 折线与下方渐变填充
        val linePath = Path()
        points.forEachIndexed { index, point ->
            val x = xOf(index)
            val y = yOf(point.total.toDouble())
            if (index == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(xOf(points.lastIndex), bottom)
            lineTo(xOf(0), bottom)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primary.copy(alpha = 0.26f), primary.copy(alpha = 0.0f)),
                startY = top,
                endY = bottom,
            ),
        )
        drawPath(
            path = linePath,
            color = primary,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        // 数据点较少时画出每个点，方便点击
        if (points.size <= 24) {
            points.forEachIndexed { index, point ->
                val center = Offset(xOf(index), yOf(point.total.toDouble()))
                drawCircle(color = surfaceColor, radius = 3.6.dp.toPx(), center = center)
                drawCircle(color = primary, radius = 2.4.dp.toPx(), center = center)
            }
        }

        // X 轴首尾时间
        val longSpan = timeSpan > 24 * 60 * 60 * 1000L
        val firstLayout = textMeasurer.measure(
            if (longSpan) formatShortDate(firstTime) else formatTime(firstTime),
            labelStyle,
        )
        val lastLayout = textMeasurer.measure(
            if (longSpan) formatShortDate(lastTime) else formatTime(lastTime),
            labelStyle,
        )
        drawText(firstLayout, topLeft = Offset(left, bottom + 6.dp.toPx()))
        drawText(lastLayout, topLeft = Offset(right - lastLayout.size.width, bottom + 6.dp.toPx()))

        // 选中点：竖向虚线 + 高亮圆点
        selected?.let { chosen ->
            val index = points.indexOfFirst {
                it.fetchedAt == chosen.fetchedAt && it.total.compareTo(chosen.total) == 0
            }
            if (index >= 0) {
                val x = xOf(index)
                val y = yOf(chosen.total.toDouble())
                drawLine(
                    color = primary.copy(alpha = 0.35f),
                    start = Offset(x, top),
                    end = Offset(x, bottom),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                )
                drawCircle(color = primary.copy(alpha = 0.18f), radius = 9.dp.toPx(), center = Offset(x, y))
                drawCircle(color = primary, radius = 4.5.dp.toPx(), center = Offset(x, y))
                drawCircle(color = surfaceColor, radius = 1.8.dp.toPx(), center = Offset(x, y))
            }
        }
    }
}
