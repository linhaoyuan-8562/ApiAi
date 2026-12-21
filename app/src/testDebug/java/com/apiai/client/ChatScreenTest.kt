package com.apiai.client

import androidx.compose.ui.test.*
import androidx.room.Room
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.app.AppContainer
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.apiai.client.data.secrets.PrivateStore
import com.apiai.client.app.ClientApplication
import java.io.File
import javax.crypto.KeyGenerator
import org.junit.Rule
import org.junit.Assert.assertEquals
import kotlinx.coroutines.flow.first
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

internal class DemoTestApplication : ClientApplication() {
    override val container by lazy {
        val key = KeyGenerator.getInstance("AES").generateKey()
        val store = PrivateStore(File(noBackupFilesDir, "fixture")) { key }
        val db = Room.inMemoryDatabaseBuilder(this, ApiDatabase::class.java).build()
        AppContainer(this, db, store)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = DemoTestApplication::class)
class ChatScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun waitText(value: String) {
        ui.waitUntil(15000) { ui.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
    }

    @org.junit.After fun clearFixture() {
        val application = ui.activity.application as DemoTestApplication
        ui.activityRule.scenario.close()
        kotlinx.coroutines.runBlocking {
            kotlinx.coroutines.withTimeout(5000) { application.container.client.clear(true) }
        }
    }

    private fun enter() {
        waitText("开始模拟体验")
        ui.onNodeWithText("开始模拟体验").performScrollTo().performClick()
        waitText("V1.0.1-internal 更新公告")
        ui.onNodeWithText("知道了").performClick()
        waitText("输入模拟消息")
    }

    @Test @Config(qualifiers = "w393dp-h852dp-port")
    fun sendAndChangeModel() {
        enter()
        ui.onNodeWithContentDescription("历史会话").performClick()
        ui.onNodeWithText("历史会话").assertIsDisplayed()
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.onNodeWithText("输入模拟消息").performTextInput("合成问题")
        ui.onNodeWithText("发送").performClick()
        waitText("这是本地模拟回复。")
        ui.onNodeWithText("复制").assertExists()
        ui.onNodeWithText("模拟文字").performClick()
        ui.onNodeWithText("模拟排版").performClick()
        waitText("想聊点什么？")
        ui.onNodeWithText("这是本地模拟回复。").assertDoesNotExist()
        ui.onNodeWithText("输入模拟消息").performTextInput("合成摘要示例")
        ui.onNodeWithText("发送").performClick()
        waitText("展开思考摘要")
        val summary = "合成示例演示表格、代码块与公式的排版。"
        ui.onNodeWithText(summary).assertDoesNotExist()
        ui.onNodeWithText("展开思考摘要").performClick()
        ui.onNodeWithText(summary).assertIsDisplayed()
        ui.onNodeWithText("收起思考摘要").performClick()
        ui.onNodeWithText(summary).assertDoesNotExist()
    }

    @Test @Config(qualifiers = "w720dp-h393dp-land")
    fun largeFontLandscape() {
        enter()
        try {
            org.robolectric.RuntimeEnvironment.setFontScale(2f)
            ui.activityRule.scenario.recreate()
            waitText("输入模拟消息")
            ui.onNodeWithText("V1.0.1-internal 更新公告").assertDoesNotExist()
            org.junit.Assert.assertEquals(2f, ui.activity.resources.configuration.fontScale, 0.01f)
            ui.onNodeWithText("发送").assertIsDisplayed()
            ui.onNodeWithText("输入模拟消息").assertIsDisplayed()
        } finally {
            org.robolectric.RuntimeEnvironment.setFontScale(1f)
        }
    }

    @Test @Config(qualifiers = "w1280dp-h800dp-land-night")
    fun expandedHistoryAndDraft() {
        enter()
        ui.onNodeWithText("历史会话").assertIsDisplayed()
        ui.onNodeWithText("输入模拟消息").assertIsDisplayed()
        val repo = (ui.activity.application as DemoTestApplication).container.client
        val count = kotlinx.coroutines.runBlocking { repo.dao.history("", 50).first().size }
        org.junit.Assert.assertEquals(1, count)
        ui.onAllNodesWithText("新会话").assertCountEquals(1)
        ui.onNodeWithText("新会话").assertIsDisplayed()
        ui.onNodeWithText("输入模拟消息").performTextInput("模拟草稿")
        ui.onNodeWithText("模拟草稿").assertIsDisplayed()
        val toolbar = ui.onNodeWithTag("chat-top-bar").getUnclippedBoundsInRoot()
        val composer = ui.onNodeWithTag("chat-composer").getUnclippedBoundsInRoot()
        assertEquals(toolbar.left, composer.left)
        assertEquals(toolbar.right, composer.right)
        repeat(10) {
            ui.onNodeWithContentDescription("设置").performClick()
            ui.onNodeWithText("关于").assertExists()
            ui.onNodeWithContentDescription("返回").performClick()
            ui.onNodeWithText("模拟草稿").assertIsDisplayed()
            assertEquals(toolbar, ui.onNodeWithTag("chat-top-bar").getUnclippedBoundsInRoot())
        }
        repeat(10) {
            ui.onNodeWithContentDescription("选择模拟模型").performClick()
            ui.onNodeWithTag("model-demo").performClick()
            ui.waitUntil(10000) { ui.onAllNodesWithTag("model-demo").fetchSemanticsNodes().isEmpty() }
            ui.onNodeWithText("模拟草稿").assertIsDisplayed()
        }
        assertEquals(1, kotlinx.coroutines.runBlocking { repo.dao.history("", 50).first().size })
    }
}
