package com.reewaaz.tonal

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tonal.data.StudioTemplate
import com.reewaaz.tonal.data.ToneStyle
import com.reewaaz.tonal.data.WidgetDefaults
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.data.simulatedWeather
import com.reewaaz.tonal.ui.Tab
import com.reewaaz.tonal.ui.TonalAppRoot
import com.reewaaz.tonal.ui.TonalAppState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Captures real Compose UI renders through Robolectric to review the app's visual design. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AppScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/snapshots").apply { mkdirs() }

    private fun save(bitmap: Bitmap, name: String) {
        FileOutputStream(File(outDir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun reset(palette: String = "jade", theme: String = "light"): TonalAppState {
        context.getSharedPreferences("tonal_store", Context.MODE_PRIVATE).edit().clear().commit()
        WidgetStore.setPaletteId(context, palette)
        WidgetStore.setThemeMode(context, theme)
        WidgetStore.setLastUpdateCheck(context, System.currentTimeMillis())
        return TonalAppState(context)
    }

    private fun capture(name: String, settleMillis: Long = 1600) {
        Thread.sleep(settleMillis)
        compose.waitForIdle()
        compose.activityRule.scenario.onActivity { activity ->
            val view: View = activity.window.decorView
            if (view.width == 0 || view.height == 0) return@onActivity
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            save(bitmap, name)
        }
    }

    @Test
    fun exploreLight() {
        val state = reset("jade", "light")
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_explore_light.png")
    }

    @Test
    fun exploreScrolledLight() {
        val state = reset("jade", "light")
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        Thread.sleep(1500)
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Month Grid"))
        compose.waitForIdle()
        capture("app_explore_scrolled.png", settleMillis = 1200)
    }

    @Test
    fun exploreScrolledFurther() {
        val state = reset("jade", "light")
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        Thread.sleep(1500)
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Daily Note"))
        compose.waitForIdle()
        capture("app_explore_scrolled2.png", settleMillis = 1200)
    }

    @Test
    fun editorCountdown() {
        val state = reset("coral", "light")
        state.openTemplate(StudioTemplate.COUNTDOWN)
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_editor_countdown.png")
    }

    @Test
    fun editorQuoteDark() {
        val state = reset("rose", "dark")
        state.openTemplate(StudioTemplate.QUOTE)
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_editor_quote_dark.png")
    }

    @Test
    fun editorHydration() {
        val state = reset("amber", "light")
        state.openTemplate(StudioTemplate.HYDRATION)
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_editor_hydration.png")
    }

    @Test
    fun mineScrolledAppearance() {
        val state = reset("coral", "light")
        state.tab = Tab.MINE
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        Thread.sleep(1200)
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("About & updates"))
        compose.waitForIdle()
        capture("app_mine_scrolled.png", settleMillis = 800)
    }

    @Test
    fun exploreDarkIris() {
        val state = reset("iris", "dark")
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_explore_dark.png")
    }

    @Test
    fun studioLight() {
        val state = reset("jade", "light")
        state.tab = Tab.STUDIO
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_studio_light.png")
    }

    @Test
    fun editorNote() {
        val state = reset("jade", "light")
        state.openTemplate(StudioTemplate.NOTE)
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_editor_note.png")
    }

    @Test
    fun editorWeatherAndCountdown() {
        val state = reset("ocean", "light")
        state.openTemplate(StudioTemplate.WEATHER)
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_editor_weather.png")
    }

    @Test
    fun mineWithWidgets() {
        val state = reset("coral", "light")
        val now = java.time.LocalDate.now()
        val note = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.DAILY_NOTE, ToneStyle.BLOOM).copy(
                title = "Sunday note",
                body = "Slow morning, clear head. Call home and take the long way back.",
            ),
        )
        WidgetStore.bind(context, 101, note.id)
        val weather = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.WEATHER_NOW, ToneStyle.TONAL).copy(
                cityName = "Pokhara", cityCountry = "NP", latitude = 28.2096, longitude = 83.9856,
                weather = simulatedWeather().copy(tempC = 19.0, highC = 22.0, lowC = 11.0, code = 1),
            ),
        )
        WidgetStore.bind(context, 102, weather.id)
        val countdown = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.COUNTDOWN, ToneStyle.VIVID).copy(title = "Exams done", targetDate = now.plusDays(42).toString()),
        )
        WidgetStore.bind(context, 103, countdown.id)
        WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.DAILY_QUOTE, ToneStyle.NIGHT).copy(body = "Begin again, as often as needed.", author = "Tonal", textStyle = "serif"),
        )
        WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.CLOCK_SPLIT, ToneStyle.TONAL),
        )
        WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.HYDRATION, ToneStyle.BLOOM).copy(goal = 10, count = 4, countDate = now.toString()),
        )
        state.reload()
        state.tab = Tab.MINE
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_mine_light.png")
    }

    @Test
    fun editorMineDark() {
        val state = reset("amber", "dark")
        state.tab = Tab.STUDIO
        compose.setContent { TonalAppRoot(state, null) {} }
        compose.waitForIdle()
        capture("app_studio_dark.png")
    }
}
