package com.reewaaz.tonal

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tonal.data.ToneStyle
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.ui.Tab
import com.reewaaz.tonal.ui.TonalAppRoot
import com.reewaaz.tonal.ui.TonalAppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** UI-level flow tests driving the real Compose tree with semantics actions. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AppFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun reset() {
        context.getSharedPreferences("tonal_store", Context.MODE_PRIVATE).edit().clear().commit()
        WidgetStore.setPaletteId(context, "jade")
        WidgetStore.setThemeMode(context, "light")
        WidgetStore.setLastUpdateCheck(context, System.currentTimeMillis())
    }

    private fun settle(millis: Long = 500) {
        Thread.sleep(millis)
        compose.waitForIdle()
    }

    @Test
    fun studioNoteCanBeWrittenAndSavedToLibrary() {
        val state = TonalAppState(context)
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()

        compose.onNodeWithText("Studio").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Write a note").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("New note").assertIsDisplayed()

        compose.onNodeWithText("A little note").performTextReplacement("Sunday plan")
        compose.onNodeWithText("Tap to write a thought, a reminder, or a tiny win worth keeping.").performTextReplacement("Long walk, then call home.")
        compose.waitForIdle()

        compose.onNodeWithText("Save").performClick()
        settle()

        val saved = WidgetStore.configs(context)
        assertEquals(1, saved.size)
        val note = saved.single()
        assertEquals(WidgetType.DAILY_NOTE, note.type)
        assertEquals("Sunday plan", note.title)
        assertEquals("Long walk, then call home.", note.body)
        assertFalse(note.fromBuiltIn)
        assertTrue(note.keepInLibrary)
        assertEquals(Tab.MINE, state.tab)
        compose.onNodeWithText("Sunday plan").assertIsDisplayed()
    }

    @Test
    fun builtInCanBeRestyledAndSavedWithoutPinning() {
        val state = TonalAppState(context)
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()

        compose.onNodeWithText("Daylight Clock").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Restyle Daylight Clock").assertIsDisplayed()
        compose.onNodeWithContentDescription("Vivid tone").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        settle()

        val saved = WidgetStore.configs(context).single()
        assertEquals(WidgetType.CLOCK_DAYLIGHT, saved.type)
        assertEquals(ToneStyle.VIVID, saved.style)
        assertTrue(saved.fromBuiltIn)
        assertTrue(saved.keepInLibrary)
        assertTrue(WidgetStore.bindings(context).isEmpty())
    }

    @Test
    fun paletteChoicePersistsAndUpdatesState() {
        val state = TonalAppState(context)
        state.tab = Tab.MINE
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        settle(900)

        compose.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("About & updates"))
        compose.waitForIdle()
        // With the About section at the bottom, the whole Appearance card sits mid-screen.
        compose.onNodeWithText("Iris").performClick()
        settle(300)

        assertEquals("iris", WidgetStore.paletteId(context))
        assertEquals("iris", state.paletteId)
        // Theme chips also persist.
        compose.onAllNodesWithText("Dark")[0].performClick()
        settle(300)
        assertEquals("dark", WidgetStore.themeMode(context))
        assertNotNull(state.configs)
    }
}
