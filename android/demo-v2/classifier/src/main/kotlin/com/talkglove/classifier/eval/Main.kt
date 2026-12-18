@file:JvmName("EvaluateMain")

package com.talkglove.classifier.eval

import com.talkglove.tg1.Tg1Csv
import java.io.File

/**
 * Accuracy report on the command line.
 *
 *   ./gradlew :classifier:evaluate                                  simulated wearers
 *   ./gradlew :classifier:evaluate --args="../../data/session1.csv"  real recordings
 */
fun main(args: Array<String>) {
    val trials = if (args.isEmpty()) {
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
