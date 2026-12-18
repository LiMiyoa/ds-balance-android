package com.lmy.dsbalance

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Launches the real activity so the default AndroidViewModel constructor,
 * content view setup and fresh-install routing are exercised together.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppStartupTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun freshInstallLandsOnSetupScreen() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("验证并保存").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("DS 余额").assertExists()
        composeRule.onNodeWithText("把 DeepSeek\n余额装进口袋").assertExists()
        composeRule.onNodeWithText("验证并保存").performScrollTo().assertExists()
    }
}
