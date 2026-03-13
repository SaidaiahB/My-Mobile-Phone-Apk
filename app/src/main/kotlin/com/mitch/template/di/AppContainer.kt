package com.mitch.template.di

import android.content.Context
import com.mitch.template.data.CallManager
import com.mitch.template.data.CallRecordingManager
import com.mitch.template.data.ProximitySensorManager
import com.mitch.template.data.RecordingTonePlayer
import com.mitch.template.data.repository.PhoneAppRepository

class AppContainer(context: Context) {
    val phoneAppRepository = PhoneAppRepository(context)
    val callManager = CallManager()
    val proximitySensorManager = ProximitySensorManager(context)
    val callRecordingManager = CallRecordingManager(context)
    val recordingTonePlayer = RecordingTonePlayer(context)
}