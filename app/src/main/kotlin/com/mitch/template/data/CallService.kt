package com.mitch.template.service

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.mitch.template.MainActivity
import com.mitch.template.TemplateApplication
import com.mitch.template.data.CallManager
import com.mitch.template.data.CallRecordingManager
import com.mitch.template.data.ProximitySensorManager
import com.mitch.template.data.RecordingTonePlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking

class CallService : InCallService() {
    private val callManager: CallManager
        get() = (application as TemplateApplication).container.callManager

    private val proximitySensorManager: ProximitySensorManager
        get() = (application as TemplateApplication).container.proximitySensorManager

    private val recordingManager: CallRecordingManager
        get() = (application as TemplateApplication).container.callRecordingManager

    private val recordingTonePlayer: RecordingTonePlayer
        get() = (application as TemplateApplication).container.recordingTonePlayer

    private val repository
        get() = (application as TemplateApplication).container.phoneAppRepository

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + job)
    private val callbacks = mutableMapOf<Call, Call.Callback>()
    private var controlsBound = false

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)

        val incomingNumber = call.details.handle?.schemeSpecificPart.orEmpty()
        val shouldRejectSpam = runBlocking {
            call.details.callDirection == Call.Details.DIRECTION_INCOMING &&
                repository.autoBlockSpam.first() &&
                repository.isSpamNumber(incomingNumber)
        }
        if (shouldRejectSpam) {
            call.reject(false, "Auto rejected spam call")
            return
        }

        proximitySensorManager.enable()
        callManager.updateCall(call)

        if (!controlsBound) {
            controlsBound = true
            callManager.isSpeakerOn.onEach { isSpeakerOn ->
                setAudioRoute(if (isSpeakerOn) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE)
            }.launchIn(scope)
            callManager.isMuted.onEach { isMuted ->
                setMuted(isMuted)
            }.launchIn(scope)
            callManager.recordingRequested.onEach { requested ->
                if (requested && !callManager.isRecording.value) {
                    val format = runBlocking { repository.recordingFormat.first() }
                    val started = recordingManager.start(format)
                    if (started) {
                        val tone = runBlocking { repository.recordingNotificationSound.first() }
                        recordingTonePlayer.play(tone)
                    }
                    callManager.updateRecordingState(started)
                } else if (!requested && callManager.isRecording.value) {
                    recordingManager.stop()
                    callManager.updateRecordingState(false)
                }
            }.launchIn(scope)
        }

        val shouldAutoRecord = runBlocking { repository.autoRecordCalls.first() }
        if (shouldAutoRecord && call.state != Call.STATE_RINGING) {
            callManager.startRecording()
        }

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                super.onStateChanged(call, state)
                callManager.updateCall(call)
                if (state == Call.STATE_DISCONNECTED) {
                    callManager.removeCall(call)
                }
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                super.onDetailsChanged(call, details)
                callManager.updateCall(call)
            }

            override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) {
                super.onConferenceableCallsChanged(call, conferenceableCalls)
                callManager.updateCall(call)
            }

            override fun onChildrenChanged(call: Call, children: MutableList<Call>) {
                super.onChildrenChanged(call, children)
                callManager.updateCall(call)
            }
        }
        callbacks[call] = callback
        call.registerCallback(callback)

        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        callbacks.remove(call)?.let { callback ->
            call.unregisterCallback(callback)
        }
        callManager.removeCall(call)
        if (callManager.calls.value.isEmpty()) {
            callManager.stopRecording()
            recordingManager.stop()
            callManager.updateRecordingState(false)
            proximitySensorManager.disable()
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        audioState?.let { callManager.updateAudioState(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        callbacks.forEach { (call, callback) ->
            call.unregisterCallback(callback)
        }
        callbacks.clear()
        callManager.clearAllCalls()
        recordingTonePlayer.release()
        job.cancel()
    }
}