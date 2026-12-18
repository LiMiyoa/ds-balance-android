package com.lmy.dsbalance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lmy.dsbalance.AppLinks
import com.lmy.dsbalance.data.BalanceInfo
import com.lmy.dsbalance.data.BalanceResponse
import com.lmy.dsbalance.data.currencyDisplayName
import com.lmy.dsbalance.data.orderedInfos
import com.lmy.dsbalance.ui.AppUiState
import com.lmy.dsbalance.ui.UiError
import com.lmy.dsbalance.ui.components.AppCard
import com.lmy.dsbalance.ui.components.BalanceHeroCard
import com.lmy.dsbalance.ui.components.BalanceTrendCard
import com.lmy.dsbalance.ui.components.BrandWordmark
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onChangeKey: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val background = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f),
            MaterialTheme.colorScheme.background,
        ),
    )

    PullToRefreshBox(
        isRefreshing = state.isRefreshing && state.balance != null,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            DashboardHeader(onOpenSettings = onOpenSettings)
            Spacer(Modifier.height(18.dp))

            val balance = state.balance
            if (balance == null) {
                if (state.error != null && !state.isRefreshing) {
                    FullErrorState(
                        error = state.error,
                        onRetry = onRefresh,
                        onChangeKey = onChangeKey,
                    )
                } else {
                    DashboardLoading()
                }
            } else {
                val infos = balance.orderedInfos()
                val selected = infos.firstOrNull { it.currency == state.selectedCurrency }
                    ?: infos.firstOrNull()

                if (infos.size > 1) {
                    CurrencySelector(
                        infos = infos,
                        selectedCurrency = selected?.currency,
                        onSelect = onSelectCurrency,
                    )
                    Spacer(Modifier.height(12.dp))
                }

                BalanceHeroCard(
                    info = selected,
                    isAvailable = balance.isAvailable,
                )
                Spacer(Modifier.height(8.dp))
                RefreshStatusRow(
                    lastUpdatedAt = state.lastUpdatedAt,
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                )

                if (state.error != null) {
                    Spacer(Modifier.height(6.dp))
                    ErrorBanner(
                        error = state.error,
                        onRetry = onRefresh,
                        onChangeKey = onChangeKey,
                    )
                }

                Spacer(Modifier.height(14.dp))
                OfficialUsageCard(onClick = { onOpenUrl(AppLinks.USAGE) })
                Spacer(Modifier.height(14.dp))
                BalanceTrendCard(
                    history = state.history,
                    currency = selected?.currency ?: state.selectedCurrency,
                )
                Spacer(Modifier.height(18.dp))
                DashboardFooter()
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun DashboardHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandWordmark(modifier = Modifier.weight(1f))
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "设置",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CurrencySelector(
    infos: List<BalanceInfo>,
    selectedCurrency: String?,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        infos.forEach { info ->
            FilterChip(
                selected = info.currency == selectedCurrency,
                onClick = { onSelect(info.currency) },
                label = { Text("${currencyDisplayName(info.currency)} ${info.currency}") },
            )
        }
    }
}

@Composable
private fun RefreshStatusRow(
    lastUpdatedAt: Long?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = lastUpdatedAt?.let { "更新于 ${formatUpdatedAt(it)}" } ?: "尚未获取到余额",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 1.8.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(6.dp))
                Text("刷新中…", style = MaterialTheme.typography.labelMedium)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("立即刷新", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    error: UiError,
    onRetry: () -> Unit,
    onChangeKey: () -> Unit,
) {
    val contentColor = MaterialTheme.colorScheme.onErrorContainer
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 13.dp, bottom = 3.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "余额更新失败",
                        style = MaterialTheme.typography.titleSmall,
                        color = contentColor,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = error.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                if (error.isAuthError) {
                    TextButton(
                        onClick = onChangeKey,
                        colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
                    ) {
                        Text("更换 API Key")
                    }
                }
                TextButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
                ) {
                    Text("重试")
                }
            }
        }
    }
}

@Composable
private fun FullErrorState(
    error: UiError,
    onRetry: () -> Unit,
    onChangeKey: () -> Unit,
) {
    AppCard(contentPadding = PaddingValues(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (error.isAuthError) Icons.Rounded.Key else Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (error.isAuthError) "API Key 需要更新" else "暂时没有拿到余额",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = error.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            if (error.isAuthError) {
                Button(
                    onClick = onChangeKey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(15.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("更换 API Key")
                }
                Spacer(Modifier.height(2.dp))
                TextButton(onClick = onRetry) { Text("重新获取") }
            } else {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(15.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("重新获取")
                }
            }
        }
    }
}

@Composable
private fun DashboardLoading() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 88.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(34.dp),
            strokeWidth = 3.dp,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "正在获取官方余额…",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "余额查询不会产生 API 调用费用",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OfficialUsageCard(onClick: () -> Unit) {
    AppCard(onClick = onClick, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(15.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(25.dp),
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "查看用量与账单",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "打开 DeepSeek 官方页面，明细以官方为准",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun DashboardFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "数据来自官方 API · 仅保存在本机",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}

private fun formatUpdatedAt(epochMillis: Long): String {
    val zone = ZoneId.systemDefault()
    val time = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = LocalDate.now(zone)
    val day = time.toLocalDate()
    return when (day) {
        today -> "今天 ${time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA))}"
        today.minusDays(1) -> "昨天 ${time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA))}"
        else -> {
            val pattern = if (day.year == today.year) "M月d日 HH:mm" else "yyyy年M月d日 HH:mm"
            time.format(DateTimeFormatter.ofPattern(pattern, Locale.CHINA))
        }
    }
}
