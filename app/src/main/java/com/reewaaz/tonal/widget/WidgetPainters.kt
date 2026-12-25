package com.reewaaz.tonal.widget

import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.reewaaz.tonal.core.M3Shapes
import com.reewaaz.tonal.data.BatteryState
import com.reewaaz.tonal.data.Quote
import com.reewaaz.tonal.data.WeatherSnapshot
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.data.convertTemp
import com.reewaaz.tonal.data.convertWind
import com.reewaaz.tonal.data.quoteForConfig
import com.reewaaz.tonal.data.simulatedWeather
import com.reewaaz.tonal.data.skyIcon
import com.reewaaz.tonal.data.weatherDescription
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/** Data a painter needs. Home-screen renders fill this from system state; previews use friendly samples. */
data class PaintData(
    val now: LocalDateTime = LocalDateTime.now(),
    val battery: BatteryState = BatteryState(percent = 72, charging = true, full = false),
    val weather: WeatherSnapshot? = null,
    val count: Int = 0,
    val quote: Quote? = null,
    val is24Hour: Boolean = true,
    val preview: Boolean = true,
)

internal fun WideScope(canvas: Canvas, width: Float, height: Float, block: () -> Unit): Float {
    val scale = min(width / 300f, height / 140f)
    canvas.save()
    canvas.translate((width - 300f * scale) / 2f, (height - 140f * scale) / 2f)
    canvas.scale(scale, scale)
    block()
    canvas.restore()
    return scale
}

internal fun TallScope(canvas: Canvas, width: Float, height: Float, block: () -> Unit): Float {
    val scale = min(width / 300f, height / 214f)
    canvas.save()
    canvas.translate((width - 300f * scale) / 2f, (height - 214f * scale) / 2f)
    canvas.scale(scale, scale)
    block()
    canvas.restore()
    return scale
}

internal fun SquareScope(canvas: Canvas, width: Float, height: Float, block: () -> Unit): Float {
    val scale = min(width, height) / 140f
    canvas.save()
    canvas.translate((width - 140f * scale) / 2f, (height - 140f * scale) / 2f)
    canvas.scale(scale, scale)
    block()
    canvas.restore()
    return scale
}

internal fun Art.card(width: Float, height: Float) {
    val radius = min(28f, min(width, height) * 0.2f)
    roundRect(0f, 0f, width, height, radius, palette.bg)
}

internal fun Art.alpha(color: Color, value: Float): Color = color.copy(alpha = value)

// ---------------------------------------------------------------------------
// Clock widgets
// ---------------------------------------------------------------------------

/** Background + date for the live 4x2 clock. The time itself is a native TextClock overlay in RemoteViews. */
internal fun paintDaylightClock(
    art: Art,
    width: Float, height: Float,
    config: WidgetConfig,
    data: PaintData,
    withClockText: Boolean,
) {
    art.card(width, height)
    val now = data.now
    val locale = Locale.getDefault()
    WideScope(art.canvas, width, height) {
        // Two layered M3 Expressive shapes hold the date on the right.
        art.shape(M3Shapes.Cookie12Sided, 252f, 72f, 43f, art.palette.pill)
        art.shape(M3Shapes.Cookie9Sided, 252f, 71f, 35f, art.palette.block)
        art.text(
            now.dayOfMonth.toString(), 252f, 79f, 34f, art.palette.onBlock,
            weight = 800, align = Paint.Align.CENTER, letterSpacing = -0.02f,
        )
        art.text(
            now.month.name.take(3), 252f, 94.5f, 9.5f, art.palette.onBlock,
            weight = 800, align = Paint.Align.CENTER, letterSpacing = 0.14f,
        )

        // Weekday pill, top-left.
        val weekday = now.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH).uppercase(Locale.ENGLISH)
        val pillPaint = art.paintFor(10.5f, art.palette.onPill, 800, Face.SANS, letterSpacing = 0.12f)
        val pillW = pillPaint.measureText(weekday) + 25f
        art.roundRect(20f, 17f, 20f + pillW, 43f, 13f, art.palette.pill)
        art.text(weekday, 20f + pillW / 2f, 33.2f, 10.5f, art.palette.onPill, 800, letterSpacing = 0.12f, align = Paint.Align.CENTER, paint = pillPaint)

        if (withClockText) {
            val timeText = if (data.is24Hour) now.format(DateTimeFormatter.ofPattern("HH:mm"))
            else now.format(DateTimeFormatter.ofPattern("h:mm"))
            art.text(
                timeText, 18f, 40f + 0.95f * 70f, 70f, art.palette.onBg,
                weight = 800, letterSpacing = -0.04f,
            )
        }

        val dateLine = "${now.dayOfMonth} ${now.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)} ${now.year}"
        art.text(dateLine, 21f, 122.5f, 11f, art.palette.onBgMuted, weight = 600)
    }
}

