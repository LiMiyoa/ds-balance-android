package com.lmy.dsbalance.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.lmy.dsbalance.data.BalanceInfo
import com.lmy.dsbalance.data.BalanceSnapshot
import com.lmy.dsbalance.ui.screens.SettingsScreen
import com.lmy.dsbalance.ui.theme.DSBalanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleState = AppUiState(
        screen = AppScreen.Settings,
        keyHint = "sk-••••••••cdef",
        history = listOf(
            BalanceSnapshot(
                fetchedAt = 1000L,
                isAvailable = true,
                balances = listOf(BalanceInfo("CNY", "12.00", "0.00", "12.00")),
            ),
        ),
    )

    @Test
    fun settingsShowsKeyHintAndAllowsChange() {
        var changeClicks = 0
        composeRule.setContent {
            DSBalanceTheme {
                SettingsScreen(
                    state = sampleState,
                    onBack = {},
                    onChangeKey = { changeClicks++ },
                    onRemoveKey = {},
                    onClearHistory = {},
                    onOpenUrl = {},
                )
            }
        }

        composeRule.onNodeWithText("sk-••••••••cdef").assertIsDisplayed()
        composeRule.onNodeWithText("更换").performClick()
        assertEquals(1, changeClicks)
        composeRule.onNodeWithText("官方用量与账单").performScrollTo().assertExists()
        composeRule.onNodeWithText("GitHub 项目主页").performScrollTo().assertExists()
    }

    @Test
    fun removeKeyRequiresConfirmation() {
        var removeClicks = 0
        composeRule.setContent {
            DSBalanceTheme {
                SettingsScreen(
                    state = sampleState,
                    onBack = {},
                    onChangeKey = {},
                    onRemoveKey = { removeClicks++ },
                    onClearHistory = {},
                    onOpenUrl = {},
                )
            }
        }

        composeRule.onNodeWithText("移除").performClick()
        composeRule.onNodeWithText("移除 API Key？").assertIsDisplayed()
        composeRule.onNodeWithText("确认移除").performClick()
        assertEquals(1, removeClicks)
    }

    @Test
    fun clearingHistoryRequiresConfirmation() {
        var clearClicks = 0
        composeRule.setContent {
            DSBalanceTheme {
                SettingsScreen(
                    state = sampleState,
                    onBack = {},
                    onChangeKey = {},
                    onRemoveKey = {},
                    onClearHistory = { clearClicks++ },
                    onOpenUrl = {},
                )
            }
        }

        composeRule.onNodeWithText("清除").performClick()
        composeRule.onNodeWithText("清除余额变化记录？").assertIsDisplayed()
        composeRule.onNodeWithText("清除记录").performClick()
        assertEquals(1, clearClicks)
    }
}
