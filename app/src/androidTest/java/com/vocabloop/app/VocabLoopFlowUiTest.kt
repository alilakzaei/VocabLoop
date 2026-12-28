package com.vocabloop.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VocabLoopFlowUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeDashboardDisplaysPrimaryLearningActionsAndNavigatesToImport() {
        composeRule.onNodeWithText("شروع یادگیری").assertIsDisplayed()
        composeRule.onNodeWithText("ورود بسته JSON").performClick()
        composeRule.onNodeWithText("ورود بسته واژگان (JSON)").assertIsDisplayed()
        composeRule.onNodeWithText("بررسی و پیش‌نمایش بسته").assertIsDisplayed()
    }
}