internal fun paintSplitClock(
    art: Art,
    width: Float, height: Float,
    config: WidgetConfig,
    data: PaintData,
    withClockText: Boolean,
) {
    art.card(width, height)
    val now = data.now
    SquareScope(art.canvas, width, height) {
        val weekday = now.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH)
        art.text(weekday, 15f, 21f, 9.5f, art.palette.onBgMuted, weight = 800, letterSpacing = 0.12f)

        // Right-hand date bloom.
        art.shape(M3Shapes.Cookie12Sided, 103f, 82f, 37f, art.palette.pill)
        art.shape(M3Shapes.Cookie9Sided, 103f, 82f, 29f, art.palette.block)
        art.text(
            now.dayOfMonth.toString(), 103f, 86.5f, 26f, art.palette.onBlock,
            weight = 800, align = Paint.Align.CENTER, letterSpacing = -0.02f,
        )
        art.text(
            now.month.name.take(3), 103f, 98.5f, 8f, art.palette.onBlock,
            weight = 800, align = Paint.Align.CENTER, letterSpacing = 0.12f,
        )

        // AM / PM or 24H pill above the bloom.
        val period = if (data.is24Hour) "24H" else if (now.hour < 12) "AM" else "PM"
        art.roundRect(88f, 14f, 126f, 36f, 11f, art.palette.pill)
        art.text(period, 107f, 29.2f, 9.5f, art.palette.onPill, 800, align = Paint.Align.CENTER, letterSpacing = 0.06f)

        if (withClockText) {
            val hours = if (data.is24Hour) now.format(DateTimeFormatter.ofPattern("HH"))
            else now.format(DateTimeFormatter.ofPattern("hh"))
            val minutes = now.format(DateTimeFormatter.ofPattern("mm"))
            // Native overlay uses includeFontPadding=false with these exact top margins.
            val common = 0.95f * 44f
            art.text(hours, 15f, 27f + common, 44f, art.palette.onBg, weight = 800, letterSpacing = -0.03f)
            art.text(minutes, 15f, 61f + common, 44f, art.palette.onBg, weight = 800, letterSpacing = -0.03f)
        }

        val bottom = "${now.dayOfMonth} ${now.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)}"
        art.text(bottom, 15f, 128.5f, 10f, art.palette.onBgMuted, weight = 600, maxWidth = 82f)
    }
}

// ---------------------------------------------------------------------------
// Battery
// ---------------------------------------------------------------------------

