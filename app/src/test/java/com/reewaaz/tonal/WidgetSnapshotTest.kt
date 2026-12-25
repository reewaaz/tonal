package com.reewaaz.tonal

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tonal.core.fixedScheme
import com.reewaaz.tonal.data.BatteryState
import com.reewaaz.tonal.data.QuoteDeck
import com.reewaaz.tonal.data.WidgetDefaults
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.data.simulatedWeather
import com.reewaaz.tonal.widget.PaintData
import com.reewaaz.tonal.widget.WidgetRenderer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime

/** Renders the real widget painters with Robolectric's native Skia backend for visual review. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetSnapshotTest {
    private val outDir = File("build/snapshots").apply { mkdirs() }

    private fun sampleData(type: WidgetType): PaintData {
        val now = LocalDateTime.of(2026, 12, 25, 10, 30)
        return PaintData(
            now = now,
            battery = BatteryState(percent = 72, charging = true, full = false),
            weather = simulatedWeather(),
            count = if (type == WidgetType.HYDRATION) 5 else 0,
            quote = QuoteDeck[0],
            is24Hour = false,
            preview = true,
        )
    }

    private fun save(bitmap: Bitmap, name: String) {
        FileOutputStream(File(outDir, name)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun renderAllWidgetsJadeLightAndDark() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val light = fixedScheme(0xFF3E7C59, dark = false)
        val dark = fixedScheme(0xFF3E7C59, dark = true)
        for (type in WidgetType.entries) {
            val config = WidgetDefaults.create(type, style = type.defaultStyle, fromBuiltIn = true)
            val data = sampleData(type)
            save(WidgetRenderer.renderPreview(context, config, light, data, 3.0f), "widget_${type.id}_light.png")
            save(WidgetRenderer.renderPreview(context, config, dark, data, 3.0f), "widget_${type.id}_dark.png")
        }
    }

    @Test
    fun renderAllToneStyles() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val scheme = fixedScheme(0xFFD35F4A, dark = false)
        for (type in WidgetType.entries) {
            for (style in com.reewaaz.tonal.data.ToneStyle.entries) {
                val config = WidgetDefaults.create(type, style = style, fromBuiltIn = true)
                val data = sampleData(type)
                save(
                    WidgetRenderer.renderPreview(context, config, scheme, data, 2.0f),
                    "tone_${type.id}_${style.name.lowercase()}.png",
                )
            }
        }
    }
}
