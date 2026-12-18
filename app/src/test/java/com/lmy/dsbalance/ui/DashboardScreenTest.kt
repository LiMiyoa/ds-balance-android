package com.lmy.dsbalance.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.lmy.dsbalance.AppLinks
import com.lmy.dsbalance.data.BalanceInfo
import com.lmy.dsbalance.data.BalanceResponse
import com.lmy.dsbalance.data.BalanceSnapshot
import com.lmy.dsbalance.ui.screens.DashboardScreen
import com.lmy.dsbalance.ui.theme.DSBalanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DashboardScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dashboardShowsBalanceBreakdownTrendAndOfficialUsageAction() {
        var openedUrl: String? = null
        var refreshClicks = 0
        val cny = BalanceInfo(
            currency = "CNY",
            totalBalance = "1234.50",
            grantedBalance = "34.50",
            toppedUpBalance = "1200.00",
        )
        val state = AppUiState(
            screen = AppScreen.Dashboard,
            balance = BalanceResponse(isAvailable = true, balanceInfos = listOf(cny)),
            lastUpdatedAt = 1_797_000_000_000L,
            selectedCurrency = "CNY",
            history = listOf(
                BalanceSnapshot(1000L, true, listOf(BalanceInfo("CNY", "1250.00", "50.00", "1200.00"))),
                BalanceSnapshot(2000L, true, listOf(cny)),
            ),
            keyHint = "sk-••••••••3450",
        )

        composeRule.setContent {
            DSBalanceTheme {
                DashboardScreen(
                    state = state,
                    onRefresh = { refreshClicks++ },
                    onOpenSettings = {},
                    onSelectCurrency = {},
                    onOpenUrl = { openedUrl = it },
                    onChangeKey = {},
                )
            }
        }

        composeRule.onNodeWithText("¥1,234.50").assertIsDisplayed()
        composeRule.onNodeWithText("充值余额").assertExists()
        composeRule.onNodeWithText("¥1,200.00").assertExists()
        composeRule.onNodeWithText("赠金余额").assertExists()
        composeRule.onNodeWithText("¥34.50").assertExists()
        composeRule.onNodeWithText("可正常调用").assertExists()
        composeRule.onNodeWithText("余额变化").performScrollTo().assertExists()
        composeRule.onNodeWithText("−¥15.50").assertExists()

        composeRule.onNodeWithText("查看用量与账单").performScrollTo().performClick()
        assertEquals(AppLinks.USAGE, openedUrl)

        composeRule.onNodeWithText("立即刷新").performScrollTo().performClick()
        assertEquals(1, refreshClicks)
    }

    @Test
    fun currencyChipSelectsUsd() {
        var selected: String? = null
        val state = AppUiState(
            screen = AppScreen.Dashboard,
            balance = BalanceResponse(
                isAvailable = true,
                balanceInfos = listOf(
                    BalanceInfo("CNY", "12.00", "0.00", "12.00"),
                    BalanceInfo("USD", "3.50", "0.00", "3.50"),
                ),
            ),
            lastUpdatedAt = 1000L,
            selectedCurrency = "CNY",
        )
        composeRule.setContent {
            DSBalanceTheme {
                DashboardScreen(
                    state = state,
                    onRefresh = {},
                    onOpenSettings = {},
                    onSelectCurrency = { selected = it },
                    onOpenUrl = {},
                    onChangeKey = {},
                )
            }
        }

        composeRule.onNodeWithText("人民币 CNY").assertIsDisplayed()
        composeRule.onNodeWithText("美元 USD").performClick()
        assertEquals("USD", selected)
        composeRule.onNodeWithText("再刷新一次，这里会画出余额变化。记录只保存在本机，不代表官方账单。").assertExists()
    }

    @Test
    fun invalidKeyErrorOffersKeyReplacement() {
        var changeKeyClicks = 0
        val state = AppUiState(
            screen = AppScreen.Dashboard,
            balance = null,
            isRefreshing = false,
            error = UiError(
                message = "API Key 无效或已失效，请检查后重新保存。",
                isAuthError = true,
            ),
        )
        composeRule.setContent {
            DSBalanceTheme {
                DashboardScreen(
                    state = state,
                    onRefresh = {},
                    onOpenSettings = {},
                    onSelectCurrency = {},
                    onOpenUrl = {},
                    onChangeKey = { changeKeyClicks++ },
                )
            }
        }

        composeRule.onNodeWithText("API Key 需要更新").assertIsDisplayed()
        composeRule.onNodeWithText("更换 API Key").performClick()
        assertEquals(1, changeKeyClicks)
        assertTrue(state.error!!.isAuthError)
    }
}
