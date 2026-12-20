package com.apiai.client

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class LaunchTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun showsMockNoticeOnFirstLaunch() {
        compose.onNodeWithText(compose.activity.getString(R.string.mock_notice)).assertExists()
        compose.onNodeWithText(compose.activity.getString(R.string.no_provider)).assertExists()
    }
}
