package com.talkglove.tg1

/** One recorded frame with its label, as `tools/collect.py` writes it. */
data class LabeledFrame(val user: String, val sign: String, val rep: Int, val frame: Tg1Frame)

/**
 * CSV in the same layout as `tools/collect.py`, so phone recordings go straight into
 * `tools/analyze.py` and `tools/recognize.py`:
 *
 * `user,sign,rep,seq,uptime_ms,thumb,index,middle,ring,little,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`
 *
 * Calibration recordings use the labels `CAL_FLAT` and `CAL_FIST`.
 */
object Tg1Csv {
    val HEADER: List<String> = listOf(
        "user", "sign", "rep",
        "seq", "uptime_ms", "thumb", "index", "middle", "ring", "little",
        "ax_mg", "ay_mg", "az_mg", "gx_mdps", "gy_mdps", "gz_mdps",
    )
    const val CAL_FLAT = "CAL_FLAT"
    const val CAL_FIST = "CAL_FIST"

    fun write(rows: List<LabeledFrame>, out: Appendable) {
        out.append(HEADER.joinToString(",")).append("\r\n")
        for (r in rows) {
            out.append(field(r.user)).append(',').append(field(r.sign)).append(',').append(r.rep.toString())
            out.append(',').append(r.frame.toLine().removePrefix(Tg1Protocol.HEADER + ","))
            out.append("\r\n")
        }
    }

    fun toCsv(rows: List<LabeledFrame>): String = buildString { write(rows, this) }

    /** Quotes a text field only when it needs it (RFC 4180). */
    private fun field(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
