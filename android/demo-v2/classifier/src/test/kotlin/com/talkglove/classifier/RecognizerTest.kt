package com.talkglove.classifier

import com.talkglove.tg1.SimPose
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1ParseResult
import com.talkglove.tg1.Tg1Parser
import com.talkglove.tg1.Tg1Simulator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.math.roundToInt
import kotlin.test.assertTrue

class RecognizerTest {

    private fun frames(sim: Tg1Simulator, n: Int): List<Tg1Frame> =
        List(n) { (Tg1Parser.parse(sim.nextLine()!!) as Tg1ParseResult.Ok).frame }

    private fun pose(id: String): SimPose = Tg1Simulator.DEFAULT_POSES.single { it.id == id }

    /** Calibrates the way the Calibrate screen does: 2 s flat, then 2 s fist. */
    private fun calibrate(sim: Tg1Simulator): FlexCalibration {
        sim.fixedPose = pose("FIVE")
        val flat = frames(sim, 40)
        sim.fixedPose = pose("FIST")
        val fist = frames(sim, 40)
        return FlexCalibration.fromCaptures(flat, fist)
    }

    @Test
    fun `every sign in the simulator is recognised and committed exactly once`() {
        val expected = Sign.entries.map { it.name } + "FIST"
        for (id in expected) {
            val sim = Tg1Simulator(seed = id.hashCode().toLong())
            val recognizer = Recognizer(calibrate(sim))
            sim.fixedPose = pose(id)
            val out = frames(sim, 60).map(recognizer::onFrame)
            val want = if (id == "FIST") Sign.A else Sign.valueOf(id)
            assertEquals(listOf(want), out.mapNotNull { it.committed }, "pose $id")
            assertEquals(want, out.last().stable, "pose $id")
        }
    }

    @Test
    fun `B, 5 and A wait for motion before committing`() {
        val sim = Tg1Simulator(seed = 9)
        val recognizer = Recognizer(calibrate(sim))
        sim.fixedPose = pose("HELLO")
        val out = frames(sim, 60).map(recognizer::onFrame)
        // The hand is in the B shape from the first frame, but B is never committed: motion shows first.
        assertFalse(out.any { it.committed == Sign.B })
        assertTrue(out.any { it.committed == Sign.HELLO })
    }

    @Test
    fun `cycling through every pose commits each sign in order`() {
        val sim = Tg1Simulator(seed = 21)
        val recognizer = Recognizer(calibrate(sim))
        sim.fixedPose = null
        // Restart the cycle so poses run in DEFAULT_POSES order: 3 s each.
        val fresh = Tg1Simulator(seed = 22)
        val committed = frames(fresh, Tg1Simulator.DEFAULT_POSES.size * 60).mapNotNull { recognizer.onFrame(it).committed }
        val want = Tg1Simulator.DEFAULT_POSES.map { if (it.id == "FIST") Sign.A else Sign.valueOf(it.id) }
        assertEquals(want, committed)
    }

    @Test
    fun `a moving open hand with an unclear thumb is still HELLO`() {
        val recognizer = Recognizer(FlexCalibration(List(5) { 300 }, List(5) { 100 }))
        val out = List(30) { i ->
            val ay = -1000 + (300 * kotlin.math.sin(2 * Math.PI * i / 20)).toInt()
            recognizer.onFrame(Tg1Frame(i.toLong(), i * 50L, 200, 300, 300, 300, 300, 0, ay, 0, 0, 0, 0))
        }
        assertEquals(listOf(Sign.HELLO), out.mapNotNull { it.committed })
    }

    @Test
    fun `garbage between signs is rejected`() {
        val recognizer = Recognizer(FlexCalibration(List(5) { 300 }, List(5) { 100 }))
        // Every finger a quarter bent (200 counts is a quarter of the way from 300 to 100 in sensor
        // resistance): closer to nothing than 1.0 away from 5 (distance 1.25).
        val r = recognizer.onFrame(Tg1Frame(0, 0, 200, 200, 200, 200, 200, 0, -1000, 0, 0, 0, 0))
        assertNull(r.raw)
        assertFalse(r.shape.accepted)
    }
}

