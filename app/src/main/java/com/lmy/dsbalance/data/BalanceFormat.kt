package com.lmy.dsbalance.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

fun BalanceInfo.totalOrZero(): BigDecimal =
    totalBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO

fun BalanceInfo.grantedOrZero(): BigDecimal =
    grantedBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO

fun BalanceInfo.toppedUpOrZero(): BigDecimal =
    toppedUpBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO

fun currencySymbol(currency: String): String = when (currency.uppercase(Locale.ROOT)) {
    "CNY" -> "¥"
    "USD" -> "$"
    else -> "${currency.uppercase(Locale.ROOT)} "
}

fun currencyDisplayName(currency: String): String = when (currency.uppercase(Locale.ROOT)) {
    "CNY" -> "人民币"
    "USD" -> "美元"
    else -> currency.uppercase(Locale.ROOT)
}

/** Formats a fiat amount with two decimals and US-style thousands separators. */
fun formatAmount(amount: BigDecimal, currency: String): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }
    val formatter = DecimalFormat("#,##0.00", symbols).apply {
        roundingMode = RoundingMode.HALF_UP
        isGroupingUsed = true
    }
    val formatted = formatter.format(amount.setScale(2, RoundingMode.HALF_UP))
    return currencySymbol(currency) + formatted
}

fun formatSignedAmount(delta: BigDecimal, currency: String): String {
    val sign = if (delta.signum() >= 0) "+" else "−"
    return sign + formatAmount(delta.abs(), currency)
}

/**
 * CNY first, then USD, then any future currency alphabetically. The API is
 * documented to return CNY or USD, but unknown codes are shown rather than lost.
 */
fun BalanceResponse.orderedInfos(): List<BalanceInfo> =
    balanceInfos
        .filter { it.currency.isNotBlank() }
        .sortedWith(
            compareBy<BalanceInfo>(
                { currencyRank(it.currency) },
                { it.currency.uppercase(Locale.ROOT) },
            ),
        )

private fun currencyRank(currency: String): Int = when (currency.uppercase(Locale.ROOT)) {
    "CNY" -> 0
    "USD" -> 1
    else -> 2
}
