package com.talkglove.app.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.talkglove.tg1.Tg1Frame
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A live 3D hand: each finger bends with the glove's calibrated bend (0 = straight, 1 = bent), and the
 * hand tilts with the accelerometer's gravity direction. Drawn in software (rotate, project, paint
 * far to near), so it needs no 3D library.
 *
 * The tilt assumes the IMU pod sits flat on the back of the hand with Y toward the fingers, as the
 * simulator and the 3D model's split layout do. If the real mounting differs, swap axes in [tiltOf].
 */
/** How the hand is painted: [Lit] for the live hand, [Ghost] for a guide outline, [Dim] for an idle one. */
data class HandColors(val skin: Color, val palm: Color, val edge: Color, val shade: Float) {
    companion object {
        val Lit = HandColors(skin = Color(0xFF6EE7D8), palm = Color(0xFF1E6A62), edge = Color(0xBF031412), shade = 0.2f)
        val Ghost = HandColors(skin = Color(0xFF141B23), palm = Color(0x0D9BA8B7), edge = Color(0x809BA8B7), shade = 0f)
        val Dim = HandColors(skin = Color(0xFF3A4757), palm = Color(0xFF1C2632), edge = Color(0x80000000), shade = 0.2f)
    }
}

@Composable
fun Hand3D(bend: DoubleArray?, frame: Tg1Frame?, modifier: Modifier = Modifier, height: Dp = 220.dp, colors: HandColors = HandColors.Lit) {
    val b = List(5) { i ->
        val v by animateFloatAsState((bend?.getOrNull(i) ?: 0.0).toFloat().coerceIn(0f, 1f), tween(120), label = "bend$i")
        v
    }
    val (pitchTarget, rollTarget) = tiltOf(frame)
    val pitch by animateFloatAsState(pitchTarget, tween(150), label = "pitch")
    val roll by animateFloatAsState(rollTarget, tween(150), label = "roll")
    val skin = colors.skin
    val palmColor = colors.palm

    Canvas(modifier.fillMaxWidth().height(height)) {
        val model = HandPose(b.map { it.toDouble() }).segments()
        val rot = Rotation(pitch.toDouble() - 0.25, roll.toDouble(), 0.35)
        val scale = size.minDimension * 0.4f
        val center = Offset(size.width / 2, size.height * 0.86f)
        fun project(p: V3): Pair<Offset, Double> {
            val r = rot.apply(p)
            val k = 4.0 / (4.0 - r.z) // perspective, camera 4 units in front
            return Offset(center.x + (r.x * k * scale).toFloat(), center.y - (r.y * k * scale).toFloat()) to r.z
        }

        // Palm first: it is behind the curled fingers.
        val palm = PALM.map { project(it).first }
        drawPath(Path().apply { moveTo(palm[0].x, palm[0].y); palm.drop(1).forEach { lineTo(it.x, it.y) }; close() }, palmColor)
        drawPath(
            Path().apply { moveTo(palm[0].x, palm[0].y); palm.drop(1).forEach { lineTo(it.x, it.y) }; close() },
            colors.edge,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
        )

        // Finger segments, far to near, lighter when nearer the viewer.
        model.map { (a, z, w) -> Triple(project(a), project(z), w) }
            .sortedBy { (p, q, _) -> (p.second + q.second) / 2 }
            .forEach { (p, q, w) ->
                val depth = (((p.second + q.second) / 2 + 0.6) / 1.2).coerceIn(0.0, 1.0).toFloat()
                val color = lerp(lerp(skin, Color.Black, colors.shade), skin, depth)
                drawLine(colors.edge, p.first, q.first, strokeWidth = (w * scale).toFloat() + 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color, p.first, q.first, strokeWidth = (w * scale).toFloat(), cap = StrokeCap.Round)
            }
    }
}

