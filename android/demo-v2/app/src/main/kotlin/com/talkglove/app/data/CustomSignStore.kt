package com.talkglove.app.data

import android.content.Context
import com.talkglove.classifier.CustomSign
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Recorded custom signs. Stored as calibrated bend (0..1 per finger), so one recording works for
 * every person whose own calibration is saved.
 */
class CustomSignStore(context: Context) {
    private val prefs = context.getSharedPreferences("custom_signs", Context.MODE_PRIVATE)
    private val _signs = MutableStateFlow(load())
    val signs: StateFlow<List<CustomSign>> = _signs.asStateFlow()

    /** Adds or replaces the sign with this word. */
    fun save(sign: CustomSign) = store(_signs.value.filterNot { it.word.equals(sign.word, ignoreCase = true) } + sign)

    fun delete(word: String) = store(_signs.value.filterNot { it.word == word })

    private fun store(list: List<CustomSign>) {
        prefs.edit().putString(KEY, list.joinToString("\n") { s ->
            s.word + "|" + s.levels.joinToString(",") { String.format(Locale.US, "%.3f", it) }
        }).apply()
        _signs.value = list
    }

    private fun load(): List<CustomSign> = prefs.getString(KEY, null).orEmpty().lines().mapNotNull { line ->
        val word = line.substringBefore('|', "")
        val levels = line.substringAfter('|', "").split(',').mapNotNull { it.toDoubleOrNull() }
        if (word.isNotBlank() && levels.size == 5) CustomSign(word, levels) else null
    }

    companion object {
        private const val KEY = "signs"

        /** Words show on screen and are spoken: letters, digits, spaces and simple punctuation. */
        fun cleanWord(word: String): String =
            word.trim().filter { it.isLetterOrDigit() || it in " '-?!" }.replace(Regex(" +"), " ").take(24)
    }
}
