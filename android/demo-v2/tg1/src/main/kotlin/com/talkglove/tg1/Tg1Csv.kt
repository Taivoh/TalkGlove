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

    /**
     * Reads a CSV written by [write] or by tools/collect.py. Columns are found by header name, so extra
     * columns (like collect.py's host_time_s in check_stream output) are ignored. Bad rows are skipped.
     */
    fun read(text: String): List<LabeledFrame> {
        val lines = text.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return emptyList()
        val header = splitRow(lines[0]).map { it.trim().removePrefix("\uFEFF") }
        val col = HEADER.associateWith { name -> header.indexOf(name) }
        require(col.values.none { it < 0 }) { "missing columns: ${col.filterValues { it < 0 }.keys}" }
        return lines.drop(1).mapNotNull { line ->
            val f = splitRow(line)
            fun n(name: String) = f.getOrNull(col.getValue(name))?.trim()?.toLongOrNull()
            val frame = Tg1Frame(
                sequence = n("seq") ?: return@mapNotNull null,
                uptimeMs = n("uptime_ms") ?: return@mapNotNull null,
                thumb = n("thumb")?.toInt() ?: return@mapNotNull null,
                index = n("index")?.toInt() ?: return@mapNotNull null,
                middle = n("middle")?.toInt() ?: return@mapNotNull null,
                ring = n("ring")?.toInt() ?: return@mapNotNull null,
                little = n("little")?.toInt() ?: return@mapNotNull null,
                axMg = n("ax_mg")?.toInt() ?: return@mapNotNull null,
                ayMg = n("ay_mg")?.toInt() ?: return@mapNotNull null,
                azMg = n("az_mg")?.toInt() ?: return@mapNotNull null,
                gxMdps = n("gx_mdps")?.toInt() ?: return@mapNotNull null,
                gyMdps = n("gy_mdps")?.toInt() ?: return@mapNotNull null,
                gzMdps = n("gz_mdps")?.toInt() ?: return@mapNotNull null,
            )
            LabeledFrame(
                user = f.getOrNull(col.getValue("user")) ?: return@mapNotNull null,
                sign = f.getOrNull(col.getValue("sign")) ?: return@mapNotNull null,
                rep = n("rep")?.toInt() ?: return@mapNotNull null,
                frame = frame,
            )
        }
    }

    /** Splits one CSV row, honouring double-quoted fields. */
    private fun splitRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                quoted && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { cur.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> { out += cur.toString(); cur.setLength(0) }
                else -> cur.append(c)
            }
            i++
        }
        out += cur.toString()
        return out
    }

    /** Quotes a text field only when it needs it (RFC 4180). */
    private fun field(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
