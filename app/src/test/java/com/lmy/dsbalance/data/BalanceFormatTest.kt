package com.lmy.dsbalance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class BalanceFormatTest {

    @Test
    fun parsesOfficialCnyResponse() {
        val json = """
            {
              "is_available": true,
              "balance_infos": [
                {
                  "currency": "CNY",
                  "total_balance": "110.00",
                  "granted_balance": "10.00",
                  "topped_up_balance": "100.00"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppJson.decodeFromString<BalanceResponse>(json)

        assertTrue(parsed.isAvailable)
        assertEquals(1, parsed.balanceInfos.size)
        val cny = parsed.balanceInfos.single()
        assertEquals("CNY", cny.currency)
        assertEquals(BigDecimal("110.00"), cny.totalOrZero())
        assertEquals(BigDecimal("10.00"), cny.grantedOrZero())
        assertEquals(BigDecimal("100.00"), cny.toppedUpOrZero())
        assertEquals("¥110.00", formatAmount(cny.totalOrZero(), cny.currency))
    }

    @Test
    fun ignoresUnknownFieldsAndDefaultsMissingBreakdowns() {
        val json = """
            {
              "is_available": false,
              "balance_infos": [
                {"currency": "USD", "total_balance": "12.5", "future_field": "ignored"}
              ],
              "unexpected": {"a": 1}
            }
        """.trimIndent()

        val parsed = AppJson.decodeFromString<BalanceResponse>(json)

        assertFalse(parsed.isAvailable)
        val usd = parsed.balanceInfos.single()
        assertEquals(0, BigDecimal("12.50").compareTo(usd.totalOrZero()))
        assertEquals("$12.50", formatAmount(usd.totalOrZero(), usd.currency))
        assertEquals(BigDecimal.ZERO, usd.grantedOrZero())
        assertEquals(BigDecimal.ZERO, usd.toppedUpOrZero())
    }

    @Test
    fun ordersCnyBeforeUsdAndKeepsOtherCurrencies() {
        val infos = BalanceResponse(
            isAvailable = true,
            balanceInfos = listOf(
                BalanceInfo("USD", "1.00", "0", "1.00"),
                BalanceInfo("EUR", "2.00", "0", "2.00"),
                BalanceInfo("CNY", "3.00", "0", "3.00"),
            ),
        ).orderedInfos()

        assertEquals(listOf("CNY", "USD", "EUR"), infos.map { it.currency })
    }

    @Test
    fun formatsAmountsWithGroupingAndTwoDecimals() {
        assertEquals("¥1,234.50", formatAmount(BigDecimal("1234.5"), "CNY"))
        assertEquals("$0.01", formatAmount(BigDecimal("0.005"), "USD"))
        assertEquals("¥-12.34", formatAmount(BigDecimal("-12.34"), "CNY"))
    }

    @Test
    fun formatsSignedChanges() {
        assertEquals("+¥10.00", formatSignedAmount(BigDecimal("10"), "CNY"))
        assertEquals("−$2.50", formatSignedAmount(BigDecimal("-2.5"), "USD"))
        assertEquals("+$0.00", formatSignedAmount(BigDecimal.ZERO, "USD"))
    }

    @Test
    fun unknownCurrencyFallsBackToItsCode() {
        assertEquals("EUR 12.00", formatAmount(BigDecimal("12"), "EUR"))
        assertEquals("EUR", currencyDisplayName("eur"))
    }

    @Test
    fun malformedAmountBecomesZeroInsteadOfCrashing() {
        val info = BalanceInfo("CNY", totalBalance = "not-a-number", grantedBalance = "", toppedUpBalance = "")
        assertEquals(BigDecimal.ZERO, info.totalOrZero())
        assertEquals(BigDecimal.ZERO, info.grantedOrZero())
        assertEquals(BigDecimal.ZERO, info.toppedUpOrZero())
    }
}
