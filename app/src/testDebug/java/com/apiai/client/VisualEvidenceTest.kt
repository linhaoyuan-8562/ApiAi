package com.apiai.client

import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.io.File
import android.graphics.Bitmap
import org.junit.After
import org.junit.Assume.assumeTrue
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = DemoTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VisualEvidenceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @After fun clearFixture() {
        if (System.getProperty("apiai.visualEvidenceDir") != null) {
            val app = ui.activity.application as DemoTestApplication
            ui.activityRule.scenario.close()
            runBlocking {
                kotlinx.coroutines.withTimeout(5000) { app.container.client.clear(true) }
            }
        }
    }

    private fun scenario(prefix: String, summary: Boolean = false) {
        val destination = System.getProperty("apiai.visualEvidenceDir")
        assumeTrue(destination != null)
        val dir = File(checkNotNull(destination))
        check(dir.isDirectory || dir.mkdirs())
        fun capture(label: String, dialog: Boolean = false) {
            ui.waitForIdle()
            val image = ui.runOnUiThread {
                val window = if (dialog) checkNotNull(ShadowDialog.getLatestDialog().window) else ui.activity.window
                val decor = window.decorView
                Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888).also {
                    decor.draw(Canvas(it))
                }
            }
            File(dir, "$prefix-$label.png").outputStream().use { file ->
                check(image.compress(Bitmap.CompressFormat.PNG, 100, file))
            }
        }

        ui.waitUntil(15000) { ui.onAllNodesWithText("开始模拟体验").fetchSemanticsNodes().isNotEmpty() }
        capture("onboarding")
        ui.onNodeWithText("开始模拟体验").performScrollTo().performClick()
        ui.waitUntil(15000) { ui.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() }
        if (prefix == "pad-dark") capture("announcement", dialog = true)
        ui.onNodeWithText("知道了").performClick()
        capture("chat")
        if (prefix.startsWith("phone")) {
            ui.onNodeWithContentDescription("历史会话").performClick()
            capture("history")
            ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        }
        ui.onNodeWithContentDescription("设置").performClick()
        capture("settings")
        ui.onNodeWithText("模拟连接").performScrollTo().performClick()
        ui.onNodeWithTag("connection-divider").assertIsDisplayed()
        capture("connections")
        if (summary) {
            repeat(2) { ui.onNodeWithContentDescription("返回").performClick() }
            ui.onNodeWithText("模拟文字").performClick()
            capture("models", dialog = true)
            ui.onNodeWithTag("model-demo-format").performClick()
            ui.waitUntil(10000) { ui.onAllNodesWithTag("model-demo-format").fetchSemanticsNodes().isEmpty() }
            ui.onNodeWithText("输入模拟消息").performTextInput("展示格式示例")
            ui.onNodeWithText("发送").performClick()
            ui.waitUntil(15000) { ui.onAllNodesWithText("展开思考摘要").fetchSemanticsNodes().isNotEmpty() }
            ui.onNodeWithText("展开思考摘要").performClick()
            capture("summary")
        }
    }

    @Test @Config(qualifiers = "w360dp-h800dp-port-notnight")
    fun phoneLight() = scenario("phone-light")

    @Test @Config(qualifiers = "w360dp-h800dp-port-night")
    fun phoneDark() = scenario("phone-dark")

    @Test @Config(qualifiers = "w1280dp-h800dp-land-notnight")
    fun padLight() = scenario("pad-light")

    @Test @Config(qualifiers = "w1280dp-h800dp-land-night")
    fun padDark() = scenario("pad-dark", summary = true)
}
