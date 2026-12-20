package com.material.pomodorotimer

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = PomodoroApp::class)
class AppSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun waitText(text: String, timeout: Long = 15_000) {
        rule.waitUntil(timeoutMillis = timeout) {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun hasTextNode(text: String): Boolean =
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** Semantics click bypasses hit-testing, so bottom-anchored snackbars cannot swallow it. */
    private fun clickSemantics(text: String) {
        rule.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun clickRail(label: String) {
        rule.onNode(hasText(label) and hasClickAction()).performClick()
    }

    @Test
    fun coreFlowsWorkEndToEnd() {
        waitText("倒计时")
        rule.onAllNodesWithText("专注").onFirst().assertIsDisplayed()
        rule.onNodeWithText("倒计时").assertIsDisplayed()
        rule.onNodeWithText("番茄钟").assertIsDisplayed()
        rule.onNodeWithText("正计时").assertIsDisplayed()

        // Countdown custom time + start/pause/end
        clickSemantics("调整时长")
        waitText("倒计时时长")
        clickSemantics("15 分钟")
        rule.waitForIdle()
        clickSemantics("保存")
        rule.waitForIdle()
        rule.waitUntil(5_000) { hasTextNode("15:00") }

        // While the timer is RUNNING the ticker + ring frame loop keep Compose busy by design,
        // so freeze the test clock for that window and drive frames manually.
        rule.mainClock.autoAdvance = false
        clickSemantics("开始")
        rule.mainClock.advanceTimeBy(120L)
        rule.waitForIdle()
        assertTrue("expected running label", hasTextNode("专注中"))
        clickSemantics("暂停")
        rule.mainClock.advanceTimeBy(120L)
        rule.waitForIdle()
        rule.mainClock.autoAdvance = true
        waitText("已暂停")
        clickSemantics("结束")
        waitText("准备开始")
        rule.waitUntil(5_000) { hasTextNode("15:00") }

        // Countdown days: add an event
        clickRail("倒数日")
        waitText("还没有倒数日")
        clickSemantics("添加倒数日")
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("测试倒数日")
        clickSemantics("保存")
        waitText("1 个即将到来 · 0 个已过去")
        rule.onNodeWithText("测试倒数日").assertIsDisplayed()

        // Stats: empty state (the sub-minute session was intentionally not recorded)
        clickRail("统计")
        waitText("总专注时长")
        rule.onNodeWithText("还没有专注记录").assertIsDisplayed()

        // Settings: switch, preset theme, custom color picker
        clickRail("设置")
        waitText("提醒声音")
        val switchNode = rule.onNode(hasText("倒计时提醒") and hasClickAction())
        switchNode.assertIsOn()
        switchNode.performClick()
        switchNode.assertIsOff()
        switchNode.performClick()
        switchNode.assertIsOn()

        rule.onNodeWithContentDescription("青瓷").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("青瓷 · 深色模式跟随系统").assertIsDisplayed()

        rule.onNodeWithText("自定义任意颜色").performScrollTo().performClick()
        waitText("自定义主题色")
        val hexField = rule.onNode(hasSetTextAction())
        hexField.performTextClearance()
        hexField.performTextInput("123456")
        clickSemantics("应用")
        waitText("自定义 · #123456")
        rule.onNodeWithText("自定义 · #123456").assertIsDisplayed()
    }
}
