package com.talkglove.app.data

import android.content.Context
import com.talkglove.classifier.FlexCalibration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The saved per-finger calibration, in raw counts. Survives app restarts. */
class CalibrationStore(context: Context) {
    private val prefs = context.getSharedPreferences("calibration", Context.MODE_PRIVATE)

    private val _calibration = MutableStateFlow(load())
    val calibration: StateFlow<FlexCalibration?> = _calibration.asStateFlow()

    /** The saved calibration, or the nominal default when nothing has been recorded yet. */
    val effective: FlexCalibration get() = _calibration.value ?: FlexCalibration.DEFAULT

    fun save(cal: FlexCalibration) {
        prefs.edit()
            .putString(KEY_FLAT, cal.flat.joinToString(","))
            .putString(KEY_FIST, cal.fist.joinToString(","))
            .apply()
        _calibration.value = cal
    }

    fun clear() {
        prefs.edit().clear().apply()
        _calibration.value = null
    }

    private fun load(): FlexCalibration? {
        val flat = prefs.getString(KEY_FLAT, null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        val fist = prefs.getString(KEY_FIST, null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        return if (flat?.size == 5 && fist?.size == 5) FlexCalibration(flat, fist) else null
    }

    private companion object {
        const val KEY_FLAT = "flat_counts"
        const val KEY_FIST = "fist_counts"
    }
}