internal fun paintBattery(art: Art, width: Float, height: Float, config: WidgetConfig, data: PaintData) {
    art.card(width, height)
    val pct = data.battery.percent.coerceIn(0, 100)
    SquareScope(art.canvas, width, height) {
        art.text("BATTERY", 15f, 21.5f, 8.5f, art.palette.onBgMuted, weight = 800, letterSpacing = 0.12f)

        // Charging bloom at the top-right.
        art.shape(M3Shapes.Cookie9Sided, 117f, 24f, 13.5f, art.palette.block)
        val bloomGlyph = when {
            data.battery.full -> Glyph.CHECK
            data.battery.charging -> Glyph.BOLT
            else -> Glyph.DROP
        }
        art.glyph(bloomGlyph, 117f, 24f, 12f, art.palette.onBlock)

        // Progress ring.
        val cx = 70f
        val cy = 64f
        val radius = 34.5f
        art.ring(cx, cy, radius, 10.5f, art.palette.track, -90f, 360f)
        if (pct > 0) {
            art.ring(cx, cy, radius, 10.5f, art.palette.tint, -90f, 360f * pct / 100f)
        }

        // Big percentage in the middle.
        val numSize = if (pct >= 100) 27f else 35f
        val num = pct.toString()
        val numW = art.measure(num, numSize, 800, letterSpacing = -0.03f)
        val pctW = art.measure("%", 14f, 800)
        val total = numW + 1.5f + pctW
        val x0 = cx - total / 2f
        val baseline = cy + 0.71f * numSize / 2f - 1f
        art.text(num, x0, baseline, numSize, art.palette.onBg, weight = 800, letterSpacing = -0.03f)
        art.text("%", x0 + numW + 1.5f, baseline, 14f, art.palette.onBgMuted, weight = 800)

        // Status pill at the bottom.
        val status = when {
            data.battery.full -> "Full"
            data.battery.charging -> "Charging"
            else -> "On battery"
        }
        val sp = art.paintFor(9.5f, art.palette.onPill, 800, Face.SANS, Paint.Align.CENTER, letterSpacing = 0.02f)
        val pillW = sp.measureText(status) + 24f
        art.roundRect(cx - pillW / 2f, 110f, cx + pillW / 2f, 130f, 10f, art.palette.pill)
        art.text(status, cx, 123.7f, 9.5f, art.palette.onPill, 800, align = Paint.Align.CENTER, paint = sp)
    }
}

// ---------------------------------------------------------------------------
// Hydration
// ---------------------------------------------------------------------------

internal fun paintHydration(art: Art, width: Float, height: Float, config: WidgetConfig, data: PaintData) {
    art.card(width, height)
    val goal = config.goal.coerceIn(1, 16)
    val count = data.count.coerceIn(0, goal)
    SquareScope(art.canvas, width, height) {
        // Soft decorative bloom behind the numbers.
        art.shape(M3Shapes.Cookie9Sided, 108f, 92f, 31f, art.palette.inner)

        // Drop badge, top-left.
        art.shape(M3Shapes.Cookie9Sided, 27f, 27f, 14f, art.palette.block)
        art.glyph(Glyph.DROP, 27f, 27.4f, 14f, art.palette.onBlock)

        // Big count + /goal.
        var numSize = 60f
        var suffixSize = 24f
        fun widths(): Pair<Float, Float> {
            val nw = art.measure(count.toString(), numSize, 800, letterSpacing = -0.04f)
            val sw = art.measure("/$goal", suffixSize, 800, letterSpacing = -0.02f)
            return Pair(nw, sw)
        }
        var (nw, sw) = widths()
        while (nw + sw + 4f > 108f && numSize > 34f) {
            numSize -= 2f
            suffixSize = maxOf(15f, numSize * 0.4f)
            val w = widths(); nw = w.first; sw = w.second
        }
        val baseline = 94f
        art.text(count.toString(), 16f, baseline, numSize, art.palette.onBg, weight = 800, letterSpacing = -0.04f)
        art.text("/$goal", 16f + nw + 4f, baseline, suffixSize, art.palette.onBgMuted, weight = 800, letterSpacing = -0.02f)

        val label = if (count >= goal) "Goal complete!" else "Tap to add a glass"
        art.text(label, 17f, 113f, 11f, art.palette.onBgMuted, weight = 600, maxWidth = 108f)

        // Marker row: one pill per glass.
        val available = 108f
        val gap = if (goal <= 8) 4f else 3f
        val markerW = min(14f, (available - gap * (goal - 1)) / goal)
        var x = 16f
        for (i in 0 until goal) {
            val color = if (i < count) art.palette.tint else art.palette.track
            art.roundRect(x, 121f, x + markerW, 128.5f, 3.75f, color)
            x += markerW + gap
        }
    }
    // The reset chip lives in the top-right corner; the visual is drawn in actual widget coordinates.
    art.actionButton(secondaryActionRect(width, height), Glyph.RESET)
}

// ---------------------------------------------------------------------------
// Countdown
// ---------------------------------------------------------------------------

