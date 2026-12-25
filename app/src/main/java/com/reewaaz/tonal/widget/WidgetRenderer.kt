package com.reewaaz.tonal.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.material3.ColorScheme
import com.reewaaz.tonal.core.tonalColorScheme
import com.reewaaz.tonal.core.widgetPalette
import com.reewaaz.tonal.data.BatteryState
import com.reewaaz.tonal.data.Quote
import com.reewaaz.tonal.data.WeatherSnapshot
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.readBattery
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Single source of truth for widget pixels. The same painters render:
 *  - in-app catalog and Studio previews,
 *  - the bitmap shown by home-screen widgets (clock digits excepted: those are native TextClocks),
 *  - launcher preview PNGs checked into res/drawable-nodpi.
 */
object WidgetRenderer {
    /** Raw ARGB bitmaps travel through Binder to the launcher; stay comfortably below 1 MB. */
    const val MAX_WIDGET_PIXELS = 200_000

    fun isNight(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun homeScheme(context: Context): ColorScheme {
        val palette = WidgetStore.paletteId(context)
        return tonalColorScheme(context, palette, isNight(context))
    }

    fun homePaintData(context: Context, config: WidgetConfig, now: java.time.LocalDateTime = java.time.LocalDateTime.now()): PaintData {
        val today = now.toLocalDate().toString()
        val count = if (config.countDate == today) config.count else 0
        return PaintData(
            now = now,
            battery = readBattery(context),
            weather = config.weather,
            count = count,
            quote = null,
            is24Hour = com.reewaaz.tonal.data.is24Hour(context),
            preview = false,
        )
    }

    fun renderInternal(
        context: Context,
        config: WidgetConfig,
        scheme: ColorScheme,
        data: PaintData,
        widthDp: Float,
        heightDp: Float,
        pixelScale: Float,
        withClockText: Boolean,
    ): Bitmap {
        val pxW = ceil(widthDp * pixelScale).toInt().coerceAtLeast(1)
        val pxH = ceil(heightDp * pixelScale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(pxW / widthDp, pxH / heightDp)
        val art = Art(context, canvas, widgetPalette(scheme, config.style))
        paintWidget(art, config.type, widthDp, heightDp, config, data, withClockText)
        return bitmap
    }

    fun renderPreview(
        context: Context,
        config: WidgetConfig,
        scheme: ColorScheme,
        data: PaintData = previewPaintData(config),
        scale: Float = 2.5f,
    ): Bitmap = renderInternal(
        context = context,
        config = config,
        scheme = scheme,
        data = data,
        widthDp = config.type.previewWidthDp.toFloat(),
        heightDp = config.type.previewHeightDp.toFloat(),
        pixelScale = scale,
        withClockText = true,
    )

    fun previewData(
        config: WidgetConfig,
        now: java.time.LocalDateTime = java.time.LocalDateTime.now(),
        countOverride: Int? = null,
        quoteOverride: Quote? = null,
        weatherOverride: WeatherSnapshot? = null,
        batteryOverride: BatteryState? = null,
    ): PaintData = previewPaintData(config, now, countOverride, quoteOverride, weatherOverride, batteryOverride)

    /** Renders the bitmap used by a home-screen widget. Clock digits are drawn by native TextClocks. */
    fun renderForWidget(
        context: Context,
        config: WidgetConfig,
        widthDp: Float,
        heightDp: Float,
        density: Float,
    ): Bitmap {
        val pixels = widthDp * heightDp
        val cappedScale = sqrt(MAX_WIDGET_PIXELS / pixels.coerceAtLeast(1f))
        val scale = min(density, cappedScale).coerceAtLeast(1.0f)
        val scheme = homeScheme(context)
        val data = homePaintData(context, config)
        return renderInternal(
            context = context,
            config = config,
            scheme = scheme,
            data = data,
            widthDp = widthDp,
            heightDp = heightDp,
            pixelScale = scale,
            withClockText = false,
        )
    }
}
