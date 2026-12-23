package ir.ac.kut.farnama

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class ScreenLifecycleTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun open(code: String) {
        compose.onNode(hasSetTextAction()).performTextInput(code)
        compose.onNodeWithContentDescription("ثبت کد").performClick()
    }

    private fun waitForEditor() {
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 3
        }
    }

    @Test fun messageDraftSurvivesRecreationAndClearsAfterLeaving() {
        open("۳۰۲")
        waitForEditor()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("recipient")
        compose.activityRule.scenario.recreate()
        waitForEditor()
        compose.onNodeWithText("recipient").assertExists()
        compose.onNodeWithText("بازگشت").performClick()
        compose.onNodeWithText("خانه").performClick()
        open("302")
        waitForEditor()
        compose.onNodeWithText("recipient").assertDoesNotExist()
        compose.onNodeWithText("گیرنده").assertExists()
    }

    @Test fun newRequestKeepsTitleAcrossRecreation() {
        open("202")
        compose.onNodeWithText("عنوان برنامه را وارد کنید").performTextInput("workshop")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("workshop").assertExists()
        compose.onNodeWithText("بازگشت").performClick()
        compose.onNodeWithText("خروج بدون ذخیره").performClick()
        compose.onNodeWithText("درخواست‌ها").assertExists()
    }
}
