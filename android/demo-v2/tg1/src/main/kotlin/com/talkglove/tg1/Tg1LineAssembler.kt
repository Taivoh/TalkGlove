package com.talkglove.tg1

/**
 * Splits a raw serial byte stream (HC-05 SPP) into TG1 lines. Bytes can arrive in any chunking: a line
 * may span several reads and one read may hold several lines. CR+LF and bare LF both end a line.
 * A runaway line (lost newline, noise) is capped, so memory stays bounded and the parser rejects it.
 */
class Tg1LineAssembler(private val maxLineChars: Int = 256) {
    private val line = StringBuilder(maxLineChars)

    /** Feeds [length] bytes from [buf] and calls [onLine] for each complete line, without CR/LF. */
    inline fun feed(buf: ByteArray, length: Int = buf.size, onLine: (String) -> Unit) {
        for (i in 0 until length) {
            val line = accept(buf[i])
            if (line != null) onLine(line)
        }
    }

    /** Adds one byte; returns the finished line when [b] is a newline. */
    fun accept(b: Byte): String? {
        val c = (b.toInt() and 0xFF).toChar()
        if (c == '\n') {
            val out = line.toString().trimEnd('\r')
            line.setLength(0)
            return out
        }
        // Past the cap the rest of the line is dropped; the parser then rejects it as TOO_LONG.
        if (line.length < maxLineChars) line.append(c)
        return null
    }
}
