package com.mitch.template.data

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import java.util.Locale

class RecordingTonePlayer(
    context: Context
) : TextToSpeech.OnInitListener {
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
    private var textToSpeech: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ttsReady = false

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            textToSpeech?.language = Locale.getDefault()
        }
    }

    fun play(setting: String) {
        when (setting.lowercase()) {
            "silent" -> Unit
            "voice" -> {
                if (ttsReady) {
                    textToSpeech?.speak("Hi this is Vikranth", TextToSpeech.QUEUE_FLUSH, null, "what")
                } else {
                    toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
                }
            }
            "tone", "beep" -> toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
            else -> toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
        }
    }

    fun release() {
        toneGenerator.release()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
