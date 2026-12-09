package uz.ovozdaftar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import uz.ovozdaftar.app.data.recording.DeviceCapabilityProbe
import uz.ovozdaftar.app.data.recording.DeviceCapabilityReport
import uz.ovozdaftar.app.data.recording.MicrophoneTestRecorder

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    private val probe: DeviceCapabilityProbe,
    private val testRecorder: MicrophoneTestRecorder,
) : ViewModel() {
    private val mutableReport = MutableStateFlow<DeviceCapabilityReport?>(null)
    val report: StateFlow<DeviceCapabilityReport?> = mutableReport

    private val mutableTestState = MutableStateFlow(TestState.IDLE)
    val testState: StateFlow<TestState> = mutableTestState

    init { refresh() }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) { mutableReport.value = probe.inspect() }
    }

    fun runMicrophoneTest() {
        viewModelScope.launch(Dispatchers.IO) {
            mutableTestState.value = TestState.RUNNING
            try {
                testRecorder.recordFiveSeconds()
                mutableTestState.value = TestState.SAVED
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                mutableTestState.value = TestState.FAILED
            }
        }
    }
}

enum class TestState { IDLE, RUNNING, SAVED, FAILED }
