package com.mitch.template.data

import android.telecom.Call
import android.telecom.CallAudioState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CallManager {
    private val _currentCall = MutableStateFlow<Call?>(null)
    val currentCall: StateFlow<Call?> = _currentCall.asStateFlow()

    private val _calls = MutableStateFlow<List<Call>>(emptyList())
    val calls: StateFlow<List<Call>> = _calls.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted = _isMuted.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn = _isSpeakerOn.asStateFlow()

    private val _duration = MutableStateFlow("")
    val duration: StateFlow<String> = _duration.asStateFlow()

    private val _recordingRequested = MutableStateFlow(false)
    val recordingRequested: StateFlow<Boolean> = _recordingRequested.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var timerJob: Job? = null

    fun updateCall(call: Call) {
        upsertCall(call)

        if (call.state == Call.STATE_ACTIVE) {
            val connectTime = call.details.connectTimeMillis
            if (connectTime > 0L) {
                startTimer(connectTime)
            }
        } else if (call.state == Call.STATE_DISCONNECTED) {
            removeCall(call)
        }
    }

    fun removeCall(call: Call) {
        _calls.value = _calls.value.filterNot { it == call }
        syncCurrentCall()
    }

    fun clearAllCalls() {
        _calls.value = emptyList()
        _currentCall.value = null
        _recordingRequested.value = false
        _isRecording.value = false
        stopTimer()
        _duration.value = ""
    }

    fun clearCall() {
        clearAllCalls()
    }

    fun answer() {
        _currentCall.value?.answer(0)
    }

    fun reject() {
        if (_currentCall.value?.state == Call.STATE_RINGING) {
            _currentCall.value?.reject(false, null)
        } else {
            _currentCall.value?.disconnect()
        }
    }

    fun hangup() {
        _currentCall.value?.disconnect()
    }

    fun toggleMute() {
        val newMuteState = !_isMuted.value
        _isMuted.value = newMuteState
    }

    fun toggleSpeaker() {
        _isSpeakerOn.value = !_isSpeakerOn.value
    }

    fun hold() {
        _currentCall.value?.hold()
    }

    fun unhold() {
        _currentCall.value?.unhold()
    }

    fun updateAudioState(callAudioState: CallAudioState) {
        _isMuted.value = callAudioState.isMuted
        _isSpeakerOn.value = callAudioState.route == CallAudioState.ROUTE_SPEAKER
    }

    fun playDtmfTone(digit: Char) {
        _currentCall.value?.playDtmfTone(digit)
    }

    fun stopDtmfTone() {
        _currentCall.value?.stopDtmfTone()
    }

    fun startRecording() {
        _recordingRequested.value = true
    }

    fun stopRecording() {
        _recordingRequested.value = false
    }

    fun toggleRecording() {
        _recordingRequested.value = !_recordingRequested.value
    }

    fun updateRecordingState(isRecording: Boolean) {
        _isRecording.value = isRecording
    }

    fun canMergeCalls(): Boolean {
        val call = _currentCall.value ?: return false
        return call.conferenceableCalls.isNotEmpty() || _calls.value.any { it != call && it.state != Call.STATE_DISCONNECTED }
    }

    fun mergeConferenceCall() {
        val mainCall = _currentCall.value ?: return
        val conferenceTarget = mainCall.conferenceableCalls.firstOrNull()
            ?: _calls.value.firstOrNull { it != mainCall && it.state != Call.STATE_DISCONNECTED }
            ?: return

        try {
            mainCall.conference(conferenceTarget)
        } catch (_: SecurityException) {
            // Ignore if the platform/carrier does not allow conferencing this call.
        }
    }

    private fun upsertCall(call: Call) {
        val mutable = _calls.value.toMutableList()
        val index = mutable.indexOfFirst { it == call }
        if (index >= 0) {
            mutable[index] = call
        } else {
            mutable.add(call)
        }
        _calls.value = mutable
        syncCurrentCall()
    }

    private fun syncCurrentCall() {
        val activeCalls = _calls.value.filterNot { it.state == Call.STATE_DISCONNECTED }
        val selected = activeCalls.firstOrNull { it.state == Call.STATE_RINGING }
            ?: activeCalls.firstOrNull { it.state == Call.STATE_ACTIVE }
            ?: activeCalls.firstOrNull { it.state == Call.STATE_DIALING }
            ?: activeCalls.firstOrNull { it.state == Call.STATE_HOLDING }
            ?: activeCalls.firstOrNull()

        _currentCall.value = selected

        if (selected == null || selected.state == Call.STATE_DISCONNECTED) {
            stopTimer()
            _duration.value = ""
        }
    }

    private fun startTimer(startTimeMillis: Long) {
        if (timerJob?.isActive == true) return
        timerJob = scope.launch {
            while (isActive) {
                val elapsedMillis = System.currentTimeMillis() - startTimeMillis
                if (elapsedMillis >= 0) {
                    val seconds = (elapsedMillis / 1000) % 60
                    val minutes = (elapsedMillis / 1000) / 60
                    _duration.value = String.format("%02d:%02d", minutes, seconds)
                }
                delay(1000)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }
}