package com.talkglove.classifier.eval

import com.talkglove.tg1.DiagnosticsSnapshot
import com.talkglove.tg1.LabeledFrame
import com.talkglove.tg1.LinkDiagnostics
import com.talkglove.tg1.Tg1ParseResult
import com.talkglove.tg1.Tg1Parser
import com.talkglove.tg1.Tg1Protocol

/**
 * Output of simulation/host/virtual_nano: the raw HC-05 byte stream from the real firmware, plus a
 * seq,label,rep file saying what the simulated hand was doing. Every line goes through the app's own
 * TG1 parser and link diagnostics, so this checks firmware and app against each other.
 */
class FirmwareLog(val frames: List<LabeledFrame>, val diagnostics: DiagnosticsSnapshot, val lines: Int) {

    fun trials(): List<Trial> = RecordedTrials.fromRows(frames.filter { it.sign != "BOOT" && it.sign != "REST" })

    companion object {
        fun parse(tg1: String, labels: String, user: String = "virtual"): FirmwareLog {
            val label = labels.lineSequence().drop(1).filter { it.isNotBlank() }.associate { row ->
                val (seq, sign, rep) = row.trim().split(',')
                seq.toLong() to (sign to rep.toInt())
            }
            val diag = LinkDiagnostics()
            val out = mutableListOf<LabeledFrame>()
            var lines = 0
            // Split on LF only, so a stray CR inside a line would reach the parser, as on the phone.
            for (raw in tg1.split('\n')) {
                if (raw.isEmpty()) continue
                lines++
                val r = Tg1Parser.parse(raw)
                val now = lines * Tg1Protocol.PERIOD_MS
                diag.onLine(r, now)
                if (r is Tg1ParseResult.Ok) {
                    val (sign, rep) = label[r.frame.sequence] ?: continue
                    out += LabeledFrame(user, sign, rep, r.frame)
                }
            }
            return FirmwareLog(out, diag.snapshot(lines * Tg1Protocol.PERIOD_MS), lines)
        }
    }
}
