package com.talkglove.app.data

import com.talkglove.tg1.Tg1Frame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Keeps the last [capacity] frames from whatever source is streaming, for the replay timeline. */
class SessionRecorder(repository: GloveRepository, scope: CoroutineScope, private val capacity: Int = 10 * 60 * 20) {
    private val buffer = ArrayDeque<Tg1Frame>()

    init {
        scope.launch {
            repository.frames.collect { f ->
                synchronized(buffer) {
                    buffer.addLast(f)
                    if (buffer.size > capacity) buffer.removeFirst()
                }
            }
        }
    }

    fun snapshot(): List<Tg1Frame> = synchronized(buffer) { buffer.toList() }
}
