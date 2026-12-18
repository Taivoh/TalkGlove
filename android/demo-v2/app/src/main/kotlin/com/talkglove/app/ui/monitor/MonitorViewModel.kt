package com.talkglove.app.ui.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talkglove.app.TalkGloveApplication
import com.talkglove.app.data.GloveRepository
import com.talkglove.app.data.GloveState
import com.talkglove.app.data.BluetoothAccess
import com.talkglove.app.data.Hc05Source
import com.talkglove.app.data.PairedDevice
import com.talkglove.tg1.SimulatorConfig
import kotlinx.coroutines.flow.StateFlow

class MonitorViewModel(
    private val repository: GloveRepository,
    val bluetooth: BluetoothAccess,
) : ViewModel() {
    val state: StateFlow<GloveState> = repository.state
    val simulatorPoses = repository.simulatorPoses

    fun connectSimulator() = repository.connectSimulator()

    /** Connects to a paired HC-05. The caller has already checked permission and that Bluetooth is on. */
    fun connectGlove(device: PairedDevice) {
        val adapter = bluetooth.adapter ?: return
        bluetooth.lastDeviceAddress = device.address
        repository.connect(Hc05Source(adapter, device.address), device.name)
    }

    fun disconnect() = repository.disconnect()

    fun setSimulatorPose(id: String?) = repository.setSimulatorPose(id)

    fun startDropTest() = repository.startDropTest()
    fun stopDropTest() = repository.stopDropTest()
    fun clearDropTest() = repository.clearDropTest()

    fun setInjectDrops(on: Boolean) =
        repository.setSimulatorConfig(state.value.simulatorConfig.copy(dropRate = if (on) SIM_DROP_RATE else 0.0))

    fun setInjectBadLines(on: Boolean) =
        repository.setSimulatorConfig(state.value.simulatorConfig.copy(badLineRate = if (on) SIM_BAD_LINE_RATE else 0.0))

    companion object {
        const val SIM_DROP_RATE = 0.02
        const val SIM_BAD_LINE_RATE = 0.01

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as TalkGloveApplication
                MonitorViewModel(app.repository, BluetoothAccess(app))
            }
        }
    }
}
