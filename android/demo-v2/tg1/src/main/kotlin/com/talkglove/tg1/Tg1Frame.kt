package com.talkglove.tg1

enum class Finger(val label: String) {
    THUMB("Thumb"), INDEX("Index"), MIDDLE("Middle"), RING("Ring"), LITTLE("Little")
}

/** One parsed TG1 frame. Flex values are raw ADC counts; accel in milli-g; gyro in milli-deg/s. */
data class Tg1Frame(
    val sequence: Long,
    val uptimeMs: Long,
    val thumb: Int,
    val index: Int,
    val middle: Int,
    val ring: Int,
    val little: Int,
    val axMg: Int,
    val ayMg: Int,
    val azMg: Int,
    val gxMdps: Int,
    val gyMdps: Int,
    val gzMdps: Int,
) {
    fun flex(finger: Finger): Int = when (finger) {
        Finger.THUMB -> thumb
        Finger.INDEX -> index
        Finger.MIDDLE -> middle
        Finger.RING -> ring
        Finger.LITTLE -> little
    }

    val flexCounts: List<Int> get() = listOf(thumb, index, middle, ring, little)

    /** Fingers whose reading is outside the 72-384 count envelope (wiring fault or bad sensor). */
    val fingersOutOfEnvelope: List<Finger>
        get() = Finger.entries.filterNot { FlexEnvelope.contains(flex(it)) }

    /** Encode exactly as the firmware prints it, without the CR+LF terminator. */
    fun toLine(): String = buildString {
        append(Tg1Protocol.HEADER)
        for (v in longArrayOf(
            sequence, uptimeMs,
            thumb.toLong(), index.toLong(), middle.toLong(), ring.toLong(), little.toLong(),
            axMg.toLong(), ayMg.toLong(), azMg.toLong(), gxMdps.toLong(), gyMdps.toLong(), gzMdps.toLong(),
        )) {
            append(',')
            append(v)
        }
    }
}
