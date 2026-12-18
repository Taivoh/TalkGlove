@file:JvmName("EvaluateMain")

package com.talkglove.classifier.eval

import com.talkglove.tg1.Tg1Csv
import java.io.File

/**
 * Accuracy report on the command line.
 *
 *   ./gradlew :classifier:evaluate                                  simulated wearers
 *   ./gradlew :classifier:evaluate --args="../../data/session1.csv"  real recordings
 *   ./gradlew :classifier:evaluate --args="--tg1 glove.tg1 labels.csv" virtual_nano output (firmware in the loop)
 *   ./gradlew :classifier:evaluate --args="--compare"               app vs Rev 2.4 dead-zone recognizer
 */
fun main(args: Array<String>) {
    if (args.firstOrNull() == "--compare") {
        val users = args.getOrNull(1)?.toInt() ?: 30
        print(MethodComparison.render(SimulatedTrials.generate(users = users, repsPerSign = 5, nonSignCodes = SimulatedTrials.NON_SIGN_CODES)))
        return
    }
    val trials = if (args.firstOrNull() == "--tg1") {
        require(args.size == 3) { "usage: --tg1 <glove.tg1> <labels.csv>" }
        val log = FirmwareLog.parse(File(args[1]).readText(Charsets.ISO_8859_1), File(args[2]).readText())
        val c = log.diagnostics.session
        println("Firmware stream: ${log.lines} lines, ${c.good} parsed, ${c.bad} rejected ${c.badByReason}, ${c.lost} lost, " +
            "${c.outOfEnvelope} outside 72-384.\n")
        log.trials()
    } else if (args.isEmpty()) {
        println("No CSV given: simulating 30 wearers x 5 reps of every sign.\n")
        SimulatedTrials.generate(users = 30, repsPerSign = 5)
    } else {
        val rows = args.flatMap { path ->
            val f = File(path)
            require(f.isFile) { "not a file: ${f.absolutePath}" }
            Tg1Csv.read(f.readText())
        }
        println("Read ${rows.size} frames from ${args.size} file(s).\n")
        RecordedTrials.fromRows(rows)
    }
    print(Report(Evaluation.run(trials)).render())
}