class ShapeMatcherTest {
    @Test
    fun `exact codes match with distance zero`() {
        for (shape in Shape.entries) {
            val m = ShapeMatcher.match(shape.levels)
            assertEquals(shape, m.best)
            assertEquals(0.0, m.distance)
            assertTrue(m.accepted)
        }
    }

    @Test
    fun `half-bent thumb between B and 5 is rejected but still an open hand`() {
        val m = ShapeMatcher.match(doubleArrayOf(0.5, 0.0, 0.0, 0.0, 0.0))
        assertFalse(m.accepted)
        assertEquals(0.0, m.margin, 1e-9)
        assertTrue(m.isOpenHand)
        assertFalse(m.isFist)
    }

    @Test
    fun `open hand and fist families ignore the thumb but not the fingers`() {
        assertTrue(ShapeMatcher.match(Shape.A.levels).isFist)
        assertTrue(ShapeMatcher.match(Shape.FIST.levels).isFist)
        assertTrue(ShapeMatcher.match(Shape.B.levels).isOpenHand)
        assertFalse(ShapeMatcher.match(Shape.F.levels).isOpenHand)
        assertFalse(ShapeMatcher.match(Shape.I.levels).isFist)
    }

    @Test
    fun `thresholds match tools recognize py`() {
        assertEquals(1.0, ShapeMatcher.REJECT_DIST)
        assertEquals(0.3, ShapeMatcher.REJECT_MARGIN)
        // recognize.py codes, unchanged
        val py = mapOf(
            "I" to "BBBBS", "L" to "SSBBB", "W" to "BSSSB", "Y" to "SBBBS", "I_LOVE_YOU" to "SSBBS",
            "V" to "BSSBB", "A" to "SBBBB", "C" to "HHHHH", "D" to "HSBBB", "F" to "HHSSS",
            "B" to "BSSSS", "FIVE" to "SSSSS",
        )
        for ((name, code) in py) assertEquals(code, Shape.valueOf(name).code)
    }
}

class FlexCalibrationTest {
    private fun frame(vararg flex: Int) = Tg1Frame(0, 0, flex[0], flex[1], flex[2], flex[3], flex[4], 0, 0, 0, 0, 0, 0)

    @Test
    fun `bending lowers counts so a lower count means more bend`() {
        val cal = FlexCalibration(listOf(300, 290, 290, 290, 290), listOf(100, 90, 90, 90, 90), BendScale.COUNTS)
        val n = cal.normalize(frame(300, 190, 90, 40, 350))
        assertEquals(listOf(0.0, 0.5, 1.0, 1.0, 0.0), n.toList())
    }

    @Test
    fun `half the sensor's resistance change reads as half bent`() {
        // 25 k flat, 100 k bent, 62.5 k halfway: counts 292, 93 and 141 through the 10 k divider.
        fun counts(ohms: Double) = (1023 * 10_000.0 / (ohms + 10_000.0)).roundToInt()
        val flat = counts(25_000.0); val fist = counts(100_000.0); val half = counts(62_500.0)
        val cal = FlexCalibration(List(5) { flat }, List(5) { fist })
        val bend = cal.normalize(frame(half, half, half, half, half))[1]
        assertEquals(0.5, bend, 0.02)
        // The same reading on the count scale looks three quarters bent.
        val onCounts = FlexCalibration(List(5) { flat }, List(5) { fist }, BendScale.COUNTS).normalize(frame(half, half, half, half, half))[1]
        assertTrue(onCounts > 0.7)
    }

    @Test
    fun `flags fingers that barely move`() {
        val cal = FlexCalibration(listOf(300, 290, 290, 290, 290), listOf(100, 270, 90, 90, 60))
        val issues = cal.issues()
        assertTrue(issues.any { it.fatal && it.finger.name == "INDEX" })
        assertTrue(issues.any { !it.fatal && it.finger.name == "LITTLE" }) // 60 is below the 72 envelope
        assertFalse(cal.isUsable)
        assertTrue(FlexCalibration.DEFAULT.isUsable)
    }

