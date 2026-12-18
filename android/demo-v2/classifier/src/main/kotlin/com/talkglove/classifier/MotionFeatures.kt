package com.talkglove.classifier

import com.talkglove.tg1.Tg1Frame
import kotlin.math.sqrt

enum class Axis { X, Y, Z }

enum class Motion { STILL, NOD, WAVE, MOVING }

/**
 * IMU motion rules. The axis that a nod or a wave shows up on depends on how the MPU6050 is mounted
 * on the glove, which is not fixed yet (design doc Rev 2.4), so the axes are settings to tune in M4.
 */
data class MotionConfig(
    /** Wrist nod for YES: pitch rotation. */
    val nodAxis: Axis = Axis.X,
    /** Side-to-side wave for CLEAR: rotation about the forearm-normal axis. */
    val waveAxis: Axis = Axis.Z,
    /**
     * Gyro values are judged as the spread around their 1 s mean, not as raw values, so a constant
     * gyro offset (several deg/s on an un-zeroed MPU6050) never looks like motion.
     *
     * Gyro spread (mdps) on the nod axis to count as a nod. */
    val nodGyroRmsMdps: Double = 40_000.0,
    /** Gyro spread (mdps) on the wave axis to count as a wave. */
    val waveGyroRmsMdps: Double = 50_000.0,
    /** The nod or wave axis must be this many times stronger than either other axis. */
    val dominance: Double = 1.5,
    /** Any gyro axis with more spread than this (mdps) means the hand is moving. */
    val movingGyroRmsMdps: Double = 30_000.0,
    /**
     * Spread of acceleration on any axis (mg) over the window that means the hand is moving, e.g.
     * HELLO's outward push. Each axis is taken relative to its own 1 s mean (a high-pass), so a still
     * hand reads 0 at any tilt. Not |a|: a push at right angles to gravity barely changes |a|
     * (0.3 g sideways moves |a| by only 0.045 g), which the virtual glove showed.
     */
    val movingAccelStdMg: Double = 80.0,
    /** Frames of history used for motion (20 = 1 s at 20 Hz). */
    val windowFrames: Int = 20,
    /** Motion is not judged until this many frames are in the window. */
    val minFrames: Int = 8,
)

data class MotionFeatures(
    /** Per-axis gyro standard deviation over the window (mdps), so offsets cancel out. */
    val gyroRms: DoubleArray,
    /** Per-axis accel standard deviation over the window (mg): gravity cancels, movement stays. */
    val accelStd: DoubleArray,
) {
    fun gyro(axis: Axis) = gyroRms[axis.ordinal]

    fun classify(cfg: MotionConfig): Motion {
        fun dominant(axis: Axis, threshold: Double): Boolean {
            val v = gyro(axis)
            return v >= threshold && Axis.entries.filter { it != axis }.all { v >= cfg.dominance * gyro(it) }
        }
        return when {
            dominant(cfg.nodAxis, cfg.nodGyroRmsMdps) -> Motion.NOD
            dominant(cfg.waveAxis, cfg.waveGyroRmsMdps) -> Motion.WAVE
            gyroRms.any { it >= cfg.movingGyroRmsMdps } || accelStd.any { it >= cfg.movingAccelStdMg } -> Motion.MOVING
            else -> Motion.STILL
        }
    }

    companion object {
        fun of(frames: List<Tg1Frame>): MotionFeatures {
            fun std(sel: (Tg1Frame) -> Double): Double {
                val mean = frames.sumOf(sel) / frames.size
                return sqrt(frames.sumOf { (sel(it) - mean).let { d -> d * d } } / frames.size)
            }
            return MotionFeatures(
                gyroRms = doubleArrayOf(
                    std { it.gxMdps.toDouble() }, std { it.gyMdps.toDouble() }, std { it.gzMdps.toDouble() },
                ),
                accelStd = doubleArrayOf(std { it.axMg.toDouble() }, std { it.ayMg.toDouble() }, std { it.azMg.toDouble() }),
            )
        }
    }
}
