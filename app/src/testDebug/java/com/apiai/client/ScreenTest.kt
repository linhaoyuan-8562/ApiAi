package com.apiai.client

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h852dp-port")
class ScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun startAndSettings() {
        ui.waitUntil(15000) { ui.onAllNodesWithText("开始模拟体验").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("暂无可用的真实服务").assertIsDisplayed()
        ui.onNodeWithText("设置").performScrollTo().performClick()
        ui.onNodeWithText("深色").performClick()
        ui.onNodeWithText("版本 1.0.1-internal").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("更新公告").performScrollTo().performClick()
        ui.onNodeWithText("V1.0.1-internal 更新公告").assertIsDisplayed()
        ui.onNodeWithText("知道了").performClick()
        ui.onNodeWithText("清除全部本地数据").performScrollTo().performClick()
        ui.onNodeWithText("取消").performClick()
        ui.onNodeWithText("模拟连接").performScrollTo().performClick()
        ui.onNodeWithText("添加模拟连接").assertIsDisplayed()
        val divider = ui.onNodeWithTag("connection-divider")
        divider.assertIsDisplayed().assertWidthIsEqualTo(androidx.compose.ui.unit.Dp(40f))
        ui.onNodeWithText("已保存连接").assertIsDisplayed()
        ui.onNodeWithText("暂无已保存连接").assertIsDisplayed()
    }
}
