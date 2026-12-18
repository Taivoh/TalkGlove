package com.talkglove.classifier

/**
 * Hand shapes as S/H/B codes (straight, half, bent) in thumb..little order, from docs/SIGN_VOCABULARY.md
 * and tools/recognize.py. FIST is a shape, not a sign: it becomes A when still and YES when nodding.
 */
enum class Shape(val code: String) {
    I("BBBBS"), L("SSBBB"), W("BSSSB"), Y("SBBBS"), I_LOVE_YOU("SSBBS"), V("BSSBB"),
    A("SBBBB"), C("HHHHH"), D("HSBBB"), F("HHSSS"),
    B("BSSSS"), FIVE("SSSSS"), FIST("BBBBB");

    val levels: DoubleArray = DoubleArray(5) { codeLevel(code[it]) }
}

/** S = straight 0.0, H = half 0.5, B = bent 1.0, as in tools/recognize.py. */
private fun codeLevel(c: Char): Double = when (c) {
    'S' -> 0.0
    'H' -> 0.5
    'B' -> 1.0
    else -> error("bad code char $c")
}

/** The 15 output signs. [spoken] is what text-to-speech says; CLEAR is a command and is never spoken. */
enum class Sign(val label: String, val spoken: String?) {
    I("I", "I"),
    L("L", "L"),
    W("W", "W"),
    Y("Y", "Y"),
    I_LOVE_YOU("I LOVE YOU", "I love you"),
    V("V", "V"),
    A("A", "A"),
    C("C", "C"),
    D("D", "D"),
    F("F", "F"),
    B("B", "B"),
    FIVE("5", "five"),
    YES("YES", "yes"),
    HELLO("HELLO", "hello"),
    CLEAR("CLEAR", null);

    /** The label spelling used in CSV recordings and tools/recognize.py. */
    val csvLabel: String
        get() = when (this) {
            I_LOVE_YOU -> "ILOVEYOU"
            else -> label
        }

    companion object {
        /** CSV label for "no sign" (the reject class). */
        const val UNKNOWN_LABEL = "UNKNOWN"

        fun fromCsvLabel(label: String): Sign? = entries.firstOrNull { it.csvLabel.equals(label, ignoreCase = true) }

        /** The sign a still hand in this shape means. */
        fun forStillShape(shape: Shape): Sign = when (shape) {
            Shape.FIST -> A
            else -> valueOf(shape.name)
        }
    }
}
