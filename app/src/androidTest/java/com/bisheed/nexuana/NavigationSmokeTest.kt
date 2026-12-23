package com.bisheed.nexuana

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationSmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /** Which screen appears depends on the permission and setup state of the device. */
    @Test
    fun appOpensOnAStartScreen() {
        val start = hasTestTag("permission_screen") or
            hasTestTag("folder_screen") or
            hasTestTag("library_screen")

        compose.waitUntil(5_000) {
            compose.onAllNodes(start).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
