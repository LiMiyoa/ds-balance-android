package com.lmy.dsbalance.data

const val MAX_BALANCE_HISTORY = 120

/** Keeps the most recent snapshots in chronological order and caps local storage. */
fun appendSnapshot(
    existing: List<BalanceSnapshot>,
    snapshot: BalanceSnapshot,
    limit: Int = MAX_BALANCE_HISTORY,
): List<BalanceSnapshot> {
    require(limit > 0) { "limit must be positive" }
    return (existing + snapshot).takeLast(limit)
}
