package com.reewaaz.tonal.core

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/*
 * Shape definitions adapted from Material 3 Expressive's MaterialShapes
 * (androidx.compose.material3, Apache License 2.0, Copyright 2024 The Android Open Source Project).
 * They are expressed with androidx.graphics.shapes.RoundedPolygon so the app and the bitmap widget
 * painters share the same organic geometry.
 */
data class M3Shape(val polygon: RoundedPolygon, val rotationDeg: Float = 0f)

object M3Shapes {
    private val round15 = CornerRounding(radius = 0.15f)
    private val round20 = CornerRounding(radius = 0.2f)
    private val round50 = CornerRounding(radius = 0.5f)
    private val round100 = CornerRounding(radius = 1f)

    val Circle = M3Shape(RoundedPolygon.circle(12).normalized())
    val Sunny = M3Shape(RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.8f, rounding = round15).normalized())
    val Cookie4Sided = M3Shape(cookie4().normalized())
    val Cookie6Sided = M3Shape(cookie6().normalized())
    val Cookie7Sided = M3Shape(RoundedPolygon.star(numVerticesPerRadius = 7, innerRadius = 0.75f, rounding = round50).normalized(), -90f)
    val Cookie9Sided = M3Shape(RoundedPolygon.star(numVerticesPerRadius = 9, innerRadius = 0.8f, rounding = round50).normalized(), -90f)
    val Cookie12Sided = M3Shape(RoundedPolygon.star(numVerticesPerRadius = 12, innerRadius = 0.8f, rounding = round50).normalized(), -90f)
    val Clover4Leaf = M3Shape(clover4().normalized())
    val Clover8Leaf = M3Shape(clover8().normalized())
    val Flower = M3Shape(flower().normalized())
    val Gem = M3Shape(gem().normalized())
    val Puffy = M3Shape(puffy().normalized())
    val SoftBurst = M3Shape(softBurst().normalized())
    val Pill = M3Shape(pill().normalized())

    // MaterialShapes helpers -------------------------------------------------

    private data class PointNRound(val x: Float, val y: Float, val r: CornerRounding = CornerRounding.Unrounded)

    private fun cookie4(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(1.237f, 1.236f, CornerRounding(0.258f)),
            PointNRound(0.500f, 0.918f, CornerRounding(0.233f)),
        ),
        reps = 4,
    )

    private fun cookie6(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.723f, 0.884f, CornerRounding(0.394f)),
            PointNRound(0.500f, 1.099f, CornerRounding(0.398f)),
        ),
        reps = 6,
    )

    private fun clover4(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.500f, 0.074f),
            PointNRound(0.725f, -0.099f, CornerRounding(0.476f)),
        ),
        reps = 4,
        mirroring = true,
    )

    private fun clover8(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.500f, 0.036f),
            PointNRound(0.758f, -0.101f, CornerRounding(0.209f)),
        ),
        reps = 8,
    )

    private fun softBurst(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.193f, 0.277f, CornerRounding(0.053f)),
            PointNRound(0.176f, 0.055f, CornerRounding(0.053f)),
        ),
        reps = 10,
    )

    private fun flower(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.370f, 0.187f),
            PointNRound(0.416f, 0.049f, CornerRounding(0.381f)),
            PointNRound(0.479f, 0.001f, CornerRounding(0.095f)),
        ),
        reps = 8,
        mirroring = true,
    )

    private fun gem(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.499f, 1.023f, CornerRounding(0.241f, 0.778f)),
            PointNRound(-0.005f, 0.792f, CornerRounding(0.208f)),
            PointNRound(0.073f, 0.258f, CornerRounding(0.228f)),
            PointNRound(0.433f, 0.000f, CornerRounding(0.491f)),
        ),
        reps = 1,
        mirroring = true,
    )

    private fun puffy(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.500f, 0.053f),
            PointNRound(0.545f, -0.040f, CornerRounding(0.405f)),
            PointNRound(0.670f, -0.035f, CornerRounding(0.426f)),
            PointNRound(0.717f, 0.066f, CornerRounding(0.574f)),
            PointNRound(0.722f, 0.128f),
            PointNRound(0.777f, 0.002f, CornerRounding(0.360f)),
            PointNRound(0.914f, 0.149f, CornerRounding(0.660f)),
            PointNRound(0.926f, 0.289f, CornerRounding(0.660f)),
            PointNRound(0.881f, 0.346f),
            PointNRound(0.940f, 0.344f, CornerRounding(0.126f)),
            PointNRound(1.003f, 0.437f, CornerRounding(0.255f)),
        ),
        reps = 2,
        mirroring = true,
    )

    private fun pill(): RoundedPolygon = customPolygon(
        listOf(
            PointNRound(0.961f, 0.039f, CornerRounding(0.426f)),
            PointNRound(1.001f, 0.428f),
            PointNRound(1.000f, 0.609f, CornerRounding(1.000f)),
        ),
        reps = 2,
        mirroring = true,
    )

    private fun doRepeat(
        points: List<PointNRound>,
        reps: Int,
        centerX: Float,
        centerY: Float,
        mirroring: Boolean,
    ): List<PointNRound> {
        if (mirroring) {
            val angles = points.map { angleDegrees(it.x - centerX, it.y - centerY) }
            val distances = points.map { distance(it.x - centerX, it.y - centerY) }
            val actualReps = reps * 2
            val sectionAngle = 360f / actualReps
            val result = mutableListOf<PointNRound>()
            repeat(actualReps) { rep ->
                points.indices.forEach { index ->
                    val i = if (rep % 2 == 0) index else points.lastIndex - index
                    if (i > 0 || rep % 2 == 0) {
                        val angle = (sectionAngle * rep +
                            if (rep % 2 == 0) angles[i] else sectionAngle - angles[i] + 2 * angles[0])
                            .toRadians()
                        result.add(
                            PointNRound(
                                cos(angle) * distances[i] + centerX,
                                sin(angle) * distances[i] + centerY,
                                points[i].r,
                            )
                        )
                    }
                }
            }
            return result
        } else {
            val count = points.size
            return (0 until count * reps).map { i ->
                val p = points[i % count]
                val angle = (i / count) * 360f / reps
                val rotated = rotateDegrees(p.x, p.y, angle, centerX, centerY)
                PointNRound(rotated.first, rotated.second, p.r)
            }
        }
    }

    private fun rotateDegrees(x: Float, y: Float, angleDeg: Float, cx: Float, cy: Float): Pair<Float, Float> {
        val a = angleDeg.toRadians()
        val ox = x - cx
        val oy = y - cy
        return Pair(ox * cos(a) - oy * sin(a) + cx, ox * sin(a) + oy * cos(a) + cy)
    }

    private fun distance(dx: Float, dy: Float): Float = kotlin.math.sqrt(dx * dx + dy * dy)
    private fun angleDegrees(dx: Float, dy: Float): Float = atan2(dy, dx) * 180f / PI.toFloat()
    private fun Float.toRadians(): Float = this / 360f * 2f * PI.toFloat()

    private fun customPolygon(
        pnr: List<PointNRound>,
        reps: Int,
        centerX: Float = 0.5f,
        centerY: Float = 0.5f,
        mirroring: Boolean = false,
    ): RoundedPolygon {
        val actual = doRepeat(pnr, reps, centerX, centerY, mirroring)
        return RoundedPolygon(
            vertices = FloatArray(actual.size * 2) { index ->
                val p = actual[index / 2]
                if (index % 2 == 0) p.x else p.y
            },
            perVertexRounding = actual.map { it.r },
            centerX = centerX,
            centerY = centerY,
        )
    }

    // Path conversion ---------------------------------------------------------

    /**
     * Writes [shape] into [outPath], mapping its normalized 0..1 space onto [bounds] and applying
     * the shape's canonical rotation. Coordinates are mirrored if [flip] is true.
     */
    fun buildPath(shape: M3Shape, bounds: RectF, outPath: Path = Path(), flip: Boolean = false): Path {
        outPath.rewind()
        val rot = shape.rotationDeg.toRadians()
        val cosR = cos(rot)
        val sinR = sin(rot)

        fun mapX(x: Float, y: Float): Float {
            val dx = x - 0.5f
            val dy = y - 0.5f
            val rx = 0.5f + dx * cosR - dy * sinR
            val ry = 0.5f + dx * sinR + dy * cosR
            val fx = if (flip) 1f - rx else rx
            return bounds.left + fx * bounds.width()
        }

        fun mapY(x: Float, y: Float): Float {
            val dx = x - 0.5f
            val dy = y - 0.5f
            val rx = 0.5f + dx * cosR - dy * sinR
            val ry = 0.5f + dx * sinR + dy * cosR
            return bounds.top + ry * bounds.height()
        }

        val cubics = shape.polygon.cubics
        if (cubics.isEmpty()) return outPath
        val first = cubics.first()
        outPath.moveTo(mapX(first.anchor0X, first.anchor0Y), mapY(first.anchor0X, first.anchor0Y))
        for (cubic in cubics) {
            outPath.cubicTo(
                mapX(cubic.control0X, cubic.control0Y),
                mapY(cubic.control0X, cubic.control0Y),
                mapX(cubic.control1X, cubic.control1Y),
                mapY(cubic.control1X, cubic.control1Y),
                mapX(cubic.anchor1X, cubic.anchor1Y),
                mapY(cubic.anchor1X, cubic.anchor1Y),
            )
        }
        outPath.close()
        return outPath
    }

    /** Compose-path variant used for in-app decorative shapes. */
    fun composePath(shape: M3Shape, size: Size, rotationDeg: Float = shape.rotationDeg, flip: Boolean = false): androidx.compose.ui.graphics.Path {
        val path = androidx.compose.ui.graphics.Path()
        val rot = rotationDeg.toRadians()
        val cosR = cos(rot)
        val sinR = sin(rot)
        fun map(x: Float, y: Float, isX: Boolean): Float {
            val dx = x - 0.5f
            val dy = y - 0.5f
            val rx = 0.5f + dx * cosR - dy * sinR
            val ry = 0.5f + dx * sinR + dy * cosR
            val fx = if (flip) 1f - rx else rx
            return if (isX) fx * size.width else ry * size.height
        }
        val cubics = shape.polygon.cubics
        if (cubics.isEmpty()) return path
        val first = cubics.first()
        path.moveTo(map(first.anchor0X, first.anchor0Y, true), map(first.anchor0X, first.anchor0Y, false))
        for (cubic in cubics) {
            path.cubicTo(
                map(cubic.control0X, cubic.control0Y, true), map(cubic.control0X, cubic.control0Y, false),
                map(cubic.control1X, cubic.control1Y, true), map(cubic.control1X, cubic.control1Y, false),
                map(cubic.anchor1X, cubic.anchor1Y, true), map(cubic.anchor1X, cubic.anchor1Y, false),
            )
        }
        path.close()
        return path
    }
}

fun Offset.rotated(degrees: Float): Offset {
    val r = degrees / 180f * PI.toFloat()
    return Offset(x * cos(r) - y * sin(r), x * sin(r) + y * cos(r))
}