internal fun paintCountdown(art: Art, width: Float, height: Float, config: WidgetConfig, data: PaintData) {
    art.card(width, height)
    val target = runCatching { LocalDate.parse(config.targetDate) }.getOrNull()
    val today = data.now.toLocalDate()
    val diff = target?.let { java.time.temporal.ChronoUnit.DAYS.between(today, it).toInt() }

    SquareScope(art.canvas, width, height) {
        art.text("COUNTDOWN", 16f, 23f, 8.5f, art.palette.onBgMuted, weight = 800, letterSpacing = 0.13f)
        art.shape(M3Shapes.Cookie9Sided, 115f, 27f, 16f, art.palette.block)
        art.glyph(Glyph.FLAG, 115f, 27f, 15.5f, art.palette.onBlock)

        val title = config.title.ifBlank { "Countdown" }
        val dateLine = if (target == null) "Pick a date" else {
            "${target.dayOfMonth} ${target.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)} ${target.year}"
        }

        if (diff == null) {
            art.text("—", 16f, 86f, 54f, art.palette.onBgMuted, weight = 800)
        } else if (diff == 0) {
            art.text("TODAY", 16f, 85f, 36f, art.palette.tint, weight = 800, letterSpacing = -0.02f)
        } else {
            val past = diff < 0
            val days = abs(diff)
            val unit = when {
                past && days == 1 -> "DAY AGO"
                past -> "DAYS AGO"
                days == 1 -> "DAY"
                else -> "DAYS"
            }
            val numberMax = if (past) 64f else 76f
            val numSize = art.fitSize(days.toString(), numberMax, 62f, 30f, weight = 800, letterSpacing = -0.04f)
            val numWidth = art.measure(days.toString(), numSize, 800, letterSpacing = -0.04f)
            val numberColor = if (past) art.palette.onBgMuted else art.palette.onBg
            art.text(days.toString(), 16f, 88f, numSize, numberColor, weight = 800, letterSpacing = -0.04f)
            val unitSize = if (past) 9f else 10.5f
            art.text(
                unit, 16f + numWidth + 5f, 85f, unitSize,
                if (past) art.palette.tint else art.palette.onBgMuted,
                weight = 800, letterSpacing = 0.08f, maxWidth = 140f - (16f + numWidth + 5f) - 8f,
            )
        }

        art.text(title, 16f, 109f, 15f, art.palette.onBg, weight = 700, maxWidth = 108f, letterSpacing = -0.01f)
        art.text(dateLine, 16f, 125f, 10f, art.palette.onBgMuted, weight = 600, maxWidth = 108f)
    }
}

// ---------------------------------------------------------------------------
// Weather
// ---------------------------------------------------------------------------

internal fun paintWeather(art: Art, width: Float, height: Float, config: WidgetConfig, data: PaintData) {
    art.card(width, height)
    val weather = data.weather ?: config.weather
    val units = config.units
    val city = config.cityName.ifBlank { "Kathmandu" }
    WideScope(art.canvas, width, height) {
        // City pill.
        val cp = art.paintFor(10.5f, art.palette.onPill, 800, Face.SANS, letterSpacing = 0.02f)
        val cityText = if (config.cityCountry.isNotBlank()) "$city · ${config.cityCountry}" else city
        val shownCity = android.text.TextUtils.ellipsize(cityText, cp, 126f, android.text.TextUtils.TruncateAt.END).toString()
        val pillW = cp.measureText(shownCity) + 25f
        art.roundRect(20f, 16f, 20f + pillW, 42f, 13f, art.palette.pill)
        art.text(shownCity, 32.5f, 32.3f, 10.5f, art.palette.onPill, weight = 800, paint = cp)

        // Right-side weather bloom (sits below the edit button).
        art.shape(M3Shapes.Cookie12Sided, 238f, 89f, 35f, art.palette.pill)
        art.shape(M3Shapes.Cookie9Sided, 238f, 88f, 28f, art.palette.block)

        if (weather == null) {
            art.glyph(Glyph.CLOUD, 238f, 88f, 31f, art.palette.onBlock)
            art.text("--°", 18f, 101f, 64f, art.palette.onBgMuted, weight = 800, letterSpacing = -0.04f)
            val msg = if (data.preview) "Tap to refresh the sky" else "Tap to refresh weather"
            art.text(msg, 20f, 123.5f, 10.5f, art.palette.onBgMuted, weight = 600, maxWidth = 180f)
        } else {
            val temp = convertTemp(weather.tempC, units)
            val tempText = "$temp°"
            val size = art.fitSize(tempText, 155f, 66f, 42f, weight = 800, letterSpacing = -0.04f)
            art.text(tempText, 18f, 101f, size, art.palette.onBg, weight = 800, letterSpacing = -0.04f)

            val desc = weatherDescription(weather.code)
            val hi = convertTemp(weather.highC, units)
            val lo = convertTemp(weather.lowC, units)
            val detail = if (weather.highC.isNaN() || weather.lowC.isNaN()) desc else "$desc · H $hi°  L $lo°"
            art.text(detail, 20f, 123.5f, 10.5f, art.palette.onBgMuted, weight = 600, maxWidth = 176f)

            val icon = skyIcon(weather.code, weather.isDay)
            val glyph = when (icon) {
                com.reewaaz.tonal.data.SkyIcon.CLEAR -> if (weather.isDay) Glyph.SUN else Glyph.MOON
                com.reewaaz.tonal.data.SkyIcon.PARTLY -> Glyph.PARTLY
                com.reewaaz.tonal.data.SkyIcon.CLOUDY -> Glyph.CLOUD
                com.reewaaz.tonal.data.SkyIcon.FOG -> Glyph.FOG
                com.reewaaz.tonal.data.SkyIcon.DRIZZLE -> Glyph.DRIZZLE
                com.reewaaz.tonal.data.SkyIcon.RAIN -> Glyph.RAIN
                com.reewaaz.tonal.data.SkyIcon.SNOW -> Glyph.SNOW
                com.reewaaz.tonal.data.SkyIcon.STORM -> Glyph.STORM
            }
            art.glyph(glyph, 238f, 88f, 35f, art.palette.onBlock)
        }
    }
    art.actionButton(secondaryActionRect(width, height), Glyph.EDIT)
}

