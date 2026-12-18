package com.talkglove.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

data class PairedDevice(val name: String, val address: String) {
    /** HC-05 modules ship as "HC-05"; the firmware spec renames ours to "TalkGlove". */
    val looksLikeGlove: Boolean get() = name.contains("HC-05", ignoreCase = true) || name.contains("TalkGlove", ignoreCase = true)
}

/** Bluetooth checks and the paired-device list. The HC-05 is paired in Android Settings, not in the app. */
class BluetoothAccess(private val context: Context) {
    private val prefs = context.getSharedPreferences("bluetooth", Context.MODE_PRIVATE)

    val adapter: BluetoothAdapter? = context.getSystemService(BluetoothManager::class.java)?.adapter

    val isSupported: Boolean get() = adapter != null

    /** BLUETOOTH_CONNECT is a runtime permission from Android 12 (API 31). Older versions grant it at install. */
    val connectPermission: String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Manifest.permission.BLUETOOTH_CONNECT else null

    fun hasConnectPermission(): Boolean =
        connectPermission == null || context.checkSelfPermission(connectPermission) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun isEnabled(): Boolean = hasConnectPermission() && adapter?.isEnabled == true

    /** Paired devices, glove-like names first. Empty without permission. */
    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<PairedDevice> {
        val a = adapter ?: return emptyList()
        if (!hasConnectPermission()) return emptyList()
        return a.bondedDevices.orEmpty()
            .map { PairedDevice(it.name ?: it.address, it.address) }
            .sortedWith(compareByDescending<PairedDevice> { it.looksLikeGlove }.thenBy { it.name })
    }

    var lastDeviceAddress: String?
        get() = prefs.getString(KEY_LAST, null)
        set(value) = prefs.edit().putString(KEY_LAST, value).apply()

    private companion object {
        const val KEY_LAST = "last_device_address"
    }
}
