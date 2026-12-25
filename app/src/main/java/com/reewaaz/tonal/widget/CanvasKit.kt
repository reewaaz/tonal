package com.reewaaz.tonal.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.reewaaz.tonal.R
import com.reewaaz.tonal.core.M3Shape
import com.reewaaz.tonal.core.M3Shapes
import com.reewaaz.tonal.core.WidgetPalette
import kotlin.math.cos
import kotlin.math.sin

enum class Face { SANS, SCRIPT, SERIF, SERIF_ITALIC }

enum class Glyph {
    PLUS, RESET, EDIT, REFRESH, BOLT, DROP, FLAG, SUN, MOON, PARTLY, CLOUD,
    RAIN, DRIZZLE, SNOW, STORM, FOG, CHECK, CLOSE, CALENDAR, STAR,
}

/** Cached typefaces for canvas-drawn widgets and launcher preview images. */
object TonalFonts {
    private val cache = HashMap<Int, Typeface>()

    @Synchronized
    fun typeface(context: Context, resId: Int): Typeface =
        cache.getOrPut(resId) {
            ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
        }

    fun forFace(context: Context, face: Face, weight: Int): Typeface = when (face) {
        Face.SANS -> {
            val id = when {
                weight >= 900 -> R.font.figtree_black
                weight >= 800 -> R.font.figtree_extrabold
                weight >= 700 -> R.font.figtree_bold
                weight >= 600 -> R.font.figtree_semibold
                weight >= 500 -> R.font.figtree_medium
                else -> R.font.figtree_regular
            }
            typeface(context, id)
        }
        Face.SCRIPT -> typeface(
            context,
            if (weight >= 700) R.font.caveat_bold else R.font.caveat_semibold,
        )
        Face.SERIF -> typeface(context, R.font.instrument_serif_regular)
        Face.SERIF_ITALIC -> typeface(context, R.font.instrument_serif_regular_italic)
    }
}

