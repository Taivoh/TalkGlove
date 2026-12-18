package com.talkglove.app.data

import kotlinx.coroutines.flow.Flow

enum class SourceKind(val label: String) {
    SIMULATOR("Simulator"),
    HC05("HC-05"),
    REPLAY("Recording"),
}

/**
 * Anything that produces raw TG1 lines. The simulator and the HC-05 link both emit plain text lines,
 * so every frame goes through the same parser and diagnostics, whatever its source.
 */
interface GloveSource {
    val kind: SourceKind

    /** Cold flow of lines without CR/LF. Collecting starts the stream; cancelling stops it. */
    fun lines(): Flow<String>
}
