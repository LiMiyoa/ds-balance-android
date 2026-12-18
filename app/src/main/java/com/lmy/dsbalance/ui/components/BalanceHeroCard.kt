package com.lmy.dsbalance.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lmy.dsbalance.data.BalanceInfo
import com.lmy.dsbalance.data.currencyDisplayName
import com.lmy.dsbalance.data.formatAmount
import com.lmy.dsbalance.data.grantedOrZero
import com.lmy.dsbalance.data.toppedUpOrZero
import com.lmy.dsbalance.data.totalOrZero
import com.lmy.dsbalance.ui.theme.HeroEnd
import com.lmy.dsbalance.ui.theme.HeroMid
import com.lmy.dsbalance.ui.theme.HeroStart
import java.math.BigDecimal
import java.util.Locale

@Composable
fun BalanceHeroCard(
    info: BalanceInfo?,
    isAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val currency = info?.currency?.uppercase(Locale.ROOT) ?: "CNY"
    val totalText = if (info != null) formatAmount(info.totalOrZero(), currency) else "—"
    val amountSize = when {
        totalText.length <= 10 -> 44.sp
        totalText.length <= 14 -> 36.sp
        totalText.length <= 18 -> 30.sp
        else -> 24.sp
    }
    val statusText = when {
        info == null -> "暂无余额"
        isAvailable -> "可正常调用"
        else -> "余额不足"
    }
    val statusColor = when {
        info == null -> Color.White.copy(alpha = 0.55f)
        isAvailable -> Color(0xFF86F2CC)
        else -> Color(0xFFFFD17A)
    }
    val currencyLabel = if (info != null) {
        "可用总额 · ${currencyDisplayName(currency)} $currency"
    } else {
        "可用总额"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(HeroStart, HeroMid, HeroEnd))),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.075f),
                radius = size.minDimension * 0.64f,
                center = Offset(size.width * 0.98f, size.height * 0.02f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.045f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.02f, size.height * 1.06f),
            )
        }

        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 21.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "DeepSeek 余额",
                    color = Color.White.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = CircleShape,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = statusText,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = totalText,
                color = Color.White,
                fontSize = amountSize,
                lineHeight = amountSize * 1.15f,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = currencyLabel,
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelMedium,
            )

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BreakdownTile(
                    label = "充值余额",
                    amount = info?.toppedUpOrZero(),
                    currency = currency,
                    available = info != null,
                    modifier = Modifier.weight(1f),
                )
                BreakdownTile(
                    label = "赠金余额",
                    amount = info?.grantedOrZero(),
                    currency = currency,
                    available = info != null,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BreakdownTile(
    label: String,
    amount: BigDecimal?,
    currency: String,
    available: Boolean,
    modifier: Modifier = Modifier,
) {
    val text = if (available && amount != null) formatAmount(amount, currency) else "—"
    val amountSize = when {
        text.length <= 9 -> 19.sp
        text.length <= 13 -> 16.sp
        else -> 14.sp
    }
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.115f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.70f),
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = amountSize,
                lineHeight = amountSize * 1.25f,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
