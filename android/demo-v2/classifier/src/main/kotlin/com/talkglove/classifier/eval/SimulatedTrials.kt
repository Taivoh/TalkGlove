package com.talkglove.classifier.eval

import com.talkglove.classifier.FlexCalibration
import com.talkglove.classifier.Sign
import com.talkglove.tg1.SimHand
import com.talkglove.tg1.SimMotion
import com.talkglove.tg1.SimPose
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1ParseResult
import com.talkglove.tg1.Tg1Parser
import com.talkglove.tg1.Tg1Simulator
import kotlin.random.Random

/** How messy the simulated signers are. */
data class Realism(
    /** Standard deviation of each finger's bend away from the textbook S/H/B level. */
    val fingerSloppiness: Double = 0.10,
    /** The thumb is the least consistent finger. */
    val thumbSloppiness: Double = 0.15,
    /** Motion signs start still for up to this long before the motion begins. */
    val maxMotionOnsetMs: Long = 400,
    /** Relaxed hand between trials, so each trial starts fresh. */
    val restFrames: Int = 10,
    /** Hold per trial: 2 s, the same as tools/collect.py. */
    val holdFrames: Int = 40,
)

/**
 * Generates labelled trials from many random wearers ([SimHand.random]): calibrate each one like the
 * Calibrate screen, then several sloppy reps of every sign. Deterministic for a given seed.
 */
object SimulatedTrials {
    fun generate(
        users: Int,
        repsPerSign: Int,
        seed: Long = 1,
        realism: Realism = Realism(),
        /** Still hand shapes that are not signs, as S/H/B codes; their trials are labelled [NOT_A_SIGN]. */
        nonSignCodes: List<String> = emptyList(),
    ): List<Trial> {
        val rng = Random(seed)
        val poses = Tg1Simulator.DEFAULT_POSES.filter { it.id != "FIST" } +
            nonSignCodes.map { SimPose.fromCode("$NOT_A_SIGN:$it", it, it) }
        val trials = mutableListOf<Trial>()
        repeat(users) { u ->
            val sim = Tg1Simulator(seed = rng.nextLong(), hand = SimHand.random(rng))
            fun take(pose: SimPose, n: Int): List<Tg1Frame> {
                sim.fixedPose = pose
                return List(n) { (Tg1Parser.parse(sim.nextLine()!!) as Tg1ParseResult.Ok).frame }
            }
            val cal = FlexCalibration.fromCaptures(take(pose("FIVE"), 40), take(pose("FIST"), 40))
            val rest = SimPose("REST", "Relaxed", listOf(0.35, 0.3, 0.35, 0.4, 0.45))
            repeat(repsPerSign) {
                for (p in poses.shuffled(rng)) {
                    take(rest, realism.restFrames) // not part of the trial; lets the previous sign end
                    val sloppy = p.copy(bend = p.bend.mapIndexed { i, b ->
                        val sd = if (i == 0) realism.thumbSloppiness else realism.fingerSloppiness
                        (b + rng.nextGaussian() * sd).coerceIn(0.0, 1.0)
                    })
                    val onset = if (p.motion == SimMotion.NONE) 0 else
                        (rng.nextLong(0, realism.maxMotionOnsetMs + 1) / 50).toInt()
                    val frames = take(sloppy.copy(motion = SimMotion.NONE), onset) +
                        take(sloppy, realism.holdFrames - onset)
                    val label = if (p.id.startsWith(NOT_A_SIGN)) NOT_A_SIGN else Sign.valueOf(p.id).csvLabel
                    trials += Trial("sim$u", label, frames, cal)
                }
            }
        }
        return trials
    }

    /** Label of a trial whose hand shape is not one of the 15 signs; the right answer is UNKNOWN. */
    const val NOT_A_SIGN = "NONE"

    /**
     * Still hand shapes outside the sign list, for the reject test (Rev 2.4 R6): one or two fingers away
     * from a real sign, so they test the reject path where it is hardest.
     */
    val NON_SIGN_CODES = listOf("BSBBS", "SSSBB", "BBSBB", "BBBSB", "BBBSS", "SBSBB", "SSSSB", "BHHHB")

    private fun pose(id: String) = Tg1Simulator.DEFAULT_POSES.single { it.id == id }

    private fun Random.nextGaussian(): Double {
        // Box-Muller
        val u1 = nextDouble().coerceAtLeast(1e-12)
        val u2 = nextDouble()
        return kotlin.math.sqrt(-2 * kotlin.math.ln(u1)) * kotlin.math.cos(2 * Math.PI * u2)
    }
}
