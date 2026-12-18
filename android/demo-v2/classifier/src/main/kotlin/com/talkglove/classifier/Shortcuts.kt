package com.talkglove.classifier

/** Things a gesture can do to the sentence instead of adding a word. */
enum class Command(val label: String) {
    FINISH("Finish the sentence"),
    SPEAK("Speak the sentence"),
    UNDO("Undo the last word"),
    CLEAR("Clear the sentence"),
}

/** A shortcut fired: run [command], and first take back the word [trigger] added if [undoTrigger]. */
data class ShortcutFired(val command: Command, val trigger: Sign, val undoTrigger: Boolean)

/**
 * Gesture shortcuts: holding a bound sign steady for [holdFrames] (2 s) runs its command. The sign
 * itself commits first after its usual 300-700 ms hold, so the fired event says to take that word back.
 */
class ShortcutDetector(var bindings: Map<Command, Sign> = DEFAULTS, private val holdFrames: Int = 40) {
    private var held: Sign? = null
    private var count = 0
    private var committedNow = false
    private var fired = false

    /** The command being held toward and how far along, 0..1, or null. */
    var progress: Pair<Command, Double>? = null
        private set

    fun reset() { held = null; count = 0; committedNow = false; fired = false; progress = null }

    fun onRecognition(r: Recognition): ShortcutFired? {
        val s = r.stable
        if (s != held) { held = s; count = 0; committedNow = false; fired = false }
        if (s == null) { progress = null; return null }
        count++
        if (r.committed == s) committedNow = true
        val command = bindings.entries.firstOrNull { it.value == s }?.key
        if (command == null || fired) { progress = null; return null }
        // The stable sign was already held for its commit time before it became stable.
        progress = command to (count.toDouble() / holdFrames).coerceAtMost(1.0)
        if (count < holdFrames) return null
        fired = true
        progress = null
        return ShortcutFired(command, s, committedNow)
    }

    companion object {
        /** Hold a fist (A) for 2 s to finish the sentence. The CLEAR wave clears it, as always. */
        val DEFAULTS: Map<Command, Sign> = mapOf(Command.FINISH to Sign.A)
    }
}