// ---------------------------------------------------------------------------
// Daily quote
// ---------------------------------------------------------------------------

internal fun paintQuote(art: Art, width: Float, height: Float, config: WidgetConfig, data: PaintData) {
    art.card(width, height)
    val quote = data.quote ?: quoteForConfig(config, data.now.toLocalDate())
    val sans = config.textStyle == "sans"
    val quoteFace = if (sans) Face.SANS else Face.SERIF
    val quoteWeight = if (sans) 600 else 500
    val lineMultiplier = if (sans) 0.92f else 0.98f
    WideScope(art.canvas, width, height) {
        // Oversized opening quotation mark in the accent colour.
        art.text("“", 15f, 89f, 92f, art.palette.tint, weight = 800, face = Face.SERIF)

        val text = quote.text.ifBlank { "A pocket-sized lift." }
        val textX = 62f
        val textW = 300f - textX - 19f
        val top = 55f
        val maxHeight = 59f
        // Pick the largest size that fits in two lines; measure with a third line allowed so we
        // can tell when a quote would otherwise be clipped.
        var chosenSize = if (sans) 13.5f else 15f
        val sizes = if (sans) {
            floatArrayOf(18f, 17f, 16f, 15f, 14.5f, 14f, 13.5f)
        } else {
            floatArrayOf(22f, 21f, 20f, 19f, 18f, 17f, 16f, 15f)
        }
        for (size in sizes) {
            val h = art.heightFor(text, textW, size, weight = quoteWeight, face = quoteFace, maxLines = 3, lineSpacingMultiplier = lineMultiplier)
            if (h <= maxHeight + 0.5f) {
                chosenSize = size
                break
            }
        }
        art.paragraph(
            text, textX, top + if (sans) 1f else 0f, textW, chosenSize, art.palette.onBg,
            weight = quoteWeight, face = quoteFace, maxLines = 2, lineSpacingMultiplier = lineMultiplier,
        )

        val author = quote.author.trim().ifBlank { if (config.body.isNotBlank()) "You" else "Tonal" }
        art.text("— $author", 64f, 128f, 10.5f, art.palette.tint, weight = 700, letterSpacing = 0.02f, maxWidth = 210f)
    }
    art.actionButton(secondaryActionRect(width, height), Glyph.EDIT)
}

// ---------------------------------------------------------------------------
// Daily note
// ---------------------------------------------------------------------------

