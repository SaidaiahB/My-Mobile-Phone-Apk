package com.mitch.template.ui.screens.call

import android.telecom.Call
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mitch.template.data.CallManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class CallUiState(
    val state: Int = Call.STATE_DISCONNECTED,
    val number: String = "",
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val duration: String = "",
    val isRecording: Boolean = false,
    val canMerge: Boolean = false,
    val isConference: Boolean = false,
    val participantCount: Int = 1
)

class CallViewModel(
    private val callManager: CallManager
) : ViewModel() {
    private data class BaseCallUi(
        val state: Int,
        val number: String,
        val isMuted: Boolean,
        val isSpeakerOn: Boolean,
        val isRecording: Boolean,
        val canMerge: Boolean,
        val isConference: Boolean,
        val participantCount: Int
    )

    private val baseUi = combine(
        callManager.currentCall,
        callManager.calls,
        callManager.isMuted,
        callManager.isSpeakerOn,
        callManager.isRecording
    ) { call, calls, isMuted, isSpeakerOn, isRecording ->
        val childrenCount = call?.children?.size ?: 0
        val participants = if (childrenCount > 0) childrenCount + 1 else if (calls.isNotEmpty()) calls.size else 1
        BaseCallUi(
            state = call?.state ?: Call.STATE_DISCONNECTED,
            number = call?.details?.handle?.schemeSpecificPart ?: "Unknown",
            isMuted = isMuted,
            isSpeakerOn = isSpeakerOn,
            isRecording = isRecording,
            canMerge = callManager.canMergeCalls(),
            isConference = (call?.details?.hasProperty(Call.Details.PROPERTY_CONFERENCE) == true) || childrenCount > 0,
            participantCount = participants
        )
    }

    val uiState = combine(baseUi, callManager.duration) { base, duration ->
        CallUiState(
            state = base.state,
            number = base.number,
            isMuted = base.isMuted,
            isSpeakerOn = base.isSpeakerOn,
            isRecording = base.isRecording,
            duration = duration,
            canMerge = base.canMerge,
            isConference = base.isConference,
            participantCount = base.participantCount
        )
    }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CallUiState()
    )

    fun answer() = callManager.answer()
    fun reject() = callManager.reject()
    fun hangup() = callManager.hangup()

    fun toggleMute() = callManager.toggleMute()
    fun toggleSpeaker() = callManager.toggleSpeaker()

    fun hold() = callManager.hold()
    fun unhold() = callManager.unhold()
    fun mergeConferenceCall() = callManager.mergeConferenceCall()
    fun toggleRecording() = callManager.toggleRecording()

    fun onDtmfDown(digit: Char) = callManager.playDtmfTone(digit)
    fun onDtmfUp() = callManager.stopDtmfTone()

    companion object {
        fun Factory(callManager: CallManager): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CallViewModel(callManager) as T
                }
            }
        }
    }
}