package com.mitch.template.data

import android.content.Context
import android.media.MediaRecorder
import java.io.File

class CallRecordingManager(
    private val context: Context
) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun start(format: String): Boolean {
        if (recorder != null) return true
        return try {
            val recordingsDir = context.getExternalFilesDir("recordings") ?: context.filesDir
            if (!recordingsDir.exists()) recordingsDir.mkdirs()

            val extension = when (format.lowercase()) {
                "wav" -> "wav"
                "mp3" -> "mp3"
                else -> "m4a"
            }
            outputFile = File(recordingsDir, "call_${System.currentTimeMillis()}.$extension")

            val mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                if (format.lowercase() == "wav") {
                    setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                } else if (format.lowercase() == "mp3") {
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                } else {
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                }
                setOutputFile(outputFile?.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    fun stop(): File? {
        val finishedFile = outputFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Ignore if stop is called too early.
        } finally {
            recorder?.release()
            recorder = null
            outputFile = null
        }
        return finishedFile
    }
}
