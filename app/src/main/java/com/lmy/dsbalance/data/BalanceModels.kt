package com.lmy.dsbalance.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One currency balance returned by DeepSeek's official balance endpoint.
 * Amounts stay as strings in the model because that is how the API sends them;
 * parsing with [BigDecimal] happens only when displaying or comparing values.
 */
@Serializable
data class BalanceInfo(
    val currency: String,
    @SerialName("total_balance") val totalBalance: String,
    @SerialName("granted_balance") val grantedBalance: String = "0",
    @SerialName("topped_up_balance") val toppedUpBalance: String = "0",
)

@Serializable
data class BalanceResponse(
    @SerialName("is_available") val isAvailable: Boolean = false,
    @SerialName("balance_infos") val balanceInfos: List<BalanceInfo> = emptyList(),
)

/** A locally recorded successful refresh. It is not fetched from a usage API. */
@Serializable
data class BalanceSnapshot(
    val fetchedAt: Long,
    val isAvailable: Boolean,
    val balances: List<BalanceInfo>,
)

fun BalanceResponse.asSnapshot(fetchedAt: Long): BalanceSnapshot =
    BalanceSnapshot(fetchedAt = fetchedAt, isAvailable = isAvailable, balances = balanceInfos)

/** JSON settings shared by the network client and the local cache. */
internal val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}
