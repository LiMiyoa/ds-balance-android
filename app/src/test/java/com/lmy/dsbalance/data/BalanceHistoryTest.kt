package com.lmy.dsbalance.data

import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceHistoryTest {

    @Test
    fun appendKeepsChronologicalOrder() {
        val existing = listOf(snapshot(1, "10.00"), snapshot(2, "9.00"))
        val result = appendSnapshot(existing, snapshot(3, "8.00"))

        assertEquals(listOf(1L, 2L, 3L), result.map { it.fetchedAt })
        assertEquals("8.00", result.last().balances.single().totalBalance)
    }

    @Test
    fun appendCapsAtDefaultLimitAndDropsOldestEntries() {
        val existing = (1..MAX_BALANCE_HISTORY).map { snapshot(it.toLong(), "$it.00") }
        val result = appendSnapshot(existing, snapshot(999, "999.00"))

        assertEquals(MAX_BALANCE_HISTORY, result.size)
        assertEquals(2L, result.first().fetchedAt)
        assertEquals(999L, result.last().fetchedAt)
    }

    @Test
    fun customLimitIsRespected() {
        val result = appendSnapshot(
            existing = listOf(snapshot(1, "1.00"), snapshot(2, "2.00")),
            snapshot = snapshot(3, "3.00"),
            limit = 2,
        )

        assertEquals(listOf(2L, 3L), result.map { it.fetchedAt })
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonPositiveLimitIsRejected() {
        appendSnapshot(emptyList(), snapshot(1, "1.00"), limit = 0)
    }

    @Test
    fun snapshotRoundTripsThroughJson() {
        val original = snapshot(123L, "45.67")
        val encoded = AppJson.encodeToString(original)
        val decoded = AppJson.decodeFromString<BalanceSnapshot>(encoded)

        assertEquals(original, decoded)
        assertTrue(encoded.contains("\"total_balance\":\"45.67\""))
    }

    private fun snapshot(timestamp: Long, total: String): BalanceSnapshot = BalanceSnapshot(
        fetchedAt = timestamp,
        isAvailable = true,
        balances = listOf(
            BalanceInfo(
                currency = "CNY",
                totalBalance = total,
                grantedBalance = "0.00",
                toppedUpBalance = total,
            ),
        ),
    )
}