/** Hand pitch (forward/back) and roll (side to side) in radians, from where gravity points. */
private fun tiltOf(f: Tg1Frame?): Pair<Float, Float> {
    if (f == null) return 0f to 0f
    val ax = f.axMg.toDouble(); val ay = f.ayMg.toDouble(); val az = f.azMg.toDouble()
    if (sqrt(ax * ax + ay * ay + az * az) < 200) return 0f to 0f // no IMU (zeros)
    val pitch = atan2(az, -ay)
    val roll = atan2(ax, -ay)
    return pitch.toFloat().coerceIn(-1.2f, 1.2f) to roll.toFloat().coerceIn(-1.2f, 1.2f)
}

private data class V3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun times(k: Double) = V3(x * k, y * k, z * k)
}

/** Pitch about X, roll about Z, then a fixed yaw about Y so the hand reads as 3D. */
private class Rotation(pitch: Double, roll: Double, yaw: Double) {
    private val cp = cos(pitch); private val sp = sin(pitch)
    private val cr = cos(roll); private val sr = sin(roll)
    private val cy = cos(yaw); private val sy = sin(yaw)
    fun apply(v: V3): V3 {
        // Roll about Z.
        val x1 = v.x * cr - v.y * sr; val y1 = v.x * sr + v.y * cr; val z1 = v.z
        // Pitch about X.
        val y2 = y1 * cp - z1 * sp; val z2 = y1 * sp + z1 * cp
        // Yaw about Y.
        val x3 = x1 * cy + z2 * sy; val z3 = -x1 * sy + z2 * cy
        return V3(x3, y2, z3)
    }
}

/**
 * Right hand, palm toward the viewer, fingers up (+Y), thumb on the viewer's right. Curling a finger
 * turns it toward the viewer (+Z), in front of the palm.
 */
private class HandPose(private val bend: List<Double>) {
    /** Bone start, end and drawn thickness, in hand units (palm is about 1 tall). */
    fun segments(): List<Triple<V3, V3, Double>> = buildList {
        FINGERS.forEachIndexed { k, f ->
            val b = bend[k + 1]
            var p = f.base
            var angle = 0.0
            f.bones.forEachIndexed { j, len ->
                angle += b * JOINT_MAX[j]
                val end = p + V3(0.0, cos(angle), sin(angle)) * len
                add(Triple(p, end, f.width))
                p = end
            }
        }
        // Thumb: out and up from the base of the palm, swinging across the palm as it bends.
        val t = bend[0]
        var p = V3(0.42, 0.12, 0.05)
        val dirs = listOf(V3(0.55, 0.75, 0.25), V3(0.35, 0.85, 0.3), V3(0.2, 0.9, 0.3))
        val bent = listOf(V3(-0.35, 0.55, 0.75), V3(-0.85, 0.1, 0.5), V3(-0.8, -0.4, 0.4))
        listOf(0.34, 0.28, 0.22).forEachIndexed { j, len ->
            val d = norm(dirs[j] * (1 - t) + bent[j] * t)
            val end = p + d * len
            add(Triple(p, end, 0.13))
            p = end
        }
    }

    private fun norm(v: V3): V3 { val l = sqrt(v.x * v.x + v.y * v.y + v.z * v.z); return V3(v.x / l, v.y / l, v.z / l) }

    class Finger(val base: V3, val bones: List<Double>, val width: Double)

    companion object {
        /** Knuckle, middle and tip joint at full bend, in radians (about 80, 95 and 65 degrees). */
        val JOINT_MAX = listOf(1.4, 1.65, 1.15)
        val FINGERS = listOf(
            Finger(V3(0.33, 1.0, 0.0), listOf(0.44, 0.27, 0.2), 0.12),
            Finger(V3(0.11, 1.04, 0.0), listOf(0.48, 0.3, 0.22), 0.125),
            Finger(V3(-0.11, 1.0, 0.0), listOf(0.45, 0.28, 0.2), 0.12),
            Finger(V3(-0.32, 0.92, 0.0), listOf(0.36, 0.22, 0.17), 0.105),
        )
    }
}

private val PALM = listOf(V3(0.42, 0.0, 0.0), V3(0.46, 1.02, 0.0), V3(-0.4, 0.96, 0.0), V3(-0.38, 0.0, 0.0))
