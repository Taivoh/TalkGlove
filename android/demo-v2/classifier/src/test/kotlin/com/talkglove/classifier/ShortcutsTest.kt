package com.talkglove.classifier

import com.talkglove.tg1.Tg1Frame
import kotlin.test.Test
import kotlin.test.assertEquals

class ShortcutsTest {
    private val cal = FlexCalibration(List(5) { 300 }, List(5) { 100 }, BendScale.COUNTS)
    private fun still(vararg flex: Int) = Tg1Frame(0, 0, flex[0], flex[1], flex[2], flex[3], flex[4], 0, -1000, 0, 0, 0, 0)
    private val a = still(300, 100, 100, 100, 100)
    private val l = still(300, 300, 100, 100, 100)

    private fun run(frames: List<Tg1Frame>, bindings: Map<Command, Sign> = ShortcutDetector.DEFAULTS): List<ShortcutFired> {
        val rec = Recognizer(cal)
        val d = ShortcutDetector(bindings)
        return frames.mapNotNull { d.onRecognition(rec.onFrame(it)) }
    }

    @Test
    fun `holding the bound sign 2 s fires once and takes back its word`() {
        assertEquals(listOf(ShortcutFired(Command.FINISH, Sign.A, undoTrigger = true)), run(List(120) { a }))
    }

    @Test
    fun `a short hold only types the sign`() {
        assertEquals(emptyList(), run(List(30) { a } + List(30) { l }))
    }

    @Test
    fun `unbound signs never fire`() {
        assertEquals(emptyList(), run(List(120) { l }))
        assertEquals(Command.UNDO, run(List(120) { l }, mapOf(Command.UNDO to Sign.L)).single().command)
    }
}
