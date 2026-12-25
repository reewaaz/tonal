package com.reewaaz.tonal

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tonal.core.PaletteOptions
import com.reewaaz.tonal.core.fixedScheme
import com.reewaaz.tonal.core.tonalColorScheme
import com.reewaaz.tonal.core.widgetPalette
import com.reewaaz.tonal.data.BatteryState
import com.reewaaz.tonal.data.QuoteDeck
import com.reewaaz.tonal.data.ToneStyle
import com.reewaaz.tonal.data.WeatherRepository
import com.reewaaz.tonal.data.WidgetDefaults
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.data.quoteForConfig
import com.reewaaz.tonal.data.simulatedWeather
import com.reewaaz.tonal.data.skyIcon
import com.reewaaz.tonal.data.weatherDescription
import com.reewaaz.tonal.update.UpdateChecker
import com.reewaaz.tonal.widget.PaintData
import com.reewaaz.tonal.widget.WidgetActionReceiver
import com.reewaaz.tonal.widget.WidgetRenderer
import com.reewaaz.tonal.widget.WidgetSpecs
import com.reewaaz.tonal.widget.WidgetUpdateManager
import com.reewaaz.tonal.widget.providers.DailyNoteProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class WidgetLogicTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun clean() {
        context.getSharedPreferences("tonal_store", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun awaitCondition(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (condition()) return
            Thread.sleep(25)
        }
        assertTrue("Condition not met within ${timeoutMs}ms", condition())
    }

    // ------------------------------------------------------------- updates

    @Test
    fun versionComparison() {
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0"))
        assertTrue(UpdateChecker.isNewer("v1.2.0", "1.1.9"))
        assertTrue(UpdateChecker.isNewer("2.0", "1.9.9"))
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("1.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.1"))
        assertEquals(BuildConfig.VERSION_NAME.substringBefore("-"), UpdateChecker.installedVersion())
    }

    // ----------------------------------------------------------- storage

    @Test
    fun configRoundTripKeepsEveryField() {
        val weather = simulatedWeather().copy(tempC = 18.5, code = 61, fetchedAt = 123456789L)
        val original = WidgetDefaults.create(WidgetType.WEATHER_NOW, ToneStyle.VIVID, fromBuiltIn = false).copy(
            cityName = "Pokhara", cityCountry = "NP", latitude = 28.2, longitude = 83.98,
            units = com.reewaaz.tonal.data.TempUnits.FAHRENHEIT, weather = weather,
        )
        val saved = WidgetStore.saveConfig(context, original)
        val loaded = WidgetStore.config(context, saved.id)
        assertNotNull(loaded)
        assertEquals(original.copy(updatedAt = saved.updatedAt, createdAt = saved.createdAt), loaded)
        assertNull(WidgetStore.config(context, "missing"))
    }

    @Test
    fun pendingPinBindsExactPresetThenAutoCreatesEphemeralDefaults() {
        val preset = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.DAILY_NOTE, ToneStyle.TONAL, fromBuiltIn = false)
                .copy(title = "My preset", body = "Preset body"),
        )
        WidgetStore.enqueuePendingPin(context, WidgetType.DAILY_NOTE, "token-1", preset.id)
        val pinned = WidgetStore.bindNewWidget(context, 500, WidgetType.DAILY_NOTE)
        assertEquals(preset.id, pinned.id)
        assertEquals(preset.id, WidgetStore.configForWidget(context, 500)?.id)

        // Next note widget added from the launcher has no pending pin → ephemeral default.
        val auto = WidgetStore.bindNewWidget(context, 501, WidgetType.DAILY_NOTE)
        assertNotEquals(preset.id, auto.id)
        assertTrue(auto.fromBuiltIn)
        assertFalse(auto.keepInLibrary)
        assertEquals("A little note", auto.title)

        // A newer pin request for the same type replaces an older queued one.
        val first = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.DAILY_NOTE, ToneStyle.NIGHT, fromBuiltIn = false).copy(title = "First choice"),
        )
        val second = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.DAILY_NOTE, ToneStyle.VIVID, fromBuiltIn = false).copy(title = "Second choice"),
        )
        WidgetStore.enqueuePendingPin(context, WidgetType.DAILY_NOTE, "old-token", first.id)
        WidgetStore.enqueuePendingPin(context, WidgetType.DAILY_NOTE, "new-token", second.id)
        val replaced = WidgetStore.bindNewWidget(context, 503, WidgetType.DAILY_NOTE)
        assertEquals(second.id, replaced.id)

        // A pending pin that is cancelled must not bind later.
        WidgetStore.enqueuePendingPin(context, WidgetType.COUNTDOWN, "token-2", preset.id)
        WidgetStore.cancelPendingPin(context, WidgetType.COUNTDOWN, "token-2", success = false)
        val autoCountdown = WidgetStore.bindNewWidget(context, 502, WidgetType.COUNTDOWN)
        assertEquals(WidgetType.COUNTDOWN, autoCountdown.type)
        assertFalse(autoCountdown.keepInLibrary)
        assertEquals(WidgetDefaults.nextNewYear().toString(), autoCountdown.targetDate)

        // Launchers don't always tell apps about a declined pin. Old entries expire after 2 minutes
        // instead of capturing a later launcher-added widget of the same type.
        val stale = org.json.JSONObject().put(
            WidgetType.CLOCK_SPLIT.id,
            org.json.JSONArray().put(
                org.json.JSONObject()
                    .put("token", "stale")
                    .put("configId", preset.id)
                    .put("createdAt", System.currentTimeMillis() - 10 * 60 * 1000L)
            ),
        )
        context.getSharedPreferences("tonal_store", Context.MODE_PRIVATE).edit()
            .putString("pending_pins", stale.toString()).commit()
        val autoSplit = WidgetStore.bindNewWidget(context, 504, WidgetType.CLOCK_SPLIT)
        assertEquals(WidgetType.CLOCK_SPLIT, autoSplit.type)
        assertNotEquals(preset.id, autoSplit.id)
    }

    @Test
    fun removingWidgetKeepsEditedConfigsButDropsAutoCreatedDefaults() {
        val note = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.DAILY_NOTE, ToneStyle.BLOOM, fromBuiltIn = false)
                .copy(title = "Keep me", body = "Saved from Studio"),
        )
        WidgetStore.bind(context, 601, note.id)
        DailyNoteProvider().onDeleted(context, intArrayOf(601))
        assertNull(WidgetStore.configForWidget(context, 601))
        assertNotNull("Edited/saved configs stay in the library", WidgetStore.config(context, note.id))

        val auto = WidgetStore.bindNewWidget(context, 602, WidgetType.DAILY_NOTE)
        DailyNoteProvider().onDeleted(context, intArrayOf(602))
        assertNull(WidgetStore.configForWidget(context, 602))
        assertNull("Auto-created default is cleaned up", WidgetStore.config(context, auto.id))
    }

    @Test
    fun libraryConfigCannotBeDeletedWhilePlacedAndCanBeDuplicated() {
        val config = WidgetStore.saveConfig(context, WidgetDefaults.create(WidgetType.HYDRATION, ToneStyle.BLOOM, fromBuiltIn = false))
        WidgetStore.bind(context, 700, config.id)
        assertFalse(WidgetStore.deleteConfig(context, config.id))
        val copy = WidgetStore.duplicateConfig(context, config.id)
        assertNotNull(copy)
        assertNotEquals(config.id, copy!!.id)
        assertTrue(copy.createdAt > 0)
        WidgetStore.unbind(context, 700)
        assertTrue(WidgetStore.deleteConfig(context, config.id))
    }

    // ----------------------------------------------------------- actions

    private fun sendWidgetAction(appWidgetId: Int, action: String) {
        com.reewaaz.tonal.widget.WidgetActionHandler.handle(context, appWidgetId, action)
    }

    @Test
    fun hydrationIncrementCapsAtGoalResetsAndRollsOverDaily() {
        val today = LocalDate.now()
        val config = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.HYDRATION, ToneStyle.BLOOM, fromBuiltIn = false)
                .copy(goal = 3, count = 0, countDate = today.toString()),
        )
        WidgetStore.bind(context, 801, config.id)
        sendWidgetAction(801, WidgetUpdateManager.ACTION_INCREMENT)
        awaitCondition { WidgetStore.config(context, config.id)?.count == 1 }
        sendWidgetAction(801, WidgetUpdateManager.ACTION_INCREMENT)
        sendWidgetAction(801, WidgetUpdateManager.ACTION_INCREMENT)
        sendWidgetAction(801, WidgetUpdateManager.ACTION_INCREMENT)
        awaitCondition { WidgetStore.config(context, config.id)?.count == 3 }

        sendWidgetAction(801, WidgetUpdateManager.ACTION_RESET)
        awaitCondition { WidgetStore.config(context, config.id)?.count == 0 }

        // Yesterday's count rolls over to a fresh day on the next tap.
        WidgetStore.updateConfig(context, config.id) {
            it.copy(count = 3, countDate = today.minusDays(1).toString())
        }
        sendWidgetAction(801, WidgetUpdateManager.ACTION_INCREMENT)
        awaitCondition {
            val c = WidgetStore.config(context, config.id)
            c?.count == 1 && c.countDate == today.toString()
        }
    }

    @Test
    fun quoteShuffleAlwaysPicksADifferentIndex() {
        val config = WidgetStore.saveConfig(
            context,
            WidgetDefaults.create(WidgetType.DAILY_QUOTE, ToneStyle.NIGHT, fromBuiltIn = false).copy(quoteIndex = 4),
        )
        WidgetStore.bind(context, 802, config.id)
        var previous = 4
        repeat(6) {
            sendWidgetAction(802, WidgetUpdateManager.ACTION_SHUFFLE)
            awaitCondition { WidgetStore.config(context, config.id)?.quoteIndex != previous }
            val next = WidgetStore.config(context, config.id)!!.quoteIndex
            assertNotEquals(previous, next)
            assertTrue(next in QuoteDeck.indices)
            previous = next
        }
    }

    // ------------------------------------------------------------ quotes

    @Test
    fun quoteDeckIsShortEnoughForTheTwoLineCard() {
        assertEquals(24, QuoteDeck.size)
        QuoteDeck.forEach {
            assertTrue("Quote too long (${it.text.length}): ${it.text}", it.text.length <= 100)
            assertTrue(it.author.isNotBlank())
        }
        val deckQuote = quoteForConfig(WidgetDefaults.create(WidgetType.DAILY_QUOTE), LocalDate.of(2026, 12, 25))
        assertTrue(deckQuote in QuoteDeck)
        val custom = WidgetDefaults.create(WidgetType.DAILY_QUOTE, fromBuiltIn = false).copy(body = "Stay curious.", author = "Me")
        assertEquals("Stay curious.", quoteForConfig(custom).text)
        assertEquals("Me", quoteForConfig(custom).author)
    }

    // ------------------------------------------------------------ weather

    @Test
    fun weatherCodesMapToDescriptionsAndGlyphs() {
        assertEquals("Clear sky", weatherDescription(0))
        assertEquals("Partly cloudy", weatherDescription(2))
        assertEquals("Thunderstorm", weatherDescription(95))
        assertEquals(com.reewaaz.tonal.data.SkyIcon.RAIN, skyIcon(63, true))
        assertEquals(com.reewaaz.tonal.data.SkyIcon.SNOW, skyIcon(75, true))
        assertEquals(com.reewaaz.tonal.data.SkyIcon.CLEAR, skyIcon(0, false))
        assertEquals(com.reewaaz.tonal.data.SkyIcon.PARTLY, skyIcon(2, true))
        assertEquals(68, com.reewaaz.tonal.data.convertTemp(20.0, com.reewaaz.tonal.data.TempUnits.FAHRENHEIT))
        assertEquals(20, com.reewaaz.tonal.data.convertTemp(20.0, com.reewaaz.tonal.data.TempUnits.CELSIUS))
    }

    @Test
    fun liveOpenMeteoEndpointsParse() = runBlocking {
        // Hits the real public API; skipped gracefully when the build machine is offline.
        val cities = runCatching { WeatherRepository.searchCities("Pokhara") }.getOrNull()
        if (cities != null) {
            assertTrue(cities.isNotEmpty())
            assertEquals("Pokhara", cities.first().name)
            assertEquals("NP", cities.first().countryCode)
        }
        val snapshot = runCatching { WeatherRepository.fetchWeather(27.7172, 85.3240, "Kathmandu") }.getOrNull()
        if (snapshot != null) {
            assertFalse(snapshot.tempC.isNaN())
            assertFalse(snapshot.highC.isNaN())
            assertFalse(snapshot.lowC.isNaN())
            assertTrue(snapshot.highC >= snapshot.lowC)
            assertEquals("Kathmandu", snapshot.cityLabel)
            assertTrue(snapshot.fetchedAt > 0)
        }
    }

    // ---------------------------------------------------------- rendering

    @Test
    fun everyWidgetAndToneRendersAtHomeAndCompactSizes() {
        val now = LocalDateTime.of(2026, 12, 25, 10, 30)
        val light = fixedScheme(0xFF3E7C59, dark = false)
        val dark = fixedScheme(0xFF3E7C59, dark = true)
        var count = 0
        for (type in WidgetType.entries) {
            val spec = WidgetSpecs.forType(type)
            assertNotNull(context.resources.getDrawable(spec.previewRes, context.theme))
            assertNotNull(context.resources.getXml(spec.providerInfoRes))
            for (style in ToneStyle.entries) {
                val config = WidgetDefaults.create(type, style = style, fromBuiltIn = true)
                    .copy(weather = simulatedWeather())
                val data = PaintData(
                    now = now, battery = BatteryState(72, true, false), weather = simulatedWeather(),
                    count = 5, quote = QuoteDeck[0], is24Hour = false, preview = true,
                )
                for (scheme in listOf(light, dark)) {
                    val preview = WidgetRenderer.renderPreview(context, config, scheme, data, scale = 2.0f)
                    assertEquals((type.previewWidthDp * 2), preview.width)
                    assertEquals((type.previewHeightDp * 2), preview.height)
                    count++
                }
                // Compact real-world widget sizes + a resized variant.
                val sizes = when (type.form) {
                    com.reewaaz.tonal.data.WidgetForm.SQUARE -> listOf(110f to 110f, 180f to 180f)
                    com.reewaaz.tonal.data.WidgetForm.WIDE -> listOf(250f to 110f, 320f to 140f)
                    com.reewaaz.tonal.data.WidgetForm.TALL -> listOf(250f to 180f, 300f to 214f)
                }
                for ((w, h) in sizes) {
                    val bmp = WidgetRenderer.renderForWidget(context, config, w, h, density = 3f)
                    assertTrue(bmp.width > 0 && bmp.height > 0)
                    assertTrue("Bitmap too large for Binder: ${bmp.width}x${bmp.height}", bmp.width * bmp.height <= WidgetRenderer.MAX_WIDGET_PIXELS + 20_000)
                    bmp.recycle()
                }
            }
        }
        assertEquals(WidgetType.entries.size * ToneStyle.entries.size * 2, count)
    }

    @Test
    fun countdownHandlesFutureTodayAndPast() {
        val scheme = fixedScheme(0xFFD35F4A, dark = false)
        for (offset in listOf(0L, 7L, -3L)) {
            val date = LocalDate.of(2026, 12, 25).plusDays(offset)
            val config = WidgetDefaults.create(WidgetType.COUNTDOWN, ToneStyle.VIVID, fromBuiltIn = false)
                .copy(title = "The big day", targetDate = date.toString())
            val data = PaintData(now = LocalDateTime.of(2026, 12, 25, 9, 0), preview = true)
            val bmp = WidgetRenderer.renderPreview(context, config, scheme, data, 2.0f)
            assertTrue(bmp.width > 0)
            val missingDate = config.copy(targetDate = "not-a-date")
            assertTrue(WidgetRenderer.renderPreview(context, missingDate, scheme, data, 2.0f).width > 0)
        }
    }

    @Test
    fun allFixedPalettesProduceContrastingWidgetRoles() {
        val options = PaletteOptions.filter { it.id != "wallpaper" }
        assertTrue(options.size >= 6)
        for (option in options) {
            for (dark in listOf(false, true)) {
                val scheme = tonalColorScheme(context, option.id, dark)
                // Fixed seeds never use the platform dynamic scheme.
                val expected = fixedScheme(option.seed, dark)
                assertEquals(expected.primary, scheme.primary)
                for (style in ToneStyle.entries) {
                    val palette = widgetPalette(scheme, style)
                    assertNotEquals("bg and fg must differ", palette.bg, palette.onBg)
                    assertNotEquals("block and onBlock must differ", palette.block, palette.onBlock)
                    assertNotEquals("pill and onPill must differ", palette.pill, palette.onPill)
                }
            }
        }
    }
}
