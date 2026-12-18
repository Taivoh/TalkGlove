package com.talkglove.tg1

sealed interface Tg1ParseResult {
    data class Ok(val frame: Tg1Frame) : Tg1ParseResult
    data class Error(val reason: Reason, val detail: String = "") : Tg1ParseResult

    enum class Reason {
        EMPTY,
        TOO_LONG,
        BAD_HEADER,
        WRONG_FIELD_COUNT,
        NOT_A_NUMBER,
        OUT_OF_RANGE,
    }
}

/**
 * Strict TG1 line parser. Accepts one line with or without its CR/LF terminator. Anything that does not
 * match the 14-field format exactly is rejected with a reason so the monitor can count it.
 *
 * The flex envelope (72-384) is NOT enforced here: an out-of-envelope count is a valid frame that points
 * at a wiring or sensor problem, and the monitor shows it separately.
 */
object Tg1Parser {

    fun parse(rawLine: String): Tg1ParseResult {
        val line = rawLine.trimEnd('\r', '\n')
        if (line.isEmpty()) return error(Tg1ParseResult.Reason.EMPTY)
        if (line.length > Tg1Protocol.MAX_LINE_BYTES) {
            return error(Tg1ParseResult.Reason.TOO_LONG, "${line.length} chars")
        }

        val parts = line.split(',')
        if (parts[0] != Tg1Protocol.HEADER) {
            return error(Tg1ParseResult.Reason.BAD_HEADER, parts[0].take(8))
        }
        if (parts.size != Tg1Protocol.FIELD_COUNT) {
            return error(Tg1ParseResult.Reason.WRONG_FIELD_COUNT, "${parts.size} fields")
        }

        val values = LongArray(Tg1Protocol.FIELD_COUNT - 1)
        for (i in 1 until parts.size) {
            values[i - 1] = parseDecimal(parts[i])
                ?: return error(Tg1ParseResult.Reason.NOT_A_NUMBER, Tg1Protocol.FIELD_NAMES[i])
        }

        // sequence, uptime_ms: uint32
        for (i in 0..1) {
            if (values[i] !in 0..Tg1Protocol.UINT32_MAX) return outOfRange(i, values[i])
        }
        // five flex channels: 10-bit ADC
        for (i in 2..6) {
            if (values[i] !in 0..Tg1Protocol.ADC_MAX.toLong()) return outOfRange(i, values[i])
        }
        // accel
        for (i in 7..9) {
            if (kotlin.math.abs(values[i]) > Tg1Protocol.ACCEL_LIMIT_MG) return outOfRange(i, values[i])
        }
        // gyro
        for (i in 10..12) {
            if (kotlin.math.abs(values[i]) > Tg1Protocol.GYRO_LIMIT_MDPS) return outOfRange(i, values[i])
        }

        return Tg1ParseResult.Ok(
            Tg1Frame(
                sequence = values[0],
                uptimeMs = values[1],
                thumb = values[2].toInt(),
                index = values[3].toInt(),
                middle = values[4].toInt(),
                ring = values[5].toInt(),
                little = values[6].toInt(),
                axMg = values[7].toInt(),
                ayMg = values[8].toInt(),
                azMg = values[9].toInt(),
                gxMdps = values[10].toInt(),
                gyMdps = values[11].toInt(),
                gzMdps = values[12].toInt(),
            )
        )
    }

    /** Plain decimal integer: optional '-', 1-11 ASCII digits. No spaces, '+', hex or exponents. */
    private fun parseDecimal(s: String): Long? {
        if (s.isEmpty() || s.length > 12) return null
        val start = if (s[0] == '-') 1 else 0
        if (start == s.length) return null
        for (i in start until s.length) if (s[i] !in '0'..'9') return null
        return s.toLongOrNull()
    }

    private fun error(reason: Tg1ParseResult.Reason, detail: String = "") = Tg1ParseResult.Error(reason, detail)

    private fun outOfRange(valueIndex: Int, value: Long) =
        error(Tg1ParseResult.Reason.OUT_OF_RANGE, "${Tg1Protocol.FIELD_NAMES[valueIndex + 1]}=$value")
}
