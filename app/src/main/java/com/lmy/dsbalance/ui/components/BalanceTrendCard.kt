package com.lmy.dsbalance.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lmy.dsbalance.data.BalanceSnapshot
import com.lmy.dsbalance.data.formatAmount
import com.lmy.dsbalance.data.formatSignedAmount
import com.lmy.dsbalance.data.totalOrZero
import java.math.BigDecimal

@Composable
fun BalanceTrendCard(
    history: List<BalanceSnapshot>,
    currency: String?,
    modifier: Modifier = Modifier,
) {
    val points = remember(history, currency) {
        if (currency.isNullOrBlank()) {
            emptyList()
        } else {
            history.mapNotNull { snapshot ->
                snapshot.balances
                    .firstOrNull { it.currency.equals(currency, ignoreCase = true) }
                    ?.totalOrZero()
            }
        }
    }
    val shownCurrency = currency?.uppercase() ?: "CNY"

    AppCard(modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "余额变化",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (points.isEmpty()) {
                        "仅本机记录"
                    } else {
                        "仅本机记录 · 最近 ${points.size} 次刷新"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (points.size >= 2) {
                val delta = points.last().subtract(points.first())
                val positive = delta.signum() >= 0
                Surface(
                    shape = CircleShape,
                    color = if (positive) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                ) {
                    Text(
                        text = formatSignedAmount(delta, shownCurrency),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (positive) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (points.size >= 2) {
            val low = points.minOrNull() ?: BigDecimal.ZERO
            val high = points.maxOrNull() ?: BigDecimal.ZERO
            BalanceLineChart(
                points = points,
                currency = shownCurrency,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
            )
            Spacer(Modifier.height(9.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "区间最低 ${formatAmount(low, shownCurrency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "区间最高 ${formatAmount(high, shownCurrency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "再刷新一次，这里会画出余额变化。记录只保存在本机，不代表官方账单。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BalanceLineChart(
    points: List<BigDecimal>,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val chartDescription = "余额变化图：从 ${formatAmount(points.first(), currency)} 到 ${formatAmount(points.last(), currency)}，共 ${points.size} 次本机记录"

    Canvas(
        modifier = modifier.semantics { contentDescription = chartDescription },
    ) {
        val values = points.map { it.toDouble() }
        val low = values.minOrNull() ?: 0.0
        val high = values.maxOrNull() ?: 0.0
        val span = high - low
        val isFlat = span < 1e-9
        val top = 6.dp.toPx()
        val bottom = size.height - 6.dp.toPx()
        val chartHeight = (bottom - top).coerceAtLeast(1f)
        val width = size.width
        val stepX = if (values.size >= 2) width / (values.size - 1) else 0f

        // Three quiet guide lines keep the chart readable without axis chrome.
        for (index in 0..2) {
            val y = top + chartHeight * index / 2f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val coords = values.mapIndexed { index, value ->
            val normalized = if (isFlat) 0.5f else ((value - low) / span).toFloat()
            Offset(
                x = index * stepX,
                y = top + chartHeight * (1f - normalized),
            )
        }
        if (coords.isEmpty()) return@Canvas

        val areaPath = Path().apply {
            moveTo(coords.first().x, bottom)
            coords.forEach { lineTo(it.x, it.y) }
            lineTo(coords.last().x, bottom)
            close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.26f), lineColor.copy(alpha = 0.01f)),
                startY = top,
                endY = bottom,
            ),
        )

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (index in 1 until coords.size) lineTo(coords[index].x, coords[index].y)
        }
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        val last = coords.last()
        drawCircle(color = lineColor.copy(alpha = 0.20f), radius = 7.dp.toPx(), center = last)
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = last)
        drawCircle(color = surfaceColor, radius = 1.6.dp.toPx(), center = last)
    }
}
