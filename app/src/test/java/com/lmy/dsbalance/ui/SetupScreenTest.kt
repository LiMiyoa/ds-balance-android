package com.lmy.dsbalance.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.lmy.dsbalance.AppLinks
import com.lmy.dsbalance.ui.screens.SetupScreen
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
class SetupScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun setupRequiresKeyAndTrimsBeforeSubmitting() {
        var submitted: String? = null
        var openedUrl: String? = null

        composeRule.setContent {
            DSBalanceTheme {
                SetupScreen(
                    state = AppUiState(screen = AppScreen.Setup),
                    editing = false,
                    onSubmit = { submitted = it },
                    onKeyChanged = {},
                    onBack = null,
                    onOpenUrl = { openedUrl = it },
                )
            }
        }

        composeRule.onNodeWithText("把 DeepSeek\n余额装进口袋").assertExists()
        composeRule.onNodeWithText("验证并保存").performScrollTo().assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextInput("  sk-test-abc123  ")
        composeRule.onNodeWithText("验证并保存").assertIsEnabled().performClick()

        assertEquals("sk-test-abc123", submitted)

        composeRule.onNodeWithText("去开放平台创建").performScrollTo().performClick()
        assertEquals(AppLinks.API_KEYS, openedUrl)
    }

    @Test
    fun setupShowsValidationError() {
        val message = "API Key 无效或已失效，请检查后重新保存。"
        composeRule.setContent {
            DSBalanceTheme {
                SetupScreen(
                    state = AppUiState(screen = AppScreen.Setup, setupError = message),
                    editing = false,
                    onSubmit = {},
                    onKeyChanged = {},
                    onBack = null,
                    onOpenUrl = {},
                )
            }
        }

        composeRule.onNodeWithText(message).assertExists()
    }

    @Test
    fun editingModeCanNavigateBackAndShowsReplaceAction() {
        var backClicks = 0
        var openedUrl: String? = null
        composeRule.setContent {
            DSBalanceTheme {
                SetupScreen(
                    state = AppUiState(screen = AppScreen.ChangeKey),
                    editing = true,
                    onSubmit = {},
                    onKeyChanged = {},
                    onBack = { backClicks++ },
                    onOpenUrl = { openedUrl = it },
                )
            }
        }

        composeRule.onNodeWithText("更换 API Key").assertExists()
        composeRule.onNodeWithContentDescription("返回设置").performClick()
        assertEquals(1, backClicks)
        composeRule.onNodeWithText("验证并更换").performScrollTo().assertExists()
        composeRule.onNode(hasSetTextAction()).performTextInput("sk-new-key")
        composeRule.onNodeWithText("验证并更换").performClick()
        composeRule.onNodeWithText("去开放平台创建").performScrollTo().performClick()
        assertEquals(AppLinks.API_KEYS, openedUrl)
    }
}