internal fun paintNote(art: Art, width: Float, height: Float, config: WidgetConfig, data: PaintData) {
    art.card(width, height)
    val script = config.textStyle != "clean"
    val title = config.title.ifBlank { "A little note" }
    val body = config.body.ifBlank { if (data.preview) "Tap to write a thought, a reminder, or a tiny win worth keeping." else "Tap to add a note." }

    WideScope(art.canvas, width, height) {
        // Small "+ NOTE" pill, top-left.
        val label = "NOTE"
        val lp = art.paintFor(9.5f, art.palette.onPill, 800, Face.SANS, letterSpacing = 0.12f)
        val pillW = lp.measureText(label) + 33f
        art.roundRect(20f, 16f, 20f + pillW, 40f, 12f, art.palette.pill)
        art.glyph(Glyph.STAR, 31.5f, 28f, 9.5f, art.palette.onPill)
        art.text(label, 39f, 31.4f, 9.5f, art.palette.onPill, weight = 800, letterSpacing = 0.12f, paint = lp)

        // Title.
        val titleSize = art.fitSize(title, 212f, 22f, 16f, weight = 800, letterSpacing = -0.02f)
        art.text(title, 22f, 62f, titleSize, art.palette.onBg, weight = 800, letterSpacing = -0.02f, maxWidth = 214f)

        // Body.
        val top = 68f
        val bodyWidth = 300f - 22f - 20f
        val maxHeight = 140f - top - 10f
        if (script) {
            var chosen = 17f
            for (size in floatArrayOf(23f, 22f, 21f, 20f, 19f, 18f, 17f)) {
                val h = art.heightFor(body, bodyWidth, size, weight = 700, face = Face.SCRIPT, maxLines = 3, lineSpacingMultiplier = 0.80f)
                chosen = size
                if (h <= maxHeight + 0.5f) break
            }
            val h = art.heightFor(body, bodyWidth, chosen, weight = 700, face = Face.SCRIPT, maxLines = 3, lineSpacingMultiplier = 0.80f)
            if (h > maxHeight + 0.5f) chosen = 16f
            art.paragraph(
                body, 22f, top, bodyWidth, chosen, art.palette.onBg, weight = 700, face = Face.SCRIPT,
                maxLines = 3, lineSpacingMultiplier = 0.80f,
            )
        } else {
            var chosen = 14f
            for (size in floatArrayOf(16.5f, 16f, 15.5f, 15f, 14.5f, 14f)) {
                val h = art.heightFor(body, bodyWidth, size, weight = 500, face = Face.SANS, maxLines = 3, lineSpacingMultiplier = 0.95f)
                chosen = size
                if (h <= maxHeight + 0.5f) break
            }
            art.paragraph(
                body, 22f, top + 1f, bodyWidth, chosen, art.palette.onBg, weight = 500, face = Face.SANS,
                maxLines = 3, lineSpacingMultiplier = 0.95f,
            )
        }
    }
    art.actionButton(secondaryActionRect(width, height), Glyph.EDIT)
}

// ---------------------------------------------------------------------------
// Month grid
// ---------------------------------------------------------------------------

