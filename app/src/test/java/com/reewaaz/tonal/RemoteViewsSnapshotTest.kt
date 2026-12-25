package com.reewaaz.tonal

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.reewaaz.tonal.core.fixedScheme
import com.reewaaz.tonal.data.BatteryState
import com.reewaaz.tonal.data.QuoteDeck
import com.reewaaz.tonal.data.ToneStyle
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetDefaults
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.data.simulatedWeather
import com.reewaaz.tonal.widget.PaintData
import com.reewaaz.tonal.widget.WidgetRenderer
import com.reewaaz.tonal.widget.WidgetUpdateManager
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime

/** Inflates real RemoteViews to verify clock overlays and button hit targets line up with the artwork. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class RemoteViewsSnapshotTest {
    private val outDir = File("build/snapshots").apply { mkdirs() }

    private fun save(bitmap: Bitmap, name: String) {
        FileOutputStream(File(outDir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun dumpViews(view: View, depth: Int = 0) {
        val pad = "  ".repeat(depth)
        val extra = when (view) {
            is TextClock -> " text='${view.text}' fmt12='${view.format12Hour}' fmt24='${view.format24Hour}' size=${view.textSize} color=${Integer.toHexString(view.currentTextColor)}"
            is TextView -> " text='${view.text}'"
            else -> ""
        }
        println("VIEW $pad${view.javaClass.simpleName} id=${view.id} vis=${view.visibility} bounds=${view.left},${view.top},${view.right},${view.bottom}$extra")
        if (view is ViewGroup) for (i in 0 until view.childCount) dumpViews(view.getChildAt(i), depth + 1)
    }

    private fun renderRemote(context: Context, config: WidgetConfig, widthDp: Float, heightDp: Float, density: Float = 3f): Bitmap {
        val bmp = WidgetRenderer.renderForWidget(context, config, widthDp, heightDp, density)
        val rv = WidgetUpdateManager.buildRemoteViews(context, 7, config, bmp, widthDp, heightDp)
        val w = (widthDp * density).toInt()
        val h = (heightDp * density).toInt()

        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(android.R.style.Theme_Material_Light_NoActionBar)
        val host = FrameLayout(activity)
        activity.setContentView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val view = rv.apply(activity, host)
        host.addView(view, FrameLayout.LayoutParams(w, h))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, w, h)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        dumpViews(view)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(out))
        return out
    }

    @Test
    fun renderRemoteClockLayouts() {
        val context: Context = ApplicationProvider.getApplicationContext()
        WidgetStore.setPaletteId(context, "jade")
        WidgetStore.setThemeMode(context, "light")
        for ((type, w, h) in listOf(Triple(WidgetType.CLOCK_DAYLIGHT, 300f, 140f), Triple(WidgetType.CLOCK_SPLIT, 140f, 140f))) {
            val config = WidgetDefaults.create(type, style = ToneStyle.TONAL, fromBuiltIn = true)
            save(renderRemote(context, config, w, h), "remote_${type.id}.png")
        }
        val daylight = WidgetDefaults.create(WidgetType.CLOCK_DAYLIGHT, style = ToneStyle.TONAL, fromBuiltIn = true)
        save(renderRemote(context, daylight, 250f, 110f), "remote_clock_daylight_compact.png")
    }

    @Test
    fun renderRemoteSurfaceLayouts() {
        val context: Context = ApplicationProvider.getApplicationContext()
        WidgetStore.setPaletteId(context, "jade")
        WidgetStore.setThemeMode(context, "light")
        val hydro = WidgetDefaults.create(WidgetType.HYDRATION, ToneStyle.BLOOM).copy(count = 5, countDate = java.time.LocalDate.now().toString())
        val weather = WidgetDefaults.create(WidgetType.WEATHER_NOW, ToneStyle.BLOOM).copy(weather = simulatedWeather())
        val split = WidgetDefaults.create(WidgetType.CLOCK_SPLIT, ToneStyle.NIGHT)
        save(renderRemote(context, hydro, 140f, 140f), "remote_hydration.png")
        save(renderRemote(context, weather, 300f, 140f), "remote_weather.png")
        save(renderRemote(context, split, 110f, 110f), "remote_split_compact.png")
        save(renderRemote(context, weather, 250f, 110f), "remote_weather_compact.png")
        save(renderRemote(context, hydro, 110f, 110f), "remote_hydration_compact.png")
    }
}
