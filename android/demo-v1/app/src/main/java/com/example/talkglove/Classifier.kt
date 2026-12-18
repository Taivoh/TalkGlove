package com.example.talkglove

import kotlin.math.abs

/**
 * Rev 2.4 flex envelope: 5 V ratiometric divider (5 V -> flex -> ADC node -> 10 kOhm -> GND),
 * 10-bit ADC, counts = V / 5 * 1023.
 * Bending raises the flex resistance, so the ADC count FALLS from flat toward bent.
 */
object FlexEnvelope {
    const val MIN_COUNTS = 72    // 0.353 V, fully bent end of the envelope
    const val FLAT_COUNTS = 293  // 1.429 V, nominal flat (25 kOhm)
    const val MAX_COUNTS = 384   // 1.875 V, low-resistance end of the envelope
}

/** Per-finger calibration in ADC counts, order: thumb, index, middle, ring, little. */
data class FlexCalibration(val flat: List<Int>, val bent: List<Int>) {
    init {
        require(flat.size == 5 && bent.size == 5) { "need 5 flat and 5 bent values" }
    }

    companion object {
        /** Used until the user records Flat Hand / Fist; based on the nominal envelope. */
        val DEFAULT = FlexCalibration(
            flat = List(5) { FlexEnvelope.FLAT_COUNTS },
            bent = List(5) { FlexEnvelope.MIN_COUNTS },
        )
    }
}

// Same codes and reject thresholds as tools/recognize.py (S = straight, H = half, B = bent).
private val CODES = linkedMapOf(
    "I" to "BBBBS", "L" to "SSBBB", "W" to "BSSSB", "Y" to "SBBBS", "I LOVE YOU" to "SSBBS",
    "V" to "BSSBB", "A" to "SBBBB", "C" to "HHHHH", "D" to "HSBBB", "F" to "HHSSS",
    "B" to "BSSSS", "5 (OPEN HAND)" to "SSSSS",
)
private val LEVEL = mapOf('S' to 0.0, 'H' to 0.5, 'B' to 1.0)
private const val REJECT_DIST = 1.0
private const val REJECT_MARGIN = 0.3

// Motion gestures (IMU in mg / mdps).
private const val YES_GY_MDPS = 40_000
private const val CLEAR_GZ_MDPS = 60_000
private const val HELLO_AX_MG = 400
private const val OPEN_MAX = 0.25  // every finger at most this bent = open hand
private const val FIST_MIN = 0.75  // every finger at least this bent = fist

/** 0.0 = flat, 1.0 = bent, per finger, clamped. */
fun normalise(p: Tg1Packet, cal: FlexCalibration): List<Double> {
    val counts = listOf(p.thumb, p.index, p.middle, p.ring, p.little)
    return counts.indices.map { f ->
        val span = (cal.flat[f] - cal.bent[f]).toDouble()
        if (span == 0.0) 0.0 else ((cal.flat[f] - counts[f]) / span).coerceIn(0.0, 1.0)
    }
}

fun classify(p: Tg1Packet, cal: FlexCalibration = FlexCalibration.DEFAULT): String {
    val n = normalise(p, cal)

    if (n.all { it >= FIST_MIN } && abs(p.gy) > YES_GY_MDPS) return "YES"
    if (n.all { it <= OPEN_MAX }) {
        if (abs(p.gz) > CLEAR_GZ_MDPS) return "CLEAR TEXT"
        if (abs(p.ax) > HELLO_AX_MG) return "HELLO"
    }

    val ranked = CODES.map { (sign, code) ->
        sign to code.indices.sumOf { abs(n[it] - LEVEL.getValue(code[it])) }
    }.sortedBy { it.second }
    val (best, d1) = ranked[0]
    val d2 = ranked[1].second
    return if (d1 > REJECT_DIST || d2 - d1 < REJECT_MARGIN) "UNKNOWN" else best
}
