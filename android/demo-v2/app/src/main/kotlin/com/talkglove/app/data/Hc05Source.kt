package com.talkglove.app.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.job
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

/**
 * The glove over HC-05 Bluetooth Classic SPP. Connects an RFCOMM socket to an already-paired device
 * and splits the byte stream into lines. The 38,400 baud rate is set on the HC-05 (AT+UART=38400,0,0);
 * the phone side of SPP has no baud rate.
 *
 * Callers must hold BLUETOOTH_CONNECT on Android 12+ (see [BluetoothAccess]). Throws [IOException]
 * when the link cannot be opened or drops, so the repository can reconnect.
 */
class Hc05Source(
    private val adapter: BluetoothAdapter,
    private val address: String,
) : GloveSource {
    override val kind = SourceKind.HC05

    @SuppressLint("MissingPermission") // checked by BluetoothAccess before this source is created
    override fun lines(): Flow<String> = flow {
        // read() and connect() block and ignore coroutine cancellation, so cancelling closes the socket.
        val current = AtomicReference<BluetoothSocket?>()
        val handle = currentCoroutineContext().job.invokeOnCompletion { current.get()?.closeQuietly() }
        try {
            val socket = connect(current)
            val input = socket.inputStream
            val buf = ByteArray(512)
            val line = StringBuilder(MAX_LINE_CHARS)
            while (true) {
                val n = input.read(buf)
                if (n < 0) throw IOException("HC-05 closed the link")
                for (i in 0 until n) {
                    val c = (buf[i].toInt() and 0xFF).toChar()
                    if (c == '\n') {
                        emit(line.toString().trimEnd('\r'))
                        line.setLength(0)
                    } else if (line.length < MAX_LINE_CHARS) {
                        // Past the cap the rest is dropped; the parser then rejects the line as TOO_LONG.
                        line.append(c)
                    }
                }
            }
        } finally {
            handle.dispose()
            current.get()?.closeQuietly()
        }
    }.flowOn(Dispatchers.IO)

    @SuppressLint("MissingPermission")
    private fun connect(current: AtomicReference<BluetoothSocket?>): BluetoothSocket {
        // Discovery slows connections down. On Android 12+ cancelling it needs BLUETOOTH_SCAN, which this app
        // does not ask for because it never scans, so only do it on older versions.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) adapter.cancelDiscovery()
        val device = adapter.getRemoteDevice(address)
        var last: IOException? = null
        // Some HC-05 firmware only accepts the insecure socket, so try it second.
        for (secure in listOf(true, false)) {
            val socket = if (secure) device.createRfcommSocketToServiceRecord(SPP_UUID)
            else device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            current.set(socket)
            try {
                socket.connect()
                return socket
            } catch (e: IOException) {
                last = e
                socket.closeQuietly()
            }
        }
        throw IOException("Could not connect to $address: ${last?.message}", last)
    }

    companion object {
        /** Standard Serial Port Profile UUID. */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        /** Longer than any real TG1 line (about 100 bytes), so garbage cannot grow without bound. */
        const val MAX_LINE_CHARS = 256
    }
}

private fun BluetoothSocket.closeQuietly() {
    try {
        close()
    } catch (_: IOException) {
    }
}
