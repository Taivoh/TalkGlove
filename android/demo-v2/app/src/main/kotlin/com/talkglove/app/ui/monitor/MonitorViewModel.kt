package com.talkglove.app.ui.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talkglove.app.TalkGloveApplication
import com.talkglove.app.data.GloveRepository
import com.talkglove.app.data.GloveState
import com.talkglove.app.data.SourceKind
import com.talkglove.tg1.SimulatorConfig
import kotlinx.coroutines.flow.StateFlow

class MonitorViewModel(private val repository: GloveRepository) : ViewModel() {
    val state: StateFlow<GloveState> = repository.state
    val simulatorPoses = repository.simulatorPoses

    fun connect(kind: SourceKind) = repository.connect(kind)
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
                MonitorViewModel((this[APPLICATION_KEY] as TalkGloveApplication).repository)
            }
        }
    }
}
