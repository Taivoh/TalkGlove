package com.talkglove.app.data

import android.content.Context
import com.talkglove.classifier.FlexCalibration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * People who wear the glove, each with their own per-finger calibration in raw counts, so teammates
 * and visitors can switch without calibrating again. Survives app restarts.
 *
 * [calibration] is always the active person's, so screens that only need the calibration ignore
 * profiles entirely.
 */
class CalibrationStore(context: Context) {
    private val prefs = context.getSharedPreferences("calibration", Context.MODE_PRIVATE)

    private val _profiles = MutableStateFlow(loadProfiles())
    val profiles: StateFlow<List<String>> = _profiles.asStateFlow()

    private val _active = MutableStateFlow(prefs.getString(KEY_ACTIVE, null)?.takeIf { it in _profiles.value } ?: _profiles.value.first())
    val active: StateFlow<String> = _active.asStateFlow()

    private val _calibration = MutableStateFlow(load(_active.value))
    val calibration: StateFlow<FlexCalibration?> = _calibration.asStateFlow()

    /** The saved calibration, or the nominal default when nothing has been recorded yet. */
    val effective: FlexCalibration get() = _calibration.value ?: FlexCalibration.DEFAULT

    /** Saves [cal] for the active person. */
    fun save(cal: FlexCalibration) {
        val p = _active.value
        prefs.edit()
            .putString(flatKey(p), cal.flat.joinToString(","))
            .putString(fistKey(p), cal.fist.joinToString(","))
            .apply()
        _calibration.value = cal
    }

    /** Forgets the active person's calibration. */
    fun clear() {
        val p = _active.value
        prefs.edit().remove(flatKey(p)).remove(fistKey(p)).apply()
        _calibration.value = null
    }

    fun isCalibrated(name: String): Boolean = load(name) != null

    fun select(name: String) {
        if (name !in _profiles.value) return
        prefs.edit().putString(KEY_ACTIVE, name).apply()
        _active.value = name
        _calibration.value = load(name)
    }

    /** Adds a person and makes them active. Returns false for an empty or taken name. */
    fun add(name: String): Boolean {
        val clean = cleanName(name)
        if (clean.isEmpty() || _profiles.value.any { it.equals(clean, ignoreCase = true) }) return false
        storeProfiles(_profiles.value + clean)
        select(clean)
        return true
    }

    fun rename(from: String, to: String): Boolean {
        val clean = cleanName(to)
        if (from !in _profiles.value || clean.isEmpty() || _profiles.value.any { it != from && it.equals(clean, ignoreCase = true) }) return false
        val old = load(from)
        val edit = prefs.edit().remove(flatKey(from)).remove(fistKey(from))
        if (old != null) edit.putString(flatKey(clean), old.flat.joinToString(",")).putString(fistKey(clean), old.fist.joinToString(","))
        edit.apply()
        storeProfiles(_profiles.value.map { if (it == from) clean else it })
        if (_active.value == from) select(clean)
        return true
    }

    /** Removes a person and their calibration. The last person can't be removed. */
    fun delete(name: String) {
        if (name !in _profiles.value || _profiles.value.size == 1) return
        prefs.edit().remove(flatKey(name)).remove(fistKey(name)).apply()
        storeProfiles(_profiles.value - name)
        if (_active.value == name) select(_profiles.value.first())
    }

    private fun storeProfiles(list: List<String>) {
        prefs.edit().putString(KEY_PROFILES, list.joinToString("\n")).apply()
        _profiles.value = list
    }

    private fun loadProfiles(): List<String> {
        prefs.getString(KEY_PROFILES, null)?.split("\n")?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.let { return it }
        // First run, or an install from before profiles: the old single calibration becomes "Me".
        val edit = prefs.edit().putString(KEY_PROFILES, DEFAULT_PROFILE)
        val flat = prefs.getString(LEGACY_FLAT, null)
        val fist = prefs.getString(LEGACY_FIST, null)
        if (flat != null && fist != null) {
            edit.putString(flatKey(DEFAULT_PROFILE), flat).putString(fistKey(DEFAULT_PROFILE), fist)
        }
        edit.remove(LEGACY_FLAT).remove(LEGACY_FIST).apply()
        return listOf(DEFAULT_PROFILE)
    }

    private fun load(name: String): FlexCalibration? {
        val flat = prefs.getString(flatKey(name), null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        val fist = prefs.getString(fistKey(name), null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        return if (flat?.size == 5 && fist?.size == 5) FlexCalibration(flat, fist) else null
    }

    companion object {
        const val DEFAULT_PROFILE = "Me"
        private const val KEY_PROFILES = "profiles"
        private const val KEY_ACTIVE = "active_profile"
        private const val LEGACY_FLAT = "flat_counts"
        private const val LEGACY_FIST = "fist_counts"
        private fun flatKey(p: String) = "flat_counts/$p"
        private fun fistKey(p: String) = "fist_counts/$p"

        /** Names go into CSV user columns and file names: letters, digits, space, '-' and '_' only. */
        fun cleanName(name: String): String =
            name.trim().filter { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '_' }.take(20).trim()
                .split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
    }
}
