package com.talkglove.tg1

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Fault injection for testing the monitor's diagnostics without hardware. */
data class SimulatorConfig(
    /** Probability that a frame is never delivered (its sequence number is still used up). */
    val dropRate: Double = 0.0,
    /** Probability that a delivered line is corrupted (truncated, as a noisy link would). */
    val badLineRate: Double = 0.0,
)

enum class SimMotion {
    NONE,
    /** Side-to-side wrist rotation (gyro z), as in CLEAR. */
    WAVE,
    /** Wrist nod (gyro x), as in YES. */
    NOD,
    /** Hand moving outward (mostly linear acceleration), as in HELLO. */
    PUSH,
}

/**
 * A hand shape as bend fractions (0 = flat, 1 = full fist) for thumb..little, plus a motion.
 * [id] matches the classifier's sign names, so tests can check every sign against the simulator.
 */
data class SimPose(val id: String, val name: String, val bend: List<Double>, val motion: SimMotion = SimMotion.NONE) {
    init { require(bend.size == 5) }

    companion object {
        /** Builds a pose from an S/H/B code (straight, half, bent) in thumb..little order. */
        fun fromCode(id: String, name: String, code: String, motion: SimMotion = SimMotion.NONE): SimPose {
            require(code.length == 5)
            return SimPose(id, name, code.map { when (it) { 'S' -> 0.0; 'H' -> 0.5; 'B' -> 1.0; else -> error("bad code $code") } }, motion)
        }
    }
}

/**
 * Built-in TG1 source: produces the exact lines the firmware would print, one per 50 ms tick, from a
 * scripted cycle of hand poses. Follows the 5 V divider behaviour: flat ~293 counts, bending LOWERS
 * the count, everything stays inside 72-384.
 *
 * Pure and deterministic for a given seed. Time is the simulated glove uptime, not the wall clock.
 */
class Tg1Simulator(
    seed: Long = 1L,
    var config: SimulatorConfig = SimulatorConfig(),
    private val poses: List<SimPose> = DEFAULT_POSES,
    private val holdMs: Long = 2_500,
    private val transitionMs: Long = 500,
) {
    private val random = Random(seed)

    /** When set, the simulator holds this pose instead of cycling through [poses]. */
    var fixedPose: SimPose? = null
    private var sequence = 0L
    private var uptimeMs = 0L

    val currentPose: SimPose get() = fixedPose ?: poses[poseIndexAt(uptimeMs)]

    val availablePoses: List<SimPose> get() = poses

    /** Advances one 50 ms tick. Returns the line without CR+LF, or null if this frame was "dropped". */
    fun nextLine(): String? {
        val frame = frameAt(sequence, uptimeMs)
        sequence++
        uptimeMs += Tg1Protocol.PERIOD_MS

        if (random.nextDouble() < config.dropRate) return null
        val line = frame.toLine()
        if (random.nextDouble() < config.badLineRate) {
            return line.substring(0, random.nextInt(1, line.length))
        }
        return line
    }

    private fun poseIndexAt(t: Long): Int = ((t / (holdMs + transitionMs)) % poses.size).toInt()

    private fun frameAt(seq: Long, t: Long): Tg1Frame {
        val slot = holdMs + transitionMs
        val i = poseIndexAt(t)
        val fixed = fixedPose
        val from = fixed ?: poses[i]
        val to = fixed ?: poses[(i + 1) % poses.size]
        val intoSlot = t % slot
        val blend = if (fixed != null || intoSlot < holdMs) 0.0 else (intoSlot - holdMs).toDouble() / transitionMs

        val flex = IntArray(5) { f ->
            val bend = from.bend[f] + (to.bend[f] - from.bend[f]) * blend
            val counts = FLAT_COUNTS[f] - bend * (FLAT_COUNTS[f] - FIST_COUNTS[f]) + noise(3.0)
            counts.roundToInt().coerceIn(FlexEnvelope.MIN_COUNTS, FlexEnvelope.MAX_COUNTS)
        }

        // Palm facing forward, fingers up: gravity mostly on -Y. Small sensor noise on every axis.
        var ax = noise(15.0); var ay = -980.0 + noise(15.0); var az = 120.0 + noise(15.0)
        var gx = noise(400.0); var gy = noise(400.0); var gz = noise(400.0)
        val phase = 2 * PI * (t % 1_000) / 1_000.0 // 1 Hz
        when (from.motion) {
            SimMotion.WAVE -> { gz += 150_000 * sin(phase); ax += 250 * sin(phase) }
            SimMotion.NOD -> { gx += 120_000 * sin(phase); az += 200 * sin(phase) }
            SimMotion.PUSH -> { ay += 300 * sin(phase); gx += 20_000 * sin(phase) }
            SimMotion.NONE -> Unit
        }

        return Tg1Frame(
            sequence = seq, uptimeMs = t,
            thumb = flex[0], index = flex[1], middle = flex[2], ring = flex[3], little = flex[4],
            axMg = ax.roundToInt(), ayMg = ay.roundToInt(), azMg = az.roundToInt(),
            gxMdps = gx.roundToInt(), gyMdps = gy.roundToInt(), gzMdps = gz.roundToInt(),
        )
    }

    /** Roughly Gaussian noise (Irwin-Hall, n = 4), standard deviation [sd]. */
    private fun noise(sd: Double): Double {
        var s = 0.0
        repeat(4) { s += random.nextDouble() }
        return (s - 2.0) * sd * 1.732
    }

    companion object {
        /** Per-finger flat and fist counts, spread around the 293 nominal like real sensors. */
        val FLAT_COUNTS = intArrayOf(301, 288, 296, 284, 291)
        val FIST_COUNTS = intArrayOf(132, 96, 104, 110, 121)

        /** Open hand first and fist second (tests rely on that), then every sign in the vocabulary. */
        val DEFAULT_POSES = listOf(
            SimPose.fromCode("FIVE", "5 (open hand)", "SSSSS"),
            SimPose.fromCode("FIST", "Fist", "BBBBB"),
            SimPose.fromCode("I", "I", "BBBBS"),
            SimPose.fromCode("L", "L", "SSBBB"),
            SimPose.fromCode("W", "W", "BSSSB"),
            SimPose.fromCode("Y", "Y", "SBBBS"),
            SimPose.fromCode("I_LOVE_YOU", "I love you", "SSBBS"),
            SimPose.fromCode("V", "V", "BSSBB"),
            SimPose.fromCode("A", "A", "SBBBB"),
            SimPose.fromCode("C", "C", "HHHHH"),
            SimPose.fromCode("D", "D", "HSBBB"),
            SimPose.fromCode("F", "F", "HHSSS"),
            SimPose.fromCode("B", "B", "BSSSS"),
            SimPose.fromCode("YES", "YES (fist + nod)", "BBBBB", SimMotion.NOD),
            SimPose.fromCode("HELLO", "HELLO (flat hand moving outward)", "BSSSS", SimMotion.PUSH),
            SimPose.fromCode("CLEAR", "CLEAR (open hand side-to-side)", "SSSSS", SimMotion.WAVE),
        )
    }
}
