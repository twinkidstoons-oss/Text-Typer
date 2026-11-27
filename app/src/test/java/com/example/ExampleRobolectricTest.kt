package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.db.TypingDatabase
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.TypingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Typing Master", context.getString(R.string.app_name))
    }

    @Test
    fun `navigate from home to lessons and verify 5 chapters appear only after selecting lesson`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("continue_learning_button").assertIsDisplayed()

        // Navigate to Lessons tab
        composeRule.onNodeWithTag("nav_lessons").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lesson_card_1").assertIsDisplayed()

        // Chapters are not rendered until selecting a lesson
        composeRule.onNodeWithTag("chapter_card_1_1").assertDoesNotExist()

        // Select Lesson 1 -> exact 5 chapters appear
        composeRule.onNodeWithTag("lesson_card_1").performClick()
        composeRule.waitForIdle()
        for (idx in 1..5) {
            composeRule.onNodeWithTag("chapters_list")
                .performScrollToNode(hasTestTag("chapter_card_1_$idx"))
            composeRule.onNodeWithTag("chapter_card_1_$idx").assertIsDisplayed()
        }

        // Open Chapter 1 Introduction and complete it to unlock Chapter 2
        composeRule.onNodeWithTag("chapters_list")
            .performScrollToNode(hasTestTag("chapter_card_1_1"))
        composeRule.onNodeWithTag("chapter_card_1_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Finger-to-Key Map").assertIsDisplayed()
        composeRule.onNodeWithTag("complete_intro_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("chapter_timer_pill").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Chapter 2 Basic Letters practice view is now active with 5:00 timer and Virtual Keyboard
        composeRule.onNodeWithTag("chapter_timer_pill").assertIsDisplayed()
        composeRule.onNodeWithText("5:00").assertIsDisplayed()
        composeRule.onNodeWithTag("virtual_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("typing_prompt_display").assertIsDisplayed()

        // Tap keys 'a' and 's' on the virtual keyboard
        composeRule.onNodeWithTag("key_a").performClick()
        composeRule.onNodeWithTag("key_s").performClick()
        composeRule.waitForIdle()

        // Cycle keyboard mode: VIRTUAL -> NATIVE -> EXTERNAL
        composeRule.onNodeWithTag("practice_keyboard_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("native_keyboard_bar").assertIsDisplayed()

        composeRule.onNodeWithTag("practice_keyboard_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("external_keyboard_banner").assertIsDisplayed()
    }

    @Test
    fun `settings external keyboard options can be configured`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasAnyDescendant(hasTestTag("kb_mode_external")))
        composeRule.onNodeWithTag("kb_mode_external").performClick()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasAnyDescendant(hasTestTag("toggle_external_guide")))
        composeRule.onNodeWithTag("toggle_auto_external").performClick()
        composeRule.onNodeWithTag("toggle_external_guide").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list").performScrollToIndex(0)
        composeRule.onNodeWithTag("settings_back_button").performClick()
        composeRule.mainClock.advanceTimeBy(1000)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("continue_learning_button").assertIsDisplayed()
    }

    @Test
    fun `repository persists chapter progress and exports valid json`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TypingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settings = SettingsDataStore(context)
        val repo = TypingRepository(db.typingDao(), settings)

        val passed = repo.recordChapterAttempt(
            lessonId = 1,
            chapterIndex = 2,
            wpm = 28,
            accuracy = 94,
            elapsedSeconds = 40,
            charsTyped = 95,
            accuracyThreshold = 85
        )
        assertTrue(passed)

        val stored = repo.chapterProgressFlow.first()
        assertEquals(1, stored.size)
        assertEquals(28, stored.first().bestWpm)
        assertTrue(stored.first().completed)

        val exported = repo.exportProgressJson()
        assertTrue(exported.contains("\"bestWpm\": 28"))
        assertTrue(exported.contains("\"lessonId\": 1"))

        repo.resetAllProgress(includeSettings = false)
        assertEquals(0, repo.chapterProgressFlow.first().size)

        val importResult = repo.importProgressJson(exported)
        assertTrue(importResult.isSuccess)
        assertEquals(1, repo.chapterProgressFlow.first().size)

        db.close()
    }
}