    @Test
    fun `averages captured frames`() {
        assertEquals(listOf(295, 200, 100, 150, 250), FlexCalibration.meanCounts(listOf(frame(290, 200, 100, 150, 250), frame(300, 200, 100, 150, 250))))
    }
}

class StableSignFilterTest {
    @Test
    fun `blips do not commit and repeats need a break`() {
        val f = StableSignFilter(RecognizerParams(stableFrames = 3, stillOpenOrFistFrames = 5))
        val seq = listOf(Sign.L, Sign.L, Sign.V, Sign.L, Sign.L, Sign.L, Sign.L, null, null, null, Sign.L, Sign.L, Sign.L)
        val committed = seq.map { f.onRaw(it).second }
        assertEquals(listOf(Sign.L, Sign.L), committed.filterNotNull())
        assertEquals(5, committed.indexOfFirst { it != null }) // the 3rd L in a row
    }

    @Test
    fun `still B needs the longer hold`() {
        val f = StableSignFilter(RecognizerParams(stableFrames = 3, stillOpenOrFistFrames = 5))
        val committed = List(6) { f.onRaw(Sign.B).second }
        assertEquals(4, committed.indexOfFirst { it != null })
    }
}

class MotionFeaturesTest {
    private fun frames(gx: (Int) -> Int = { 0 }, gz: (Int) -> Int = { 0 }, ay: (Int) -> Int = { -1000 }) =
        List(20) { Tg1Frame(it.toLong(), it * 50L, 293, 293, 293, 293, 293, 0, ay(it), 0, gx(it), 0, gz(it)) }

    private val cfg = MotionConfig()
    private fun sine(amp: Int) = { i: Int -> (amp * kotlin.math.sin(2 * Math.PI * i / 20)).toInt() }

    @Test
    fun `classifies still, nod, wave and moving`() {
        assertEquals(Motion.STILL, MotionFeatures.of(frames()).classify(cfg))
        assertEquals(Motion.NOD, MotionFeatures.of(frames(gx = sine(100_000))).classify(cfg))
        assertEquals(Motion.WAVE, MotionFeatures.of(frames(gz = sine(100_000))).classify(cfg))
        assertEquals(Motion.MOVING, MotionFeatures.of(frames(ay = { -1000 + sine(300)(it) })).classify(cfg))
        // Strong rotation on two axes at once is neither a clean nod nor a clean wave.
        assertEquals(Motion.MOVING, MotionFeatures.of(frames(gx = sine(100_000), gz = sine(100_000))).classify(cfg))
    }

    @Test
    fun `a constant gyro offset is not motion`() {
        // 40 deg/s of bias on every axis is above the 30 deg/s moving threshold if read raw.
        assertEquals(Motion.STILL, MotionFeatures.of(frames(gx = { 40_000 }, gz = { -40_000 })).classify(cfg))
        assertEquals(Motion.NOD, MotionFeatures.of(frames(gx = { 40_000 + sine(100_000)(it) }, gz = { -40_000 })).classify(cfg))
    }

    @Test
    fun `hand movement is judged with gravity removed, whatever the orientation`() {
        // A 300 mg push along gravity, and one at right angles to it (|a| hardly changes): both are MOVING.
        val along = List(20) { i -> Tg1Frame(i.toLong(), i * 50L, 293, 293, 293, 293, 293, 0, -1000 + sine(300)(i), 0, 0, 0, 0) }
        val across = List(20) { i -> Tg1Frame(i.toLong(), i * 50L, 293, 293, 293, 293, 293, 0, -1000, sine(300)(i), 0, 0, 0) }
        assertEquals(Motion.MOVING, MotionFeatures.of(along).classify(cfg))
        assertEquals(Motion.MOVING, MotionFeatures.of(across).classify(cfg))
        // A still hand tilted to a new angle has a constant |a|: not moving.
        val tilted = List(20) { i -> Tg1Frame(i.toLong(), i * 50L, 293, 293, 293, 293, 293, 600, -800, 0, 0, 0, 0) }
        assertEquals(Motion.STILL, MotionFeatures.of(tilted).classify(cfg))
    }
}