/** Tiny drawing toolkit in logical dp coordinates. Painters call it after the canvas is scaled. */
class Art(
    val context: Context,
    val canvas: Canvas,
    val palette: WidgetPalette,
) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    fun colorInt(color: Color): Int = color.toArgb()

    fun roundRect(left: Float, top: Float, right: Float, bottom: Float, radius: Float, color: Color) {
        fill.color = colorInt(color)
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, fill)
    }

    fun rect(left: Float, top: Float, right: Float, bottom: Float, color: Color) {
        fill.color = colorInt(color)
        canvas.drawRect(left, top, right, bottom, fill)
    }

    fun circle(cx: Float, cy: Float, radius: Float, color: Color) {
        fill.color = colorInt(color)
        canvas.drawCircle(cx, cy, radius, fill)
    }

    fun strokeLine(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Color, cap: Paint.Cap = Paint.Cap.ROUND) {
        stroke.color = colorInt(color)
        stroke.strokeWidth = width
        stroke.strokeCap = cap
        canvas.drawLine(x1, y1, x2, y2, stroke)
    }

    fun strokePath(path: Path, width: Float, color: Color, cap: Paint.Cap = Paint.Cap.ROUND) {
        stroke.color = colorInt(color)
        stroke.strokeWidth = width
        stroke.strokeCap = cap
        stroke.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(path, stroke)
    }

    fun ring(cx: Float, cy: Float, radius: Float, strokeWidth: Float, color: Color, startAngle: Float = -90f, sweep: Float = 360f) {
        stroke.color = colorInt(color)
        stroke.strokeWidth = strokeWidth
        stroke.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(RectF(cx - radius, cy - radius, cx + radius, cy + radius), startAngle, sweep, false, stroke)
    }

    fun shape(shape: M3Shape, left: Float, top: Float, right: Float, bottom: Float, color: Color) {
        val path = M3Shapes.buildPath(shape, RectF(left, top, right, bottom), reusePath)
        fill.color = colorInt(color)
        canvas.drawPath(path, fill)
    }

    fun shape(shape: M3Shape, cx: Float, cy: Float, radius: Float, color: Color) {
        shape(shape, cx - radius, cy - radius, cx + radius, cy + radius, color)
    }

    private val reusePath = Path()

    fun paintFor(
        size: Float,
        color: Color,
        weight: Int = 700,
        face: Face = Face.SANS,
        align: Paint.Align = Paint.Align.LEFT,
        letterSpacing: Float = 0f,
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = colorInt(color)
        typeface = TonalFonts.forFace(context, face, weight)
        textAlign = align
        this.letterSpacing = letterSpacing
    }

    fun text(
        text: String,
        x: Float,
        baseline: Float,
        size: Float,
        color: Color,
        weight: Int = 700,
        face: Face = Face.SANS,
        align: Paint.Align = Paint.Align.LEFT,
        letterSpacing: Float = 0f,
        maxWidth: Float? = null,
        paint: TextPaint = paintFor(size, color, weight, face, align, letterSpacing),
    ): Float {
        var shown = text
        if (maxWidth != null) {
            val measured = paint.measureText(shown)
            if (measured > maxWidth) {
                shown = TextUtils.ellipsize(shown, paint, maxWidth, TextUtils.TruncateAt.END).toString()
            }
        }
        canvas.drawText(shown, x, baseline, paint)
        return paint.measureText(shown)
    }

    fun measure(text: String, size: Float, weight: Int = 700, face: Face = Face.SANS, letterSpacing: Float = 0f): Float =
        paintFor(size, palette.onBg, weight, face, Paint.Align.LEFT, letterSpacing).measureText(text)

    /** Draws wrapped text with [StaticLayout]. Returns the height in dp. */
    fun paragraph(
        text: String,
        x: Float,
        top: Float,
        width: Float,
        size: Float,
        color: Color,
        weight: Int = 500,
        face: Face = Face.SANS,
        maxLines: Int = 3,
        lineSpacingMultiplier: Float = 1.0f,
        letterSpacing: Float = 0f,
        ellipsize: Boolean = true,
        align: android.text.Layout.Alignment = android.text.Layout.Alignment.ALIGN_NORMAL,
    ): Float {
        if (text.isEmpty()) return 0f
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = colorInt(color)
            typeface = TonalFonts.forFace(context, face, weight)
            this.letterSpacing = letterSpacing
        }
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
            .setAlignment(align)
            .setIncludePad(false)
            .setLineSpacing(0f, lineSpacingMultiplier)
            .setMaxLines(maxLines)
            .setEllipsize(if (ellipsize) TextUtils.TruncateAt.END else null)
        val layout = builder.build()
        canvas.save()
        canvas.translate(x, top)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    fun heightFor(
        text: String,
        width: Float,
        size: Float,
        weight: Int = 500,
        face: Face = Face.SANS,
        maxLines: Int = 3,
        lineSpacingMultiplier: Float = 1.0f,
        letterSpacing: Float = 0f,
    ): Float {
        if (text.isEmpty()) return 0f
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = TonalFonts.forFace(context, face, weight)
            this.letterSpacing = letterSpacing
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
            .setIncludePad(false)
            .setLineSpacing(0f, lineSpacingMultiplier)
            .setMaxLines(maxLines)
            .build().height.toFloat()
    }

    /** Picks the largest size in [min, max] that lets [text] fit within [maxWidth]. */
    fun fitSize(
        text: String,
        maxWidth: Float,
        maxSize: Float,
        minSize: Float,
        weight: Int = 800,
        face: Face = Face.SANS,
        letterSpacing: Float = 0f,
    ): Float {
        var size = maxSize
        while (size > minSize) {
            if (measure(text, size, weight, face, letterSpacing) <= maxWidth) return size
            size -= 0.5f
        }
        return minSize
    }

    // ------------------------------------------------------------- glyphs

    fun glyph(glyph: Glyph, cx: Float, cy: Float, size: Float, color: Color) {
        val p = Path()
        val c = colorInt(color)
        fill.color = c
        stroke.color = c
        stroke.strokeCap = Paint.Cap.ROUND
        stroke.strokeJoin = Paint.Join.ROUND
        val s = size / 2f
        fun x(v: Float) = cx + v * s
        fun y(v: Float) = cy + v * s

        when (glyph) {
            Glyph.PLUS -> {
                stroke.strokeWidth = s * 0.24f
                canvas.drawLine(x(-0.62f), cy, x(0.62f), cy, stroke)
                canvas.drawLine(cx, y(-0.62f), cx, y(0.62f), stroke)
            }
            Glyph.CLOSE -> {
                stroke.strokeWidth = s * 0.22f
                canvas.drawLine(x(-0.5f), y(-0.5f), x(0.5f), y(0.5f), stroke)
                canvas.drawLine(x(0.5f), y(-0.5f), x(-0.5f), y(0.5f), stroke)
            }
            Glyph.CHECK -> {
                stroke.strokeWidth = s * 0.24f
                p.moveTo(x(-0.55f), y(0.02f)); p.lineTo(x(-0.15f), y(0.42f)); p.lineTo(x(0.6f), y(-0.4f))
                canvas.drawPath(p, stroke)
            }
            Glyph.RESET, Glyph.REFRESH -> {
                stroke.strokeWidth = s * 0.20f
                val oval = RectF(x(-0.58f), y(-0.58f), x(0.58f), y(0.58f))
                canvas.drawArc(oval, -55f, 285f, false, stroke)
                // Arrowhead at the arc start, pointing clockwise along the circle.
                val a = Math.toRadians(-55.0)
                val tipX = cx + (0.58f * s * cos(a)).toFloat()
                val tipY = cy + (0.58f * s * sin(a)).toFloat()
                val tangent = Math.toRadians(35.0)
                val back = s * 0.36f
                p.reset()
                val cosT = cos(tangent).toFloat()
                val sinT = sin(tangent).toFloat()
                p.moveTo(tipX, tipY)
                p.lineTo(tipX - back * cosT + back * 0.55f * sinT, tipY - back * sinT - back * 0.55f * cosT)
                p.moveTo(tipX, tipY)
                p.lineTo(tipX - back * cosT - back * 0.55f * sinT, tipY - back * sinT + back * 0.55f * cosT)
                canvas.drawPath(p, stroke)
            }
            Glyph.EDIT -> {
                p.moveTo(x(-0.62f), y(0.62f))
                p.lineTo(x(-0.48f), y(0.2f))
                p.lineTo(x(0.3f), y(-0.58f))
                p.lineTo(x(0.6f), y(-0.28f))
                p.lineTo(x(-0.18f), y(0.5f))
                p.close()
                canvas.drawPath(p, fill)
            }
            Glyph.BOLT -> {
                p.moveTo(x(0.14f), y(-0.72f))
                p.lineTo(x(-0.4f), y(0.08f))
                p.lineTo(x(-0.04f), y(0.08f))
                p.lineTo(x(-0.16f), y(0.72f))
                p.lineTo(x(0.42f), y(-0.12f))
                p.lineTo(x(0.05f), y(-0.12f))
                p.close()
                canvas.drawPath(p, fill)
            }
            Glyph.DROP -> {
                p.moveTo(x(0f), y(-0.68f))
                p.cubicTo(x(-0.14f), y(-0.42f), x(-0.52f), y(-0.1f), x(-0.52f), y(0.18f))
                p.cubicTo(x(-0.52f), y(0.46f), x(-0.3f), y(0.66f), x(0f), y(0.66f))
                p.cubicTo(x(0.3f), y(0.66f), x(0.52f), y(0.46f), x(0.52f), y(0.18f))
                p.cubicTo(x(0.52f), y(-0.1f), x(0.14f), y(-0.42f), x(0f), y(-0.68f))
                p.close()
                canvas.drawPath(p, fill)
            }
            Glyph.FLAG -> {
                stroke.strokeWidth = s * 0.18f
                canvas.drawLine(x(-0.36f), y(-0.66f), x(-0.36f), y(0.66f), stroke)
                p.moveTo(x(-0.36f), y(-0.6f))
                p.lineTo(x(0.56f), y(-0.34f))
                p.lineTo(x(-0.36f), y(-0.02f))
                p.close()
                canvas.drawPath(p, fill)
            }
            Glyph.STAR -> {
                for (i in 0 until 4) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val r = if (i % 2 == 0) 0.72f else 0.42f
                    stroke.strokeWidth = s * 0.22f
                    val dx = (r * s * cos(a)).toFloat()
                    val dy = (r * s * sin(a)).toFloat()
                    canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, stroke)
                }
            }
            Glyph.CALENDAR -> {
                stroke.strokeWidth = s * 0.16f
                canvas.drawRoundRect(RectF(x(-0.58f), y(-0.46f), x(0.58f), y(0.58f)), s * 0.16f, s * 0.16f, stroke)
                canvas.drawLine(x(-0.58f), y(-0.12f), x(0.58f), y(-0.12f), stroke)
                canvas.drawLine(x(-0.26f), y(-0.66f), x(-0.26f), y(-0.34f), stroke)
                canvas.drawLine(x(0.26f), y(-0.66f), x(0.26f), y(-0.34f), stroke)
            }
            Glyph.SUN -> drawSun(cx, cy, s * 0.78f, fill, stroke)
            Glyph.MOON -> {
                val outer = Path().apply { addCircle(cx, cy, s * 0.56f, Path.Direction.CW) }
                val cut = Path().apply { addCircle(cx + s * 0.26f, cy - s * 0.2f, s * 0.46f, Path.Direction.CW) }
                val crescent = Path().apply { op(outer, cut, Path.Op.DIFFERENCE) }
                canvas.drawPath(crescent, fill)
            }
            Glyph.CLOUD -> drawCloud(cx, cy, s, fill)
            Glyph.PARTLY -> {
                drawSun(cx - s * 0.3f, cy - s * 0.32f, s * 0.42f, fill, stroke)
                drawCloud(cx + s * 0.12f, cy + s * 0.14f, s * 0.82f, fill)
            }
            Glyph.RAIN -> {
                drawCloud(cx, cy - s * 0.2f, s * 0.88f, fill)
                stroke.strokeWidth = s * 0.14f
                for (i in -1..1) {
                    val rx = cx + i * s * 0.34f
                    canvas.drawLine(rx + s * 0.08f, cy + s * 0.38f, rx - s * 0.06f, cy + s * 0.7f, stroke)
                }
            }
            Glyph.DRIZZLE -> {
                drawCloud(cx, cy - s * 0.2f, s * 0.88f, fill)
                circle(cx - s * 0.28f, cy + s * 0.55f, s * 0.09f, color)
                circle(cx + s * 0.16f, cy + s * 0.62f, s * 0.09f, color)
            }
            Glyph.SNOW -> {
                drawCloud(cx, cy - s * 0.26f, s * 0.84f, fill)
                for (i in 0..2) {
                    circle(cx + (i - 1) * s * 0.36f, cy + s * 0.52f + (if (i == 1) s * 0.12f else 0f), s * 0.11f, color)
                }
            }
            Glyph.STORM -> {
                drawCloud(cx, cy - s * 0.28f, s * 0.84f, fill)
                p.moveTo(x(0.14f), y(0.04f)); p.lineTo(x(-0.16f), y(0.5f)); p.lineTo(x(0.08f), y(0.5f)); p.lineTo(x(-0.08f), y(0.86f)); p.lineTo(x(0.34f), y(0.34f)); p.lineTo(x(0.08f), y(0.34f)); p.close()
                canvas.drawPath(p, fill)
            }
            Glyph.FOG -> {
                drawCloud(cx, cy - s * 0.28f, s * 0.84f, fill)
                stroke.strokeWidth = s * 0.13f
                canvas.drawLine(x(-0.5f), y(0.38f), x(0.5f), y(0.38f), stroke)
                canvas.drawLine(x(-0.34f), y(0.64f), x(0.34f), y(0.64f), stroke)
            }
        }
    }

    private fun drawSun(cx: Float, cy: Float, radius: Float, fill: Paint, stroke: Paint) {
        fill.color.let { canvas.drawCircle(cx, cy, radius * 0.52f, fill) }
        stroke.strokeWidth = radius * 0.2f
        stroke.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 8) {
            val a = Math.toRadians((i * 45).toDouble())
            val r1 = radius * 0.72f
            val r2 = radius * 0.98f
            canvas.drawLine(
                cx + (r1 * cos(a)).toFloat(), cy + (r1 * sin(a)).toFloat(),
                cx + (r2 * cos(a)).toFloat(), cy + (r2 * sin(a)).toFloat(),
                stroke,
            )
        }
    }

    private fun drawCloud(cx: Float, cy: Float, s: Float, fill: Paint) {
        val base = RectF(cx - s * 0.72f, cy - s * 0.02f, cx + s * 0.72f, cy + s * 0.46f)
        canvas.drawRoundRect(base, s * 0.24f, s * 0.24f, fill)
        canvas.drawCircle(cx - s * 0.28f, cy + s * 0.02f, s * 0.32f, fill)
        canvas.drawCircle(cx + s * 0.2f, cy - s * 0.14f, s * 0.38f, fill)
    }
}

// Action overlay geometry shared by the painter and widget_surface.xml.
const val ACTION_INSET = 12f
const val ACTION_SIZE = 40f

fun primaryActionRect(width: Float, height: Float): RectF =
    RectF(width - ACTION_INSET - ACTION_SIZE, height - ACTION_INSET - ACTION_SIZE, width - ACTION_INSET, height - ACTION_INSET)

fun secondaryActionRect(width: Float, height: Float): RectF =
    RectF(width - ACTION_INSET - ACTION_SIZE, ACTION_INSET, width - ACTION_INSET, ACTION_INSET + ACTION_SIZE)

fun Art.actionButton(rect: RectF, glyph: Glyph, fillColor: Color = palette.block, ink: Color = palette.onBlock) {
    circle(rect.centerX(), rect.centerY(), rect.width() / 2f, fillColor)
    glyph(glyph, rect.centerX(), rect.centerY(), rect.width() * 0.46f, ink)
}