internal fun paintMonthGrid(art: Art, width: Float, height: Float, config: WidgetConfig, data: PaintData) {
    art.card(width, height)
    val today = data.now.toLocalDate()
    val locale = Locale.getDefault()
    val yearMonth = YearMonth.from(today)
    val firstDay = yearMonth.atDay(1)
    val daysInMonth = yearMonth.lengthOfMonth()
    val weekFields = WeekFields.of(locale)
    val firstDayOfWeek: DayOfWeek = weekFields.firstDayOfWeek
    val offset = Math.floorMod(firstDay.dayOfWeek.value - firstDayOfWeek.value, 7)
    val rows = ((offset + daysInMonth + 6) / 7)

    TallScope(art.canvas, width, height) {
        // Month name.
        val monthName = today.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
        val monthSize = art.fitSize(monthName, 196f, 28f, 22f, weight = 800, letterSpacing = -0.03f)
        art.text(monthName, 20f, 48f, monthSize, art.palette.onBg, weight = 800, letterSpacing = -0.03f)

        // Year pill.
        val year = today.year.toString()
        val yp = art.paintFor(10.5f, art.palette.onPill, 800, Face.SANS, Paint.Align.CENTER, letterSpacing = 0.04f)
        val yearW = yp.measureText(year) + 24f
        art.roundRect(300f - 20f - yearW, 24f, 280f, 48f, 12f, art.palette.pill)
        art.text(year, 280f - yearW / 2f, 40.2f, 10.5f, art.palette.onPill, 800, align = Paint.Align.CENTER, paint = yp)

        val padX = 16f
        val gridW = 300f - padX * 2f
        val colW = gridW / 7f
        fun colCenter(index: Int) = padX + colW * (index + 0.5f)

        // Weekday letters.
        for (i in 0 until 7) {
            val dow = firstDayOfWeek.plus(i.toLong())
            val letter = dow.getDisplayName(java.time.format.TextStyle.NARROW, locale).uppercase(locale)
            art.text(letter, colCenter(i), 75f, 9.5f, art.palette.onBgMuted, weight = 800, align = Paint.Align.CENTER, letterSpacing = 0.04f)
        }

        // Grid.
        val gridTop = 86f
        val gridBottom = 214f - 15f
        val cellH = min(23.5f, (gridBottom - gridTop) / rows)
        val totalH = cellH * rows
        val startY = gridTop + (gridBottom - gridTop - totalH) / 2f

        for (row in 0 until rows) {
            for (col in 0 until 7) {
                val cellIndex = row * 7 + col
                val day = cellIndex - offset + 1
                if (day !in 1..daysInMonth) continue
                val cx = colCenter(col)
                val cy = startY + cellH * (row + 0.5f)
                val isToday = today.year == yearMonth.year && today.monthValue == yearMonth.monthValue && today.dayOfMonth == day
                if (isToday) {
                    art.circle(cx, cy, 10.8f, art.palette.block)
                    art.ring(cx, cy, 11.9f, 1.3f, art.palette.tint, 0f, 360f)
                }
                val textColor = if (isToday) art.palette.onBlock else art.palette.onBg
                val weight = if (isToday) 800 else 600
                art.text(day.toString(), cx, cy + 0.71f * 12.5f / 2f - 0.3f, 12.5f, textColor, weight = weight, align = Paint.Align.CENTER)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Dispatch + small helpers
// ---------------------------------------------------------------------------

internal fun paintWidget(
    art: Art,
    type: WidgetType,
    width: Float,
    height: Float,
    config: WidgetConfig,
    data: PaintData,
    withClockText: Boolean,
) {
    when (type) {
        WidgetType.CLOCK_DAYLIGHT -> paintDaylightClock(art, width, height, config, data, withClockText)
        WidgetType.CLOCK_SPLIT -> paintSplitClock(art, width, height, config, data, withClockText)
        WidgetType.BATTERY_BLOOM -> paintBattery(art, width, height, config, data)
        WidgetType.WEATHER_NOW -> paintWeather(art, width, height, config, data)
        WidgetType.MONTH_GRID -> paintMonthGrid(art, width, height, config, data)
        WidgetType.HYDRATION -> paintHydration(art, width, height, config, data)
        WidgetType.DAILY_QUOTE -> paintQuote(art, width, height, config, data)
        WidgetType.DAILY_NOTE -> paintNote(art, width, height, config, data)
        WidgetType.COUNTDOWN -> paintCountdown(art, width, height, config, data)
    }
}

/** Friendly sample data used across the catalog and Studio previews. */
internal fun previewPaintData(
    config: WidgetConfig,
    now: LocalDateTime = LocalDateTime.now(),
    countOverride: Int? = null,
    quoteOverride: Quote? = null,
    weatherOverride: WeatherSnapshot? = null,
    batteryOverride: BatteryState? = null,
): PaintData = PaintData(
    now = now,
    battery = batteryOverride ?: BatteryState(percent = 72, charging = true, full = false),
    weather = weatherOverride ?: config.weather ?: simulatedWeather(),
    count = countOverride ?: when {
        config.type != WidgetType.HYDRATION -> 0
        // Keep the demo lively: a fresh widget previews at 5 glasses, a real counter shows its state.
        config.countDate == now.toLocalDate().toString() && config.count > 0 -> config.count
        else -> 5
    },
    quote = quoteOverride,
    is24Hour = false,
    preview = true,
)
